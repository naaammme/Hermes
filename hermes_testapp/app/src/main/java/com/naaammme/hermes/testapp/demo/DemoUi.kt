package com.naaammme.hermes.testapp.demo

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.CheckBox
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.TextView
import com.naaammme.hermes.testapp.HermesDanmakuView

internal fun Activity.dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

internal fun Activity.buildDemoScaffold(
    title: String,
    danmakuView: HermesDanmakuView,
    controlsContent: LinearLayout.() -> Unit
): LinearLayout {
    val root = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setBackgroundColor(Color.rgb(244, 246, 248))
        setOnApplyWindowInsetsListener { view, insets ->
            view.setPadding(0, insets.systemWindowInsetTop, 0, insets.systemWindowInsetBottom)
            insets
        }
    }

    val topBar = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setBackgroundColor(Color.rgb(17, 20, 22))
        setPadding(dp(12), dp(10), dp(12), dp(10))
        addView(TextView(context).apply {
            text = "←"
            textSize = 20f
            setTextColor(Color.WHITE)
            setPadding(dp(4), dp(4), dp(14), dp(4))
            setOnClickListener { finish() }
        })
        addView(TextView(context).apply {
            text = title
            textSize = 16f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
        })
    }
    root.addView(topBar, LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT,
        ViewGroup.LayoutParams.WRAP_CONTENT
    ))

    val stage = FrameLayout(this).apply {
        setBackgroundColor(Color.rgb(17, 20, 22))
        addView(danmakuView, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        ))
    }
    root.addView(stage, LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT,
        0,
        1f
    ))

    val controls = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(14), dp(12), dp(14), dp(16))
        controlsContent()
    }
    root.addView(controls, LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT,
        ViewGroup.LayoutParams.WRAP_CONTENT
    ))

    return root
}

internal fun Activity.demoButton(label: String, onClick: () -> Unit): Button = Button(this).apply {
    text = label
    isAllCaps = false
    setOnClickListener { onClick() }
}

internal fun Activity.optionRow(
    label: String,
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit
): LinearLayout {
    return LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(0, dp(4), 0, dp(4))

        addView(TextView(context).apply {
            text = label
            textSize = 14f
            setTextColor(Color.rgb(36, 44, 52))
            width = dp(84)
        })

        val group = RadioGroup(context).apply {
            orientation = RadioGroup.HORIZONTAL
        }
        val ids = options.mapIndexed { index, text ->
            val id = View.generateViewId()
            group.addView(RadioButton(context).apply {
                this.id = id
                this.text = text
                isChecked = index == selectedIndex
                setPadding(0, 0, dp(10), 0)
            })
            id
        }
        group.setOnCheckedChangeListener { _, checkedId ->
            val idx = ids.indexOf(checkedId)
            if (idx >= 0) onSelect(idx)
        }
        addView(group)
    }
}

internal fun Activity.demoCheckBox(
    label: String,
    checked: Boolean = false,
    onChanged: (Boolean) -> Unit
): CheckBox = CheckBox(this).apply {
    text = label
    isChecked = checked
    setOnCheckedChangeListener { _, isChecked -> onChanged(isChecked) }
}
