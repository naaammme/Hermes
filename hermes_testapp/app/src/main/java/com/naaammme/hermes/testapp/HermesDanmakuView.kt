package com.naaammme.hermes.testapp

import android.content.Context
import android.graphics.PixelFormat
import android.text.TextPaint
import android.view.SurfaceHolder
import android.view.SurfaceView
import com.naaammme.hermes.HermesDanmakuBridge
import com.naaammme.hermes.HermesDrawingCacheFiller
import com.naaammme.hermes.HermesTextRasterizer
import java.io.ByteArrayOutputStream
import kotlin.math.ceil

data class DemoSettings(
    val opacity: Float = 1f,
    val textScale: Float = 1f,
    val scrollSpeed: Float = 1f,
    val areaRatio: Float = 1f,
    val maxActive: Int = 120,
    val preventOverlap: Boolean = true,
    val baseFontSizePx: Float = 42f,
    val extraTrackHeightPx: Float = 10f
)

class HermesDanmakuView(
    context: Context,
    rasterizer: HermesDrawingCacheFiller = HermesTextRasterizer()
) : SurfaceView(context), SurfaceHolder.Callback {

    private var engine = HermesDanmakuBridge.nativeCreate(rasterizer, 1f, 1f)
    private var viewportHeight = 0
    private var settings = DemoSettings()
    private val density = resources.displayMetrics.density
    private val textPaint = TextPaint()

    init {
        setZOrderMediaOverlay(true)
        setWillNotDraw(true)
        holder.setFormat(PixelFormat.TRANSPARENT)
        holder.addCallback(this)
    }

    override fun surfaceCreated(holder: SurfaceHolder) {
        if (engine == 0L) return
        HermesDanmakuBridge.nativeBindSurface(engine, holder.surface)
        if (width > 0 && height > 0) {
            viewportHeight = height
            HermesDanmakuBridge.nativeResize(engine, width, height)
            applySettings()
        }
    }

    override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
        if (engine == 0L || width <= 0 || height <= 0) return
        viewportHeight = height
        HermesDanmakuBridge.nativeResize(engine, width, height)
        applySettings()
    }

    override fun surfaceDestroyed(holder: SurfaceHolder) {
        if (engine == 0L) return
        HermesDanmakuBridge.nativeUnbindSurface(engine)
    }

    fun setData(items: List<DemoDanmaku>, preserveActive: Boolean = false) {
        if (engine == 0L) return
        val count = items.size
        val textStream = ByteArrayOutputStream(count * 24)
        val textLengths = IntArray(count)
        val timelines = LongArray(count * 2)
        val modes = IntArray(count)
        val sizes = FloatArray(count)
        val colors = IntArray(count)
        val priorities = IntArray(count)

        items.forEachIndexed { index, item ->
            val utf8 = item.text.toByteArray(Charsets.UTF_8)
            textStream.write(utf8)
            textLengths[index] = utf8.size
            timelines[index * 2] = item.startTimeMs
            timelines[index * 2 + 1] = item.durationMs
            modes[index] = item.mode
            sizes[index] = item.fontSizePx
            colors[index] = item.color
            priorities[index] = item.priority
        }

        HermesDanmakuBridge.nativeReplaceWindow(
            engine,
            textStream.toByteArray(),
            textLengths,
            timelines,
            modes,
            sizes,
            colors,
            priorities,
            preserveActive
        )
    }

    fun sendLive(item: DemoDanmaku) {
        if (engine == 0L) return
        HermesDanmakuBridge.nativeAppendLive(
            engine,
            item.text,
            -1L,
            item.durationMs,
            item.mode,
            item.fontSizePx,
            item.color,
            item.priority
        )
    }

    fun syncPlayback(positionMs: Long, playing: Boolean, speed: Float = 1f) {
        if (engine == 0L) return
        HermesDanmakuBridge.nativePlayback(engine, positionMs, playing, speed)
    }

    fun seekTo(positionMs: Long) {
        if (engine == 0L) return
        HermesDanmakuBridge.nativeSeekToUs(engine, positionMs.coerceAtLeast(0L) * 1_000L)
    }

    fun updateSettings(next: DemoSettings) {
        settings = next
        applySettings()
    }

    fun setFilters(
        blockedKindBits: Int = 0,
        keywords: Array<String> = emptyArray(),
        hideColored: Boolean = false,
        mergeDuplicates: Boolean = false
    ) {
        if (engine == 0L) return
        HermesDanmakuBridge.nativeSetFilters(
            engine,
            blockedKindBits,
            keywords,
            hideColored,
            mergeDuplicates
        )
    }

    fun clear() {
        if (engine == 0L) return
        HermesDanmakuBridge.nativeClear(engine)
    }

    fun release() {
        holder.removeCallback(this)
        val handle = engine
        engine = 0L
        if (handle != 0L) {
            HermesDanmakuBridge.nativeDestroy(handle)
        }
    }

    private fun applySettings() {
        if (engine == 0L || viewportHeight <= 0) return
        textPaint.textSize = settings.baseFontSizePx * settings.textScale
        val metrics = textPaint.fontMetrics
        val rowHeight = ceil(metrics.descent - metrics.ascent) + settings.extraTrackHeightPx
        val bottomPadding = viewportHeight * (1f - settings.areaRatio.coerceIn(0.2f, 1f))
        HermesDanmakuBridge.nativeUpdateSettings(
            engine,
            rowHeight,
            0f,
            bottomPadding,
            8f * density,
            settings.maxActive,
            settings.preventOverlap,
            settings.opacity,
            settings.textScale,
            settings.scrollSpeed
        )
    }
}
