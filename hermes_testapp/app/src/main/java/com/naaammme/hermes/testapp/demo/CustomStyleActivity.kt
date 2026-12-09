package com.naaammme.hermes.testapp.demo

import android.app.Activity
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.os.Bundle
import android.text.TextPaint
import android.view.ViewGroup
import android.widget.LinearLayout
import com.naaammme.hermes.HermesDrawingCacheFiller
import com.naaammme.hermes.testapp.DemoDanmaku
import com.naaammme.hermes.testapp.DemoData
import com.naaammme.hermes.testapp.DemoSettings
import com.naaammme.hermes.testapp.HermesDanmakuView
import kotlin.math.ceil

class CustomStyleActivity : Activity() {

    private lateinit var danmakuView: HermesDanmakuView
    private var liveSeq = 1

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        danmakuView = HermesDanmakuView(this, CapsuleDanmakuRasterizer())
        danmakuView.updateSettings(DemoSettings(extraTrackHeightPx = 30f))

        setContentView(buildDemoScaffold("自定义绘制样式", danmakuView) {
            val row = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                addView(
                    demoButton("发送胶囊弹幕") {
                        danmakuView.sendLive(
                            DemoDanmaku(
                                text = "自定义胶囊样式 #${liveSeq++} ✨",
                                startTimeMs = -1L,
                                color = Color.rgb(255, 213, 79)
                            )
                        )
                    },
                    LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                )
                addView(
                    demoButton("清屏") { danmakuView.clear() },
                    LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                )
            }
            addView(row)
        })

        danmakuView.setData(DemoData.buildSampleList(count = 120, spanMs = 60_000L))
        danmakuView.syncPlayback(0L, true, 1f)
    }

    override fun onDestroy() {
        danmakuView.release()
        super.onDestroy()
    }
}

private class CapsuleDanmakuRasterizer : HermesDrawingCacheFiller {
    private val scratch = object : ThreadLocal<Scratch>() {
        override fun initialValue(): Scratch = Scratch()
    }

    override fun rasterize(
        text: String,
        fontSizePx: Float,
        colorRgb: Int,
        strokeWidthPx: Float,
        strokeColorArgb: Int
    ): Bitmap? {
        if (text.isBlank() || !fontSizePx.isFinite() || fontSizePx <= 0f) return null
        return scratch.get()?.draw(text, fontSizePx, colorRgb)
    }

    private class Scratch {
        private val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.DEFAULT_BOLD
        }
        private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = Color.argb(170, 24, 32, 44)
        }
        private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        private val rect = RectF()
        private val canvas = Canvas()
        private var bitmap: Bitmap? = null

        fun draw(text: String, fontSizePx: Float, colorRgb: Int): Bitmap {
            textPaint.textSize = fontSizePx
            val fm = textPaint.fontMetrics
            val padH = 22f
            val padV = 10f
            val widthPx = ceil(textPaint.measureText(text) + padH * 2f).toInt().coerceIn(1, 2044)
            val heightPx = ceil((fm.descent - fm.ascent) + padV * 2f).toInt().coerceIn(1, 510)

            val target = ensureBitmap(widthPx, heightPx)
            target.eraseColor(Color.TRANSPARENT)
            canvas.setBitmap(target)

            val accent = (colorRgb and 0x00FFFFFF) or -0x1000000
            val inset = 2f
            rect.set(inset, inset, widthPx - inset, heightPx - inset)
            val radius = heightPx * 0.5f

            canvas.drawRoundRect(rect, radius, radius, bgPaint)
            borderPaint.color = accent
            canvas.drawRoundRect(rect, radius, radius, borderPaint)

            textPaint.color = accent
            val baselineY = padV - fm.ascent
            canvas.drawText(text, padH, baselineY, textPaint)
            canvas.setBitmap(null)
            return target
        }

        private fun ensureBitmap(widthPx: Int, heightPx: Int): Bitmap {
            val needed = widthPx * heightPx * 4
            val current = bitmap
            if (current != null && !current.isRecycled && current.allocationByteCount >= needed) {
                current.reconfigure(widthPx, heightPx, Bitmap.Config.ARGB_8888)
                return current
            }
            if (current != null && !current.isRecycled) current.recycle()
            val created = Bitmap.createBitmap(
                maxOf(widthPx, 1024),
                maxOf(heightPx, 128),
                Bitmap.Config.ARGB_8888
            )
            created.reconfigure(widthPx, heightPx, Bitmap.Config.ARGB_8888)
            bitmap = created
            return created
        }
    }
}
