package dev.clockrevival.kiosk

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack

/** Ein kurzes Geräusch für jede Taste, beim Doppelklick klingen zwei Töne. */
class ButtonSounds {

    private val clicks = mapOf(
        ClockButton.PREVIOUS to track(tones(Note(660.0))),
        ClockButton.MIDDLE to track(tones(Note(740.0))),
        ClockButton.NEXT to track(tones(Note(880.0))),
    )
    private val double = track(tones(Note(784.0), Note(1175.0, start = 0.07, decay = 0.06)))
    private val both = track(
        tones(Note(659.0), Note(880.0, start = 0.08), Note(1319.0, start = 0.16, decay = 0.08)),
    )

    fun play(button: ClockButton, press: Press) = when (press) {
        Press.SINGLE -> restart(clicks.getValue(button))
        Press.DOUBLE -> restart(double)
        Press.BOTH_OUTER -> restart(both)
    }

    fun release() = (clicks.values + double + both).forEach { it.release() }

    private fun restart(track: AudioTrack) {
        track.stop()
        track.reloadStaticData()
        track.play()
    }

    private fun track(samples: ShortArray): AudioTrack =
        AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build(),
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(SAMPLE_RATE)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build(),
            )
            .setTransferMode(AudioTrack.MODE_STATIC)
            .setBufferSizeInBytes(samples.size * Short.SIZE_BYTES)
            .build()
            .apply { write(samples, 0, samples.size) }
}
