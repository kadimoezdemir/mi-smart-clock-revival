package dev.clockrevival.kiosk

/**
 * Entscheidet anhand der Raumhelligkeit, ob Nacht ist. Bekommt einmal pro Sekunde den Wert des
 * Lichtsensors. Ein gleitender Mittelwert gleicht dessen Rauschen aus, zwei verschiedene Schwellen
 * und Wartezeiten verhindern, dass die Anzeige in der Dämmerung oder bei Schatten flackert.
 */
class NightDetector {

    var isNight = false
        private set

    var averageLux: Float? = null
        private set

    /** Seit wann der Wert jenseits der Schwelle liegt, oder null. */
    private var crossedAtMs: Long? = null

    fun update(lux: Float, nowMs: Long): Boolean {
        val average = averageLux?.let { it + (lux - it) * SMOOTHING } ?: lux
        averageLux = average

        val crossed = if (isNight) average >= DAY_LUX else average <= NIGHT_LUX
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
        // Auf der Uhr gemessen: Der Sensor meldet nur ganze Zahlen. Bei Lampenlicht am Abend sind es
        // 2 bis 5 Lux, im Dunkeln 1 oder 0. Im Halbdunkel springt er zwischen 1 und 2, im Mittel 1,6.
        const val NIGHT_LUX = 1.25f
        const val DAY_LUX = 1.7f
        const val NIGHT_DELAY_MS = 4_000L
        const val DAY_DELAY_MS = 2_000L
        const val SMOOTHING = 0.2f
    }
}
