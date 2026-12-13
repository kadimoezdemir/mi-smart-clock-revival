// Mi Smart Clock Revival - https://github.com/kadimoezdemir/mi-smart-clock-revival
// Copyright (c) 2026 Kadim Özdemir
// SPDX-License-Identifier: MIT

package dev.clockrevival.kiosk

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.text.format.DateFormat
import android.util.AttributeSet
import android.view.View
import java.util.Date

/**
 * The night mode clock: bold digits with a gap in the middle, like a flip clock.
 * Redraws only once per minute.
 */
class NightClockView(context: Context, attrs: AttributeSet) : View(context, attrs) {

    private val ticker = MinuteTicker(context, ::invalidate)
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(222, 222, 216)
        style = Paint.Style.FILL_AND_STROKE
        strokeJoin = Paint.Join.ROUND
    }

    override fun onVisibilityAggregated(isVisible: Boolean) {
        super.onVisibilityAggregated(isVisible)
        ticker.isRunning = isVisible
        if (isVisible) invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        canvas.drawColor(Color.BLACK)
        val size = height * 0.55f
        val digits = DigitShapes(
            height = size,
            width = size * 0.37f,
            stroke = size * 0.17f,
            gap = size * 0.045f,
            space = size * 0.255f,
            rounding = size * 0.004f,
            heavy = true,
        )
        paint.strokeWidth = 2 * digits.rounding
        canvas.translate(width / 2f, height / 2f)
        for (outline in digits.outlines(DateFormat.format("HH mm", Date()).toString())) {
            canvas.drawPath(outline, paint)
        }
        val split = size * 0.008f
        canvas.drawRect(-width / 2f, -split, width / 2f, split, SPLIT_PAINT)
    }

    private companion object {
        val SPLIT_PAINT = Paint().apply { color = Color.BLACK }
    }
}
