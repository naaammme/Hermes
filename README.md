# Hermes

[![License](https://img.shields.io/badge/license-MIT%20%2F%20Apache--2.0-blue)](#license)
[![API](https://img.shields.io/badge/api-24%2B-green)](https://developer.android.com/about/dashboards)

Hermes 是一个基于 Rust + Vulkan 的高性能 Android 弹幕渲染引擎，主要特性：

1. 高性能的原生 Vulkan 渲染与低功耗空闲休眠
2. 轻量独立 AAR，零额外三方依赖，不绑定特定播放器
3. 支持系统原生文本光栅化与自定义绘制样式
4. 支持滚动、顶部、底部、逆向弹幕及丰富的排版与过滤设置

## 快速接入

添加仓库源并引入依赖（本地构建后可发布到 `mavenLocal()`）：

```kotlin
repositories {
    mavenLocal()
}

dependencies {
    implementation("com.naaammme:hermes:0.1.0")
}
```

在最简单的场景下，仅需要四步即可接入并开始播放弹幕：

1. 在播放器上方放置一个透明的 `SurfaceView`
2. 通过 `HermesDanmakuBridge.nativeCreate(HermesTextRasterizer(), width, height)` 创建引擎实例
3. 在 `SurfaceHolder.Callback` 中依次绑定 `Surface`、同步尺寸并在销毁时解绑与释放
4. 调用 `nativeReplaceWindow()` 传入弹幕数据，再调用 `nativePlayback()` 开始播放

（完整接入示例可参考 Demo 工程中的 [SimplestDemoActivity.kt](hermes_testapp/app/src/main/java/com/naaammme/hermes/testapp/demo/SimplestDemoActivity.kt)）

## 时间轴同步

### 弹幕控制

`HermesDanmakuBridge` 提供以下与时间轴控制相关的方法：

```kotlin
nativePlayback(handle, positionMs, playing, speed) // 同步播放进度、播放/暂停与倍速
nativeSeekToUs(handle, timestampUs)                // Seek 到指定微秒时间点
nativeReplaceWindow(handle, ..., preserveActive)   // 批量设置或平滑续接弹幕窗口
nativeAppendLive(handle, ...)                      // 追加单条实时弹幕
nativeClear(handle)                                // 清屏并清空队列
```

### 播放同步

按照视频播放器常见的回调逻辑，播放器事件与 Hermes 控制方法的对应关系如下：

| 播放器回调 | 含义 | Hermes 调用 | 注释 |
|:--------:|:----:|:-----------:|:----:|
| RenderStart | 播放器首帧 | `nativePlayback(h, pos, true, speed)` | 开始推进弹幕 |
| VideoPause | 播放暂停 | `nativePlayback(h, pos, false, speed)` | 画面上的弹幕停在原地并进入休眠 |
| VideoResume | 播放恢复 | `nativePlayback(h, pos, true, speed)` | 恢复推进 |
| VideoStop | 停止播放 | `nativePlayback(h, pos, false, speed)` | 弹幕停留在原地 |
| VideoReplay | 重播 | `nativeSeekToUs(h, 0)` | 回到起点重新播放 |
| onSeekComplete | Seek 完成 | `nativeSeekToUs(h, pos * 1000)` | 定位到目标时间点 |
| onBufferStart | 开始缓冲 | `nativePlayback(h, pos, false, speed)` | 缓冲时暂停推进 |
| onBufferEnd | 缓冲完毕 | `nativePlayback(h, pos, true, speed)` | 恢复推进 |

### 直播与其他形态

Hermes 不与视频播放逻辑耦合。在直播或非视频场景下，让 `nativePlayback` 处于播放态后，直接调用 `nativeAppendLive(..., startTimeMs = -1L, ...)` 即可让弹幕按当前时钟立即入场。

## 弹幕类型与自定义样式

### 内置运动模式

通过 `mode` 指定弹幕的运动方式：

1. `1`：从右向左滚动（默认）
2. `5`：屏幕顶部居中固定
3. `4`：屏幕底部居中固定
4. `6`：从左向右滚动

### 自定义绘制样式

Hermes 通过 `HermesDrawingCacheFiller` 接口把弹幕绘制交由业务侧扩展：

```kotlin
fun interface HermesDrawingCacheFiller {
    fun rasterize(
        text: String,
        fontSizePx: Float,
        colorRgb: Int,
        strokeWidthPx: Float,
        strokeColorArgb: Int
    ): Bitmap?
}
```

默认提供基于 Android `TextPaint` / `Canvas` 的 `HermesTextRasterizer`。如需自定义字体、阴影、胶囊背景或图文混排，只需实现 `HermesDrawingCacheFiller` 并在 `nativeCreate` 时传入即可（参考 [CustomStyleActivity.kt](hermes_testapp/app/src/main/java/com/naaammme/hermes/testapp/demo/CustomStyleActivity.kt)）。

## 弹幕设置与过滤

通过 `nativeUpdateSettings` 可在运行时动态调整排版和显示效果，例如全屏切换、调节字体大小、透明度、滚动速度、显示区域占比、同屏上限与防重叠开关。

通过 `nativeSetFilters` 可按需配置过滤规则：

- 按类型屏蔽（滚动 / 顶部 / 底部 / 逆向）
- 关键词屏蔽
- 屏蔽彩色弹幕
- 同屏重复弹幕去重

（参考 [ConfigDemoActivity.kt](hermes_testapp/app/src/main/java/com/naaammme/hermes/testapp/demo/ConfigDemoActivity.kt)）

## 构建与发布 AAR

本地需要 JDK 17、Android SDK/NDK、Rust 工具链与 `cargo-ndk`：

```powershell
# 构建 Release AAR（输出到 android/build/outputs/aar/hermes-release.aar）
.\gradlew.bat :hermes:assembleRelease

# 发布到本地 Maven 仓库（com.naaammme:hermes:0.1.0）
.\gradlew.bat :hermes:publishToMavenLocal
```
## License

Dual-licensed under [MIT](https://opensource.org/licenses/MIT) or [Apache-2.0](https://www.apache.org/licenses/LICENSE-2.0), at your option.
