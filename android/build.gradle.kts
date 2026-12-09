import org.gradle.api.file.FileSystemOperations
import org.gradle.process.ExecOperations
import org.gradle.work.DisableCachingByDefault
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import javax.inject.Inject

plugins {
    id("com.android.library")
    id("org.jetbrains.kotlin.android")
    id("maven-publish")
}

val hermesMinSdk = 24
val defaultAbis = listOf("arm64-v8a", "armeabi-v7a", "x86_64")

group = providers.gradleProperty("group")
    .orElse(providers.gradleProperty("GROUP"))
    .getOrElse("com.naaammme")
version = providers.gradleProperty("version")
    .orElse(providers.gradleProperty("VERSION_NAME"))
    .getOrElse("0.1.0")

android {
    namespace = "com.naaammme.hermes"
    compileSdk = 36
    ndkVersion = providers.gradleProperty("hermesNdkVersion").getOrElse("28.1.13356709")

    defaultConfig {
        minSdk = hermesMinSdk
        consumerProguardFiles("consumer-rules.pro")
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    publishing {
        singleVariant("release") {
            withSourcesJar()
        }
    }
}

kotlin {
    sourceSets.named("main") {
        kotlin.srcDir("../crates/hermes-android/kotlin")
    }
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

@DisableCachingByDefault(because = "Cargo caches incremental build outputs and uses the local Rust toolchain")
abstract class BuildHermes @Inject constructor(
    private val execOperations: ExecOperations,
    private val fileSystemOperations: FileSystemOperations,
) : DefaultTask() {
    @get:Internal
    abstract val workspace: DirectoryProperty

    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val rustSources: ConfigurableFileCollection

    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val ndkProperties: RegularFileProperty

    @get:Input
    abstract val abis: ListProperty<String>

    @get:Input
    abstract val androidApi: Property<Int>

    @get:Input
    abstract val releaseBuild: Property<Boolean>

    @get:LocalState
    abstract val cargoTarget: DirectoryProperty

    @get:OutputDirectory
    abstract val jniLibs: DirectoryProperty

    @TaskAction
    fun build() {
        val outputDir = jniLibs.get().asFile
        fileSystemOperations.delete { delete(outputDir) }
        outputDir.mkdirs()

        execOperations.exec {
            workingDir(workspace.get().asFile)
            environment("ANDROID_NDK_HOME", ndkProperties.get().asFile.parentFile.absolutePath)
            environment("CARGO_TARGET_DIR", cargoTarget.get().asFile.absolutePath)
            commandLine(
                listOf("cargo", "ndk") + abis.get().flatMap { listOf("-t", it) } + listOf(
                    "-P", androidApi.get().toString(),
                    "-o", outputDir.absolutePath,
                    "build", "-p", "hermes-android", "--locked",
                ) + if (releaseBuild.get()) listOf("--release") else emptyList()
            )
        }
    }
}

androidComponents {
    val requestedAbis = providers.gradleProperty("hermesAbis")
        .map { raw ->
            raw.split(",").map(String::trim).filter(String::isNotEmpty)
                .ifEmpty { defaultAbis }
        }
        .orElse(defaultAbis)
    val hermesDebug = providers.gradleProperty("hermesDebug")
        .map { it.equals("true", ignoreCase = true) }
        .getOrElse(false)
    val ndkPropertiesFile = sdkComponents.ndkDirectory.map { it.file("source.properties") }

    val rustWorkspaceDir = layout.projectDirectory.dir("..")

    fun registerBuildTask(name: String, release: Boolean) = tasks.register<BuildHermes>(name) {
        workspace.set(rustWorkspaceDir)
        rustSources.from(fileTree(rustWorkspaceDir) {
            include(
                "Cargo.toml",
                "Cargo.lock",
                "crates/hermes-core/**",
                "crates/hermes-text/**",
                "crates/hermes-vulkan/**",
                "crates/hermes-android/**",
            )
            exclude("**/kotlin/**", "**/target/**")
        })
        ndkProperties.set(ndkPropertiesFile)
        abis.set(requestedAbis)
        androidApi.set(hermesMinSdk)
        releaseBuild.set(release)
        cargoTarget.set(layout.buildDirectory.dir("cargo"))
        jniLibs.set(layout.buildDirectory.dir(requestedAbis.map { list ->
            val profileDir = if (release) "release" else "debug"
            "generated/hermes/${list.joinToString("-")}/$profileDir"
        }))
    }

    val buildHermesRelease = registerBuildTask("buildHermesRelease", release = true)
    val buildHermesDebug = registerBuildTask("buildHermesDebug", release = false)

    onVariants { variant ->
        val task = if (variant.buildType == "debug" && hermesDebug) {
            buildHermesDebug
        } else {
            buildHermesRelease
        }
        variant.sources.jniLibs?.addGeneratedSourceDirectory(task, BuildHermes::jniLibs)
    }
}

publishing {
    publications {
        register<MavenPublication>("release") {
            groupId = project.group.toString()
            artifactId = providers.gradleProperty("POM_ARTIFACT_ID").getOrElse("hermes")
            version = project.version.toString()

            afterEvaluate {
                from(components["release"])
            }

            pom {
                name.set("Hermes")
                description.set("High-performance Android danmaku rendering engine powered by Rust and Vulkan")
                licenses {
                    license {
                        name.set("MIT License")
                        url.set("https://opensource.org/licenses/MIT")
                    }
                    license {
                        name.set("Apache License, Version 2.0")
                        url.set("https://www.apache.org/licenses/LICENSE-2.0")
                    }
                }
            }
        }
    }
}
