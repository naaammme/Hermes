package com.naaammme.hermes.testapp

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.naaammme.hermes.testapp.demo.ConfigDemoActivity
import com.naaammme.hermes.testapp.demo.CustomStyleActivity
import com.naaammme.hermes.testapp.demo.SimplestDemoActivity
import com.naaammme.hermes.testapp.demo.TimelineSyncActivity

class MainActivity : Activity() {

    private data class DemoEntry(
        val title: String,
        val subtitle: String,
        val target: Class<out Activity>
    )

    private val entries = listOf(
        DemoEntry(
            title = "最简示例",
            subtitle = "最少的接入代码，打开即播弹幕并支持发送实时弹幕",
            target = SimplestDemoActivity::class.java
        ),
        DemoEntry(
            title = "时间轴同步",
            subtitle = "模拟视频进度条、播放/暂停、Seek 与倍速同步",
            target = TimelineSyncActivity::class.java
        ),
        DemoEntry(
            title = "弹幕设置与过滤",
            subtitle = "动态调节透明度、字号、滚速、显示区域、防重叠与屏蔽过滤",
            target = ConfigDemoActivity::class.java
        ),
        DemoEntry(
            title = "自定义绘制样式",
            subtitle = "实现 HermesDrawingCacheFiller 自定义胶囊背景弹幕",
            target = CustomStyleActivity::class.java
        )
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.rgb(244, 246, 248))
            setOnApplyWindowInsetsListener { view, insets ->
                view.setPadding(0, insets.systemWindowInsetTop, 0, insets.systemWindowInsetBottom)
                insets
            }
        }

        val header = TextView(this).apply {
            text = "Hermes Demo"
            textSize = 22f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.rgb(24, 30, 36))
            setPadding(dp(20), dp(20), dp(20), dp(12))
        }
        root.addView(header)

        val listContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(4), dp(16), dp(20))
        }

        entries.forEach { entry ->
            listContainer.addView(buildCard(entry), LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = dp(12)
            })
        }

        val scroll = ScrollView(this).apply { addView(listContainer) }
        root.addView(scroll, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            0,
            1f
        ))

        setContentView(root)
    }

    private fun buildCard(entry: DemoEntry): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(16), dp(14), dp(16), dp(14))
            background = GradientDrawable().apply {
                setColor(Color.WHITE)
                cornerRadius = dp(12).toFloat()
            }
            elevation = dp(1).toFloat()
            setOnClickListener {
                startActivity(Intent(this@MainActivity, entry.target))
            }

            addView(TextView(context).apply {
                text = entry.title
                textSize = 16f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(Color.rgb(24, 30, 36))
            })
            addView(TextView(context).apply {
                text = entry.subtitle
                textSize = 13f
                setTextColor(Color.rgb(100, 112, 124))
                setPadding(0, dp(4), 0, 0)
            })
        }
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
}
