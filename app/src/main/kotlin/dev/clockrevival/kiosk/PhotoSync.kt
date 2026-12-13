// Mi Smart Clock Revival - https://github.com/kadimoezdemir/mi-smart-clock-revival
// Copyright (c) 2026 Kadim Özdemir
// SPDX-License-Identifier: MIT

package dev.clockrevival.kiosk

import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import java.io.File
import kotlin.concurrent.thread

/**
 * Waits for new photos. Syncthing transfers them, the app itself needs no network access.
 *
 * [onDone] runs on the main thread and receives the photos added since the last time.
 */
class PhotoSync(
    private val context: Context,
    private val folder: PhotoFolder,
    private val onDone: (List<File>) -> Unit,
) {
    private val preferences = context.getSharedPreferences("sync", Context.MODE_PRIVATE)
    private val mainHandler = Handler(Looper.getMainLooper())
    private var isRunning = false

    init {
        // On the very first start, existing photos do not count as new.
        if (!preferences.contains(KNOWN)) folder.photos().takeIf { it.isNotEmpty() }?.let(::remember)
    }

    fun start() {
        if (isRunning) return
        isRunning = true
        wakeSyncthing()
        thread {
            val newPhotos = waitForPhotos()
            mainHandler.post {
                isRunning = false
                onDone(newPhotos)
            }
        }
    }

    /** After booting, Android holds back the start signal for Syncthing until something wakes the app. */
    fun wakeSyncthing() = context.sendBroadcast(
        Intent("$SYNCTHING.action.START")
            .setClassName(SYNCTHING, "com.nutomic.syncthingandroid.receiver.AppConfigReceiver"),
    )

    private fun waitForPhotos(): List<File> {
        val known = preferences.getStringSet(KNOWN, null).orEmpty()
        val start = SystemClock.elapsedRealtime()
        var quietSince = start
        var newPhotos = emptyList<File>()
        while (true) {
            val photos = folder.photos()
            val found = photos.filter { it.name !in known }
            val now = SystemClock.elapsedRealtime()
            if (found.size != newPhotos.size || folder.isReceiving()) quietSince = now
            newPhotos = found

            val patience = if (found.isEmpty()) FIRST_PHOTO_MS else NEXT_PHOTO_MS
            if (now - quietSince >= patience || now - start >= MAX_MS) {
                remember(photos)
                return newPhotos
            }
            Thread.sleep(500)
        }
    }

    private fun remember(photos: List<File>) =
        preferences.edit().putStringSet(KNOWN, photos.map { it.name }.toSet()).apply()

    private companion object {
        const val SYNCTHING = "com.github.catfriend1.syncthingfork"
        const val KNOWN = "known"

        /** The PC announces new photos only after about 10 seconds, even later right after booting. */
        const val FIRST_PHOTO_MS = 30_000L
        const val NEXT_PHOTO_MS = 4_000L
        const val MAX_MS = 120_000L
    }
}
