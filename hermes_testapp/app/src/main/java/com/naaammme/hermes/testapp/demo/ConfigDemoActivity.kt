package com.naaammme.hermes.testapp.demo

import android.app.Activity
import android.os.Bundle
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ScrollView
import com.naaammme.hermes.testapp.DemoData
import com.naaammme.hermes.testapp.DemoSettings
import com.naaammme.hermes.testapp.HermesDanmakuView

class ConfigDemoActivity : Activity() {

    private lateinit var danmakuView: HermesDanmakuView
    private var settings = DemoSettings()
    private var blockScroll = false
    private var blockTop = false
    private var blockBottom = false
    private var hideColored = false
    private var mergeDuplicates = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        danmakuView = HermesDanmakuView(this)
        setContentView(buildDemoScaffold("弹幕设置与过滤", danmakuView) {
            val inner = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                addView(optionRow("透明度", listOf("0.3", "0.6", "1.0"), 2) { idx ->
                    val value = when (idx) {
                        0 -> 0.3f
                        1 -> 0.6f
                        else -> 1.0f
                    }
                    updateSettings(settings.copy(opacity = value))
                })
                addView(optionRow("字号缩放", listOf("0.8x", "1.0x", "1.3x"), 1) { idx ->
                    val value = when (idx) {
                        0 -> 0.8f
                        2 -> 1.3f
                        else -> 1.0f
                    }
                    updateSettings(settings.copy(textScale = value))
                })
                addView(optionRow("滚动速度", listOf("0.7x", "1.0x", "1.5x"), 1) { idx ->
                    val value = when (idx) {
                        0 -> 0.7f
                        2 -> 1.5f
                        else -> 1.0f
                    }
                    updateSettings(settings.copy(scrollSpeed = value))
                })
                addView(optionRow("显示区域", listOf("1/4屏", "半屏", "全屏"), 2) { idx ->
                    val value = when (idx) {
                        0 -> 0.25f
                        1 -> 0.5f
                        else -> 1.0f
                    }
                    updateSettings(settings.copy(areaRatio = value))
                })
                addView(optionRow("防重叠", listOf("关闭", "开启"), 1) { idx ->
                    updateSettings(settings.copy(preventOverlap = idx == 1))
                })

                val filterRow1 = LinearLayout(context).apply {
                    orientation = LinearLayout.HORIZONTAL
                    addView(demoCheckBox("屏蔽滚动") { blockScroll = it; applyFilters() })
                    addView(demoCheckBox("屏蔽顶部") { blockTop = it; applyFilters() })
                    addView(demoCheckBox("屏蔽底部") { blockBottom = it; applyFilters() })
                }
                val filterRow2 = LinearLayout(context).apply {
                    orientation = LinearLayout.HORIZONTAL
                    addView(demoCheckBox("屏蔽彩色") { hideColored = it; applyFilters() })
                    addView(demoCheckBox("同屏去重") { mergeDuplicates = it; applyFilters() })
                }
                addView(filterRow1)
                addView(filterRow2)
            }

            addView(
                ScrollView(context).apply { addView(inner) },
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(230))
            )
        })

        danmakuView.setData(DemoData.buildSampleList(count = 260, spanMs = 60_000L))
        danmakuView.syncPlayback(0L, true, 1f)
    }

    private fun updateSettings(next: DemoSettings) {
        settings = next
        danmakuView.updateSettings(next)
    }

    private fun applyFilters() {
        val bits = (if (blockScroll) 1 or 2 else 0) or
            (if (blockTop) 4 else 0) or
            (if (blockBottom) 8 else 0)
        danmakuView.setFilters(
            blockedKindBits = bits,
            hideColored = hideColored,
            mergeDuplicates = mergeDuplicates
        )
    }

    override fun onDestroy() {
        danmakuView.release()
        super.onDestroy()
    }
}
