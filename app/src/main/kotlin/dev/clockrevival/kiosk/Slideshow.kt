// Mi Smart Clock Revival - https://github.com/kadimoezdemir/mi-smart-clock-revival
// Copyright (c) 2026 Kadim Özdemir
// SPDX-License-Identifier: MIT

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
 * Changes the photos automatically and on button presses. Loading happens in the background,
 * [onPhoto] runs on the main thread and receives null if there is no photo.
 */
class Slideshow(private val folder: PhotoFolder, private val onPhoto: (Bitmap?) -> Unit) {

    private val mainHandler = Handler(Looper.getMainLooper())
    private val loader = Executors.newSingleThreadExecutor()
    private val waiting = AtomicInteger()
    private val autoAdvance = Runnable { next() }

    private var isRunning = false

    /** Use on the loader thread only. */
    private var current: File? = null

    fun next() = show(folder::after)

    fun previous() = show(folder::before)

    fun show(file: File) = show { file }

    /** Shuffles the photos or sorts them again. Buttons already pressed still apply to the old order. */
    fun setShuffled(shuffled: Boolean) = loader.execute {
        folder.shuffleSeed = if (shuffled) Random.nextInt() else null
    }

    fun pause() {
        isRunning = false
        mainHandler.removeCallbacks(autoAdvance)
    }

    /** Keeps the current photo and restarts the timer. */
    fun resume() {
        isRunning = true
        advanceIn(INTERVAL_MS)
    }

    fun close() {
        pause()
        loader.shutdown()
    }

    private fun show(pick: (File?) -> File?) {
        // After a button press the photo stays for the full interval again.
        resume()

        waiting.incrementAndGet()
        loader.execute {
            val newerRequest = waiting.decrementAndGet() > 0
            if (newerRequest) {
                // On rapid presses only keep counting, just the last photo is loaded.
                current = pick(current)
            } else {
                val photo = loadNext(pick)
                mainHandler.post {
                    onPhoto(photo)
                    // Shortly after booting the storage is not ready yet.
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
                Log.w(TAG, "Skipped photo: ${file.name}", e)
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
