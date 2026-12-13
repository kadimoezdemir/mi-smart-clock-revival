// Mi Smart Clock Revival - https://github.com/kadimoezdemir/mi-smart-clock-revival
// Copyright (c) 2026 Kadim Özdemir
// SPDX-License-Identifier: MIT

package dev.clockrevival.kiosk

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.util.AttributeSet
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import kotlin.math.roundToInt

/** Sliders for the glass clock, meant to be used with the mouse in the scrcpy window. */
class GlassPanel(context: Context, attrs: AttributeSet) : LinearLayout(context, attrs) {

    private lateinit var style: GlassStyle
    private lateinit var onChange: () -> Unit
    private val sliders = mutableMapOf<GlassSetting, SeekBar>()

    /** Everything that is hidden while dragging a slider, so the clock stays visible. */
    private val rows = mutableListOf<View>()

    init {
        orientation = VERTICAL
        background = ColorDrawable(BACKGROUND)
        setPadding(dp(10), dp(4), dp(10), dp(2))
        // Clicks next to the sliders should end here.
        isClickable = true
    }

    fun setUp(style: GlassStyle, onChange: () -> Unit) {
        this.style = style
        this.onChange = onChange
        for (pair in GlassSetting.entries.chunked(2)) {
            val line = LinearLayout(context)
            for (setting in pair) line.addView(row(setting), LayoutParams(0, dp(26), 1f))
            addView(line)
        }
        addView(buttons())
        showValues()
    }

    private fun row(setting: GlassSetting): View {
        val row = LinearLayout(context).apply {
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(6), 0, dp(6), 0)
        }
        val number = text("").apply { gravity = Gravity.END }
        val slider = SeekBar(context).apply { max = STEPS }
        slider.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(bar: SeekBar, progress: Int, fromUser: Boolean) {
                number.text = progress.toString()
                if (!fromUser) return
                style[setting] = setting.min + (setting.max - setting.min) * progress / STEPS
                onChange()
            }

            override fun onStartTrackingTouch(bar: SeekBar) = showOnly(row)
            override fun onStopTrackingTouch(bar: SeekBar) = showOnly(null)
        })
        row.addView(text(context.getString(setting.label)), LayoutParams(dp(82), LayoutParams.WRAP_CONTENT))
        row.addView(slider, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))
        row.addView(number, LayoutParams(dp(26), LayoutParams.WRAP_CONTENT))
        sliders[setting] = slider
        rows += row
        return row
    }

    private fun buttons() = LinearLayout(context).apply {
        gravity = Gravity.END
        addView(button(R.string.glass_reset) {
            style.reset()
            showValues()
            onChange()
        })
        addView(button(R.string.glass_done) { this@GlassPanel.visibility = View.GONE })
        rows += this
    }

    private fun showValues() {
        for ((setting, slider) in sliders) {
            val share = (style[setting] - setting.min) / (setting.max - setting.min)
            slider.progress = (share * STEPS).roundToInt()
        }
    }

    private fun showOnly(active: View?) {
        background.alpha = if (active == null) Color.alpha(BACKGROUND) else 0
        for (row in rows) row.alpha = if (active == null || row == active) 1f else 0f
    }

    private fun text(value: String) = TextView(context).apply {
        text = value
        textSize = 12f
        setTextColor(Color.WHITE)
        setShadowLayer(6f, 0f, 0f, Color.BLACK)
    }

    private fun button(label: Int, onClick: () -> Unit) =
        Button(context, null, android.R.attr.borderlessButtonStyle).apply {
            setText(label)
            textSize = 12f
            minHeight = 0
            minimumHeight = 0
            setPadding(dp(10), dp(4), dp(10), dp(4))
            setOnClickListener { onClick() }
        }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).roundToInt()

    private companion object {
        const val STEPS = 100
        val BACKGROUND = Color.argb(170, 0, 0, 0)
    }
}
