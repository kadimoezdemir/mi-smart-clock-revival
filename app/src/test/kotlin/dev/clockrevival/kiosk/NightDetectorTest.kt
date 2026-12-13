// Mi Smart Clock Revival - https://github.com/kadimoezdemir/mi-smart-clock-revival
// Copyright (c) 2026 Kadim Özdemir
// SPDX-License-Identifier: MIT

package dev.clockrevival.kiosk

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NightDetectorTest {

    private val detector = NightDetector()
    private var nowMs = 0L

    /** Reports one value per second like the app does, cycling through them. */
    private fun lux(vararg values: Float, seconds: Int): Boolean {
        repeat(seconds) {
            nowMs += 1_000
            detector.update(values[it % values.size], nowMs)
        }
        return detector.isNight
    }

    @Test
    fun `starts as day`() = assertFalse(detector.isNight)

    @Test
    fun `does not start as night in dim light, even if the first value is 1`() =
        assertFalse(lux(1f, 2f, 2f, 1f, seconds = 600))

    @Test
    fun `lamp light in the evening is still day`() = assertFalse(lux(2f, seconds = 600))

    @Test
    fun `dim light with a jumping sensor stays day`() {
        lux(2f, seconds = 60)
        assertFalse(lux(2f, 1f, 2f, 2f, 1f, seconds = 600))
    }

    @Test
    fun `dimmed light as measured on the device stays day`() {
        lux(2f, seconds = 60)
        // Half 1, half 2, sometimes ten times 1 in a row.
        assertFalse(lux(1f, 2f, 1f, 1f, 2f, 2f, 1f, 2f, seconds = 1800))
        assertFalse(lux(1f, 1f, 1f, 1f, 1f, 1f, 1f, 1f, 1f, 1f, 2f, 2f, 2f, 2f, 2f, 2f, 2f, 2f, 2f, 2f, seconds = 1800))
    }

    @Test
    fun `lights off becomes night, even if the sensor never drops below 1`() {
        lux(2f, seconds = 60)
        assertFalse(lux(1f, seconds = 15))
        assertTrue(lux(1f, seconds = 45))
    }

    @Test
    fun `darkness after bright light becomes night`() {
        lux(50f, seconds = 60)
        assertTrue(lux(0f, seconds = 60))
    }

    @Test
    fun `a brief shadow does not trigger night`() {
        lux(5f, seconds = 60)
        lux(0f, seconds = 5)
        assertFalse(lux(5f, seconds = 60))
    }

    @Test
    fun `stays night even if the sensor jumps now and then`() {
        lux(1f, seconds = 60)
        assertTrue(lux(1f, 1f, 1f, 2f, seconds = 600))
    }

    @Test
    fun `lamp light turns it back to day`() {
        assertTrue(lux(1f, seconds = 60))
        assertFalse(lux(2f, seconds = 15))
    }
}
