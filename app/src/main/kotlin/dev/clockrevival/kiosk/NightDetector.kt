package dev.clockrevival.kiosk

/**
 * Entscheidet anhand der Raumhelligkeit, ob Nacht ist. Zwei verschiedene Schwellen und
 * Wartezeiten verhindern, dass die Anzeige in der Dämmerung oder bei Schatten flackert.
 */
class NightDetector {

    var isNight = false
        private set

    /** Seit wann der Wert jenseits der Schwelle liegt, oder null. */
    private var crossedAtMs: Long? = null

    fun update(lux: Float, nowMs: Long): Boolean {
        val crossed = if (isNight) lux >= DAY_LUX else lux <= NIGHT_LUX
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

    companion object {
        // Auf der Uhr gemessen: Der Sensor meldet bei Lampenlicht am Abend nur 2 bis 5 Lux.
        const val NIGHT_LUX = 1f
        const val DAY_LUX = 2.5f
        const val NIGHT_DELAY_MS = 10_000L
        const val DAY_DELAY_MS = 2_000L
    }
}
