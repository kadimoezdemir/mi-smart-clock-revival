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
    fun `langsames Drücken zählt einzeln`() {
        assertEquals(Press.SINGLE, tap(NEXT, 1000))
        assertEquals(Press.SINGLE, tap(NEXT, 1400))
        assertEquals(Press.SINGLE, tap(PREVIOUS, 1900))
    }

    @Test
    fun `nach einem Doppelklick beginnt alles von vorn`() {
        assertEquals(Press.SINGLE, tap(PREVIOUS, 1000))
        assertEquals(Press.DOUBLE, tap(PREVIOUS, 1200))
        assertEquals(Press.SINGLE, tap(PREVIOUS, 1400))
    }

    @Test
    fun `die mittlere Taste hat mehr Zeit für den Doppelklick`() {
        assertEquals(Press.SINGLE, tap(MIDDLE, 1000))
        assertEquals(Press.DOUBLE, tap(MIDDLE, 1450))
    }

    @Test
    fun `beide äußeren Tasten zusammen`() {
        assertEquals(Press.SINGLE, gestures.onDown(PREVIOUS, 1000))
        assertEquals(Press.BOTH_OUTER, gestures.onDown(NEXT, 1300))
    }

    @Test
    fun `fast gleichzeitig angetippt gilt auch als zusammen`() {
        assertEquals(Press.SINGLE, tap(NEXT, 1000))
        assertEquals(Press.BOTH_OUTER, tap(PREVIOUS, 1100))
    }

    @Test
    fun `die mittlere Taste gehört nie dazu`() {
        assertEquals(Press.SINGLE, gestures.onDown(NEXT, 1000))
        assertEquals(Press.SINGLE, gestures.onDown(MIDDLE, 1050))
    }
}
