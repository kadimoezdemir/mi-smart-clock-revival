package dev.clockrevival.kiosk

/**
 * Entscheidet anhand der Raumhelligkeit, ob Nacht ist. Bekommt einmal pro Sekunde den Wert des
 * Lichtsensors. Nacht ist erst, wenn es richtig dunkel ist, nicht schon bei gedämpftem Licht.
 * Ein langsamer Mittelwert gleicht das Rauschen aus, zwei verschiedene Schwellen und Wartezeiten
 * verhindern, dass die Anzeige in der Dämmerung oder bei Schatten flackert.
 */
class NightDetector {

    var isNight = false
        private set

    /** Für die Helligkeit des Displays, folgt dem Licht schnell. */
    var averageLux: Float? = null
        private set

    /** Für die Nacht, langsam: Einzelne niedrige Werte im Halbdunkel sollen nicht reichen. */
    private var darkness: Float? = null

    /** Seit wann der Wert jenseits der Schwelle liegt, oder null. */
    private var crossedAtMs: Long? = null

    fun update(lux: Float, nowMs: Long): Boolean {
        val average = averageLux?.let { it + (lux - it) * SMOOTHING } ?: lux
        averageLux = average
        // Beim Start wie bei gedämpftem Licht beginnen, ein einzelner Wert sagt noch nichts.
        // Helles Licht begrenzen, sonst dauert es nach dem Ausschalten ewig, bis der Wert unten ist.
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
        // Auf der Uhr gemessen: Der Sensor meldet nur ganze Zahlen. Bei Lampenlicht am Abend sind es
        // 2 bis 5 Lux, im Dunkeln 1 oder 0. Im Halbdunkel springt er zwischen 1 und 2, im Mittel 1,5.
        // Nacht wird es also erst, wenn er fast nur noch 1 oder 0 meldet, nach etwa einer halben Minute.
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
