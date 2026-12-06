package dev.clockrevival.kiosk

import android.graphics.Bitmap
import android.os.Handler
import android.os.Looper
import android.util.Log
import java.io.File
import java.io.IOException
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import kotlin.random.Random

/**
 * Wechselt die Bilder von selbst und auf Tastendruck. Geladen wird im Hintergrund,
 * [onPhoto] läuft im Haupt-Thread und bekommt null, wenn es kein Bild gibt.
 */
class Slideshow(private val folder: PhotoFolder, private val onPhoto: (Bitmap?) -> Unit) {

    private val mainHandler = Handler(Looper.getMainLooper())
    private val loader = Executors.newSingleThreadExecutor()
    private val waiting = AtomicInteger()
    private val autoAdvance = Runnable { next() }

    private var isRunning = false

    /** Nur im Lade-Thread benutzen. */
    private var current: File? = null

    fun next() = show(folder::after)

    fun previous() = show(folder::before)

    fun show(file: File) = show { file }

    /** Mischt die Bilder neu oder sortiert sie wieder. Schon gedrückte Tasten gelten noch für die alte Reihenfolge. */
    fun setShuffled(shuffled: Boolean) = loader.execute {
        folder.shuffleSeed = if (shuffled) Random.nextInt() else null
    }

    fun pause() {
        isRunning = false
        mainHandler.removeCallbacks(autoAdvance)
    }

    /** Lässt das aktuelle Bild stehen und zählt die Zeit neu. */
    fun resume() {
        isRunning = true
        advanceIn(INTERVAL_MS)
    }

    fun close() {
        pause()
        loader.shutdown()
    }

    private fun show(pick: (File?) -> File?) {
        // Nach einem Tastendruck bleibt das Bild wieder die volle Zeit stehen.
        resume()

        waiting.incrementAndGet()
        loader.execute {
            val newerRequest = waiting.decrementAndGet() > 0
            if (newerRequest) {
                // Bei schnellem Drücken nur weiterzählen, geladen wird erst das letzte Bild.
                current = pick(current)
            } else {
                val photo = loadNext(pick)
                mainHandler.post {
                    onPhoto(photo)
                    // Kurz nach dem Einschalten ist der Speicher noch nicht bereit.
                    if (photo == null && isRunning) advanceIn(RETRY_MS)
                }
            }
        }
    }

    private fun advanceIn(delayMs: Long) {
        mainHandler.removeCallbacks(autoAdvance)
        mainHandler.postDelayed(autoAdvance, delayMs)
    }

    private fun loadNext(pick: (File?) -> File?): Bitmap? {
        repeat(MAX_BROKEN_FILES) {
            val file = pick(current) ?: return null
            current = file
            try {
                return loadPhoto(file)
            } catch (e: IOException) {
                Log.w(TAG, "Bild übersprungen: ${file.name}", e)
            }
        }
        return null
    }

    private companion object {
        const val TAG = "Kiosk"
        const val MAX_BROKEN_FILES = 10
        val INTERVAL_MS = TimeUnit.MINUTES.toMillis(5)
        val RETRY_MS = TimeUnit.SECONDS.toMillis(10)
    }
}
