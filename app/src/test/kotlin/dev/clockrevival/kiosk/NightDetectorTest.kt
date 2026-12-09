package dev.clockrevival.kiosk

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NightDetectorTest {

    private val detector = NightDetector()
    private var nowMs = 0L

    /** Meldet wie die App einmal pro Sekunde einen Wert, immer reihum. */
    private fun lux(vararg values: Float, seconds: Int): Boolean {
        repeat(seconds) {
            nowMs += 1_000
            detector.update(values[it % values.size], nowMs)
        }
        return detector.isNight
    }

    @Test
    fun `startet am Tag`() = assertFalse(detector.isNight)

    @Test
    fun `startet im Halbdunkel nicht mit Nacht, auch wenn der erste Wert 1 ist`() =
        assertFalse(lux(1f, 2f, 2f, 1f, seconds = 600))

    @Test
    fun `Lampenlicht am Abend ist noch Tag`() = assertFalse(lux(2f, seconds = 600))

    @Test
    fun `Halbdunkel mit springendem Sensor bleibt Tag`() {
        lux(2f, seconds = 60)
        assertFalse(lux(2f, 1f, 2f, 2f, 1f, seconds = 600))
    }

    @Test
    fun `gedaempftes Licht wie auf der Uhr gemessen bleibt Tag`() {
        lux(2f, seconds = 60)
        // Halb 1, halb 2, auch mal zehnmal hintereinander 1.
        assertFalse(lux(1f, 2f, 1f, 1f, 2f, 2f, 1f, 2f, seconds = 1800))
        assertFalse(lux(1f, 1f, 1f, 1f, 1f, 1f, 1f, 1f, 1f, 1f, 2f, 2f, 2f, 2f, 2f, 2f, 2f, 2f, 2f, 2f, seconds = 1800))
    }

    @Test
    fun `Licht aus wird Nacht, auch wenn der Sensor nie unter 1 geht`() {
        lux(2f, seconds = 60)
        assertFalse(lux(1f, seconds = 15))
        assertTrue(lux(1f, seconds = 45))
    }

    @Test
    fun `aus hellem Licht wird Nacht`() {
        lux(50f, seconds = 60)
        assertTrue(lux(0f, seconds = 60))
    }

    @Test
    fun `kurzer Schatten loest keine Nacht aus`() {
        lux(5f, seconds = 60)
        lux(0f, seconds = 5)
        assertFalse(lux(5f, seconds = 60))
    }

    @Test
    fun `bleibt nachts Nacht, auch wenn der Sensor ab und zu springt`() {
        lux(1f, seconds = 60)
        assertTrue(lux(1f, 1f, 1f, 2f, seconds = 600))
    }

    @Test
    fun `wird bei Lampenlicht wieder Tag`() {
        assertTrue(lux(1f, seconds = 60))
        assertFalse(lux(2f, seconds = 15))
    }
}
