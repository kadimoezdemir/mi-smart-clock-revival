package dev.clockrevival.kiosk

import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.sin

/** Ein kurzer, weicher Ton wie von einem Holzstab, der [start] Sekunden nach dem Anfang anklingt. */
class Note(val frequency: Double, val start: Double = 0.0, val decay: Double = 0.03)

const val SAMPLE_RATE = 48_000

/** Berechnet die Töne, so braucht die App keine Klangdateien. */
fun tones(vararg notes: Note): ShortArray {
    val end = notes.maxOf { it.start + it.decay * 8 }
    val sound = DoubleArray((end * SAMPLE_RATE).toInt()) { i ->
        val time = i.toDouble() / SAMPLE_RATE
        notes.sumOf { if (time < it.start) 0.0 else pluck(it, time - it.start) }
    }
    val loudest = sound.maxOf { kotlin.math.abs(it) }
    return ShortArray(sound.size) { i -> (sound[i] / loudest * 0.8 * Short.MAX_VALUE).toInt().toShort() }
}

/** Der hohe Anteil verklingt schneller als der Grundton, das macht den Anschlag knackig. */
private fun pluck(note: Note, time: Double): Double {
    fun wave(multiple: Double, decay: Double) =
        sin(2 * PI * note.frequency * multiple * time) * exp(-time / decay)

    val attack = min(1.0, time / 0.001)
    return attack * (wave(1.0, note.decay) + 0.35 * wave(2.0, note.decay / 2) + 0.3 * wave(4.0, note.decay / 6))
}
