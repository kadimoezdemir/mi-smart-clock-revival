// Mi Smart Clock Revival - https://github.com/kadimoezdemir/mi-smart-clock-revival
// Copyright (c) 2026 Kadim Özdemir
// SPDX-License-Identifier: MIT

package dev.clockrevival.kiosk

/**
 * Decides from the ambient light whether it is night. Receives the light sensor value once per
 * second. Night means real darkness, not just dimmed light.
 * A slow average smooths out sensor noise. Two different thresholds and delays keep the display
 * from flickering at dusk or when a shadow passes.
 */
class NightDetector {

    var isNight = false
        private set

    /** For the display brightness, follows the light quickly. */
    var averageLux: Float? = null
        private set

    /** For night detection, slow: single low values in dim light must not be enough. */
    private var darkness: Float? = null

    /** Since when the value has been past the threshold, or null. */
    private var crossedAtMs: Long? = null

    fun update(lux: Float, nowMs: Long): Boolean {
        val average = averageLux?.let { it + (lux - it) * SMOOTHING } ?: lux
        averageLux = average
        // Start as if the light were dimmed, a single value is not conclusive.
        // Cap bright light, otherwise the average takes far too long to drop after the lights go out.
        val dim = lux.coerceAtMost(BRIGHT_LUX)
        val dark = darkness?.let { it + (dim - it) * NIGHT_SMOOTHING } ?: dim.coerceAtLeast(START_LUX)
        darkness = dark

        val crossed = if (isNight) dark >= DAY_LUX else dark <= NIGHT_LUX
        if (!crossed) {
            crossedAtMs = null
            return isNight
        }
        val since = crossedAtMs ?: nowMs.also { crossedAtMs = it }
        val delay = if (isNight) DAY_DELAY_MS else NIGHT_DELAY_MS
        if (nowMs - since >= delay) {
            isNight = !isNight
            crossedAtMs = null
        }
        return isNight
    }

    private companion object {
        // Measured on the device: the sensor only reports integers. Lamp light in the evening gives
        // 2 to 5 lux, darkness 1 or 0. In dim light it jumps between 1 and 2, averaging 1.5.
        // So night only starts once it reports almost nothing but 1 or 0, after about half a minute.
        const val NIGHT_LUX = 1.15f
        const val DAY_LUX = 1.3f
        const val START_LUX = 2f
        const val BRIGHT_LUX = 5f
        const val NIGHT_DELAY_MS = 10_000L
        const val DAY_DELAY_MS = 2_000L
        const val SMOOTHING = 0.2f
        const val NIGHT_SMOOTHING = 0.05f
    }
}
