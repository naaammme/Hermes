package com.naaammme.hermes.testapp.demo

import android.app.Activity
import android.graphics.Color
import android.os.Bundle
import android.view.ViewGroup
import android.widget.LinearLayout
import com.naaammme.hermes.testapp.DemoDanmaku
import com.naaammme.hermes.testapp.DemoData
import com.naaammme.hermes.testapp.HermesDanmakuView

class SimplestDemoActivity : Activity() {

    private lateinit var danmakuView: HermesDanmakuView
    private var liveSeq = 1

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        danmakuView = HermesDanmakuView(this)
        setContentView(buildDemoScaffold("最简示例", danmakuView) {
            val row = LinearLayout(this@SimplestDemoActivity).apply {
                orientation = LinearLayout.HORIZONTAL
                addView(
                    demoButton("发送实时弹幕") {
                        danmakuView.sendLive(
                            DemoDanmaku(
                                text = "实时弹幕 #${liveSeq++}",
                                startTimeMs = -1L,
                                color = Color.rgb(255, 213, 79)
                            )
                        )
                    },
                    LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                )
                addView(
                    demoButton("重新播放") {
                        danmakuView.setData(DemoData.buildSampleList())
                        danmakuView.seekTo(0L)
                        danmakuView.syncPlayback(0L, true, 1f)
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

        danmakuView.setData(DemoData.buildSampleList())
        danmakuView.syncPlayback(0L, playing = true, speed = 1f)
    }

    override fun onDestroy() {
        danmakuView.release()
        super.onDestroy()
    }
}
