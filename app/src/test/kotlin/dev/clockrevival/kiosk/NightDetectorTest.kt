package dev.clockrevival.kiosk

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NightDetectorTest {

    private val detector = NightDetector()
    private var nowMs = 0L

    /** Meldet wie die App einmal pro Sekunde denselben Wert. */
    private fun lux(value: Float, seconds: Int): Boolean {
        repeat(seconds) {
            nowMs += 1_000
            detector.update(value, nowMs)
        }
        return detector.isNight
    }

    @Test
    fun `startet am Tag`() = assertFalse(detector.isNight)

    @Test
    fun `wird erst nach der Wartezeit Nacht`() {
        assertFalse(lux(0f, seconds = 10))
        assertTrue(lux(0f, seconds = 1))
    }

    @Test
    fun `kurzer Schatten loest keine Nacht aus`() {
        lux(0f, seconds = 8)
        lux(50f, seconds = 1)
        assertFalse(lux(0f, seconds = 8))
    }

    @Test
    fun `zwischen den Schwellen bleibt alles wie es ist`() {
        assertFalse(lux(2f, seconds = 60))
        lux(0f, seconds = 11)
        assertTrue(lux(2f, seconds = 60))
    }

    @Test
    fun `wird bei Licht wieder Tag`() {
        lux(0f, seconds = 11)
        assertTrue(lux(50f, seconds = 2))
        assertFalse(lux(50f, seconds = 1))
    }
}
