// Mi Smart Clock Revival - https://github.com/kadimoezdemir/mi-smart-clock-revival
// Copyright (c) 2026 Kadim Özdemir
// SPDX-License-Identifier: MIT

package dev.clockrevival.kiosk

import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.sin

/** A short, soft tone like a wooden bar, starting [start] seconds after the beginning. */
class Note(val frequency: Double, val start: Double = 0.0, val decay: Double = 0.03)

const val SAMPLE_RATE = 48_000

/** Computes the tones, so the app needs no audio files. */
fun tones(vararg notes: Note): ShortArray {
    val end = notes.maxOf { it.start + it.decay * 8 }
    val sound = DoubleArray((end * SAMPLE_RATE).toInt()) { i ->
        val time = i.toDouble() / SAMPLE_RATE
        notes.sumOf { if (time < it.start) 0.0 else pluck(it, time - it.start) }
    }
    val loudest = sound.maxOf { kotlin.math.abs(it) }
    return ShortArray(sound.size) { i -> (sound[i] / loudest * 0.6 * Short.MAX_VALUE).toInt().toShort() }
}

/** Almost only the fundamental and a soft attack, for a muted sound. */
private fun pluck(note: Note, time: Double): Double {
    fun wave(multiple: Double, decay: Double) =
        sin(2 * PI * note.frequency * multiple * time) * exp(-time / decay)

    val attack = min(1.0, time / 0.004)
    return attack * (wave(1.0, note.decay) + 0.12 * wave(2.0, note.decay / 2))
}
