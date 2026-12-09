package dev.clockrevival.kiosk

import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import kotlin.math.abs
import kotlin.math.ln

/**
 * Regelt die Helligkeit nach dem Lichtsensor. [onChange] läuft im Haupt-Thread und
 * bekommt die Helligkeit von 0 bis 1 und ob der Nachtmodus gilt.
 */
class Brightness(
    private val sensors: SensorManager,
    private val onChange: (level: Float, isNight: Boolean) -> Unit,
) : SensorEventListener {

    /** Volle Helligkeit statt automatischer. Im Dunkeln gilt trotzdem der Nachtmodus. */
    var alwaysFull = false
        private set

    private val handler = Handler(Looper.getMainLooper())
    private val nightDetector = NightDetector()
    private var lux: Float? = null
    private var level = Float.NaN
    private var isNight = false

    /** Bis dahin bleibt die Diashow an, auch wenn es dunkel ist. */
    private var awakeUntil = 0L

    fun start() {
        sensors.getDefaultSensor(Sensor.TYPE_LIGHT)?.let {
            sensors.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL)
        }
        handler.post(::tick)
    }

    fun stop() {
        sensors.unregisterListener(this)
        handler.removeCallbacksAndMessages(null)
    }

    fun toggleAlwaysFull() {
        alwaysFull = !alwaysFull
        update()
    }

    /** Nach einem Tastendruck: [WAKE_MS] lang kein Nachtmodus, mit jedem weiteren Druck von vorn. */
    fun keepAwake() {
        awakeUntil = SystemClock.elapsedRealtime() + WAKE_MS
        update()
    }

    override fun onSensorChanged(event: SensorEvent) {
        lux = event.values[0]
    }

    override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) = Unit

    // Der Sensor meldet sich nur bei Änderungen, die Wartezeiten brauchen aber einen Takt.
    private fun tick() {
        lux?.let { nightDetector.update(it, SystemClock.elapsedRealtime()) }
        update()
        handler.postDelayed(::tick, TICK_MS)
    }

    private fun update() {
        val lux = nightDetector.averageLux
        val newIsNight = nightDetector.isNight && SystemClock.elapsedRealtime() >= awakeUntil
        val newLevel = when {
            newIsNight -> NIGHT_LEVEL
            alwaysFull || lux == null -> 1f
            else -> dayLevel(lux)
        }
        if (newIsNight == isNight && abs(newLevel - level) < 0.02f) return
        level = newLevel
        isNight = newIsNight
        onChange(level, isNight)
    }

    // Logarithmisch, weil das Auge Helligkeit auch so wahrnimmt.
    private fun dayLevel(lux: Float): Float =
        (ln(1 + lux) / ln(1 + FULL_LUX)).coerceIn(MIN_DAY_LEVEL, 1f)

    private companion object {
        const val TICK_MS = 1_000L
        const val FULL_LUX = 300f
        const val MIN_DAY_LEVEL = 0.1f
        const val NIGHT_LEVEL = 0.004f
        val WAKE_MS = java.util.concurrent.TimeUnit.MINUTES.toMillis(5)
    }
}
