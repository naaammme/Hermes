package com.naaammme.hermes.testapp

import android.graphics.Color

data class DemoDanmaku(
    val text: String,
    val startTimeMs: Long,
    val durationMs: Long = 8_000L,
    val mode: Int = MODE_SCROLL_RL,
    val fontSizePx: Float = 42f,
    val color: Int = Color.WHITE,
    val priority: Int = 0
) {
    companion object {
        const val MODE_SCROLL_RL = 1
        const val MODE_BOTTOM = 4
        const val MODE_TOP = 5
        const val MODE_SCROLL_LR = 6
    }
}

object DemoData {
    private val sampleTexts = listOf(
        "Hermes Rust + Vulkan 弹幕引擎",
        "丝滑 60fps 弹幕演示 ✨",
        "前方高能预警！！！",
        "233333333333",
        "原生 Vulkan 单 Pass 合批渲染",
        "这一段太好看了",
        "支持滚动、顶部、底部与逆向弹幕",
        "Hello Hermes Danmaku!",
        "画质清晰不掉帧 👍",
        "弹幕护体"
    )

    private val palette = intArrayOf(
        Color.WHITE,
        Color.WHITE,
        Color.rgb(82, 214, 199),
        Color.rgb(255, 213, 79),
        Color.rgb(244, 143, 177),
        Color.rgb(174, 213, 129)
    )

    fun buildSampleList(count: Int = 180, spanMs: Long = 60_000L): List<DemoDanmaku> {
        val step = (spanMs / count.coerceAtLeast(1)).coerceAtLeast(120L)
        return List(count) { index ->
            val mode = when {
                index % 11 == 0 -> DemoDanmaku.MODE_TOP
                index % 13 == 0 -> DemoDanmaku.MODE_BOTTOM
                index % 17 == 0 -> DemoDanmaku.MODE_SCROLL_LR
                else -> DemoDanmaku.MODE_SCROLL_RL
            }
            val duration = if (mode == DemoDanmaku.MODE_TOP || mode == DemoDanmaku.MODE_BOTTOM) {
                4_000L
            } else {
                8_000L
            }
            DemoDanmaku(
                text = sampleTexts[index % sampleTexts.size],
                startTimeMs = index * step,
                durationMs = duration,
                mode = mode,
                fontSizePx = 40f,
                color = palette[index % palette.size]
            )
        }
    }
}
