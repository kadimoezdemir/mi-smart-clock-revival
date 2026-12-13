// Mi Smart Clock Revival - https://github.com/kadimoezdemir/mi-smart-clock-revival
// Copyright (c) 2026 Kadim Özdemir
// SPDX-License-Identifier: MIT

package dev.clockrevival.kiosk

import dev.clockrevival.kiosk.ClockButton.MIDDLE
import dev.clockrevival.kiosk.ClockButton.NEXT
import dev.clockrevival.kiosk.ClockButton.PREVIOUS
import org.junit.Assert.assertEquals
import org.junit.Test

class ButtonGesturesTest {

    private val gestures = ButtonGestures()

    private fun tap(button: ClockButton, time: Long): Press =
        gestures.onDown(button, time).also { gestures.onUp(button) }

    @Test
    fun `slow presses count individually`() {
        assertEquals(Press.SINGLE, tap(NEXT, 1000))
        assertEquals(Press.SINGLE, tap(NEXT, 1400))
        assertEquals(Press.SINGLE, tap(PREVIOUS, 1900))
    }

    @Test
    fun `detection starts over after a double click`() {
        assertEquals(Press.SINGLE, tap(PREVIOUS, 1000))
        assertEquals(Press.DOUBLE, tap(PREVIOUS, 1200))
        assertEquals(Press.SINGLE, tap(PREVIOUS, 1400))
    }

    @Test
    fun `middle button allows more time for a double click`() {
        assertEquals(Press.SINGLE, tap(MIDDLE, 1000))
        assertEquals(Press.DOUBLE, tap(MIDDLE, 1450))
    }

    @Test
    fun `both outer buttons together`() {
        assertEquals(Press.SINGLE, gestures.onDown(PREVIOUS, 1000))
        assertEquals(Press.BOTH_OUTER, gestures.onDown(NEXT, 1300))
    }

    @Test
    fun `almost simultaneous taps count as together`() {
        assertEquals(Press.SINGLE, tap(NEXT, 1000))
        assertEquals(Press.BOTH_OUTER, tap(PREVIOUS, 1100))
    }

    @Test
    fun `middle button is never part of it`() {
        assertEquals(Press.SINGLE, gestures.onDown(NEXT, 1000))
        assertEquals(Press.SINGLE, gestures.onDown(MIDDLE, 1050))
    }
}
