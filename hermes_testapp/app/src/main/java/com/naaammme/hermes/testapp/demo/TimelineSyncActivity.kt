package com.naaammme.hermes.testapp.demo

import android.app.Activity
import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import com.naaammme.hermes.testapp.DemoDanmaku
import com.naaammme.hermes.testapp.DemoData
import com.naaammme.hermes.testapp.HermesDanmakuView

class TimelineSyncActivity : Activity() {

    private val durationMs = 60_000L
    private val handler = Handler(Looper.getMainLooper())
    private lateinit var danmakuView: HermesDanmakuView
    private lateinit var timeText: TextView
    private lateinit var seekBar: SeekBar
    private lateinit var playButton: Button

    private var positionMs = 0L
    private var playing = true
    private var speed = 1f
    private var dragging = false
    private var lastTickNs = System.nanoTime()
    private var liveSeq = 1

    private val tickTask = object : Runnable {
        override fun run() {
            val nowNs = System.nanoTime()
            val deltaMs = ((nowNs - lastTickNs) / 1_000_000L).coerceAtLeast(0L)
            lastTickNs = nowNs

            if (playing && !dragging) {
                positionMs = (positionMs + (deltaMs * speed).toLong()).coerceAtMost(durationMs)
                if (positionMs >= durationMs) {
                    positionMs = 0L
                    danmakuView.seekTo(0L)
                }
                danmakuView.syncPlayback(positionMs, true, speed)
                updateTimeUi()
            }
            handler.postDelayed(this, 100L)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        danmakuView = HermesDanmakuView(this)
        setContentView(buildDemoScaffold("时间轴同步", danmakuView) {
            timeText = TextView(context).apply {
                textSize = 13f
                setTextColor(Color.rgb(36, 44, 52))
            }
            addView(timeText)

            seekBar = SeekBar(context).apply {
                max = durationMs.toInt()
                setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                    override fun onProgressChanged(bar: SeekBar, progress: Int, fromUser: Boolean) {
                        if (fromUser) {
                            positionMs = progress.toLong()
                            updateTimeUi()
                        }
                    }

                    override fun onStartTrackingTouch(bar: SeekBar) {
                        dragging = true
                        danmakuView.syncPlayback(positionMs, false, speed)
                    }

                    override fun onStopTrackingTouch(bar: SeekBar) {
                        dragging = false
                        lastTickNs = System.nanoTime()
                        danmakuView.seekTo(positionMs)
                        danmakuView.syncPlayback(positionMs, playing, speed)
                    }
                })
            }
            addView(seekBar, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ))

            addView(optionRow("倍速", listOf("0.5x", "1.0x", "2.0x"), 1) { index ->
                speed = when (index) {
                    0 -> 0.5f
                    2 -> 2.0f
                    else -> 1.0f
                }
                danmakuView.syncPlayback(positionMs, playing, speed)
            })

            val actions = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                playButton = demoButton("暂停") { togglePlay() }
                addView(playButton, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
                addView(
                    demoButton("重播") {
                        positionMs = 0L
                        playing = true
                        playButton.text = "暂停"
                        danmakuView.seekTo(0L)
                        danmakuView.syncPlayback(0L, true, speed)
                        updateTimeUi()
                    },
                    LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                )
                addView(
                    demoButton("发实时弹幕") {
                        danmakuView.sendLive(
                            DemoDanmaku(
                                text = "同步发送 #${liveSeq++}",
                                startTimeMs = -1L,
                                color = Color.rgb(82, 214, 199)
                            )
                        )
                    },
                    LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                )
            }
            addView(actions)
        })

        danmakuView.setData(DemoData.buildSampleList(count = 240, spanMs = durationMs))
        danmakuView.syncPlayback(0L, true, speed)
        updateTimeUi()
        handler.post(tickTask)
    }

    private fun togglePlay() {
        playing = !playing
        lastTickNs = System.nanoTime()
        playButton.text = if (playing) "暂停" else "播放"
        danmakuView.syncPlayback(positionMs, playing, speed)
    }

    private fun updateTimeUi() {
        val sec = positionMs / 1_000L
        val totalSec = durationMs / 1_000L
        timeText.text = String.format("%02d:%02d / %02d:%02d", sec / 60, sec % 60, totalSec / 60, totalSec % 60)
        if (!dragging) seekBar.progress = positionMs.toInt()
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        danmakuView.release()
        super.onDestroy()
    }
}
