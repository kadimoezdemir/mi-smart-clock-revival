// Mi Smart Clock Revival - https://github.com/kadimoezdemir/mi-smart-clock-revival
// Copyright (c) 2026 Kadim Özdemir
// SPDX-License-Identifier: MIT

package dev.clockrevival.kiosk

enum class Press { SINGLE, DOUBLE, BOTH_OUTER }

/** Detects double clicks and both volume buttons pressed together. Times are in milliseconds. */
class ButtonGestures {

    private var lastButton: ClockButton? = null
    private var lastTime = 0L
    private val held = mutableSetOf<ClockButton>()

    /** The first press always counts as [Press.SINGLE] right away, only the second can turn it into more. */
    fun onDown(button: ClockButton, time: Long): Press {
        val previous = lastButton
        val pause = time - lastTime
        val press = when {
            previous == null -> Press.SINGLE
            previous == button ->
                if (pause < doublePressTime(button)) Press.DOUBLE else Press.SINGLE
            previous == ClockButton.MIDDLE || button == ClockButton.MIDDLE -> Press.SINGLE
            else -> {
                val limit = if (previous in held) BOTH_HELD_MS else BOTH_MS
                if (pause < limit) Press.BOTH_OUTER else Press.SINGLE
            }
        }
        held += button
        lastButton = button.takeIf { press == Press.SINGLE }
        lastTime = time
        return press
    }

    fun onUp(button: ClockButton) {
        held -= button
    }

    companion object {
        fun doublePressTime(button: ClockButton) = if (button == ClockButton.MIDDLE) 500L else 400L

        /** Nobody hits two different buttons this quickly by accident. */
        private const val BOTH_MS = 150L
        private const val BOTH_HELD_MS = 600L
    }
}
