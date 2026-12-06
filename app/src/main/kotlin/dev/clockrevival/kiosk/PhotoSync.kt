package dev.clockrevival.kiosk

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import java.io.File
import kotlin.concurrent.thread

/**
 * Wartet auf neue Bilder. Übertragen werden sie von Syncthing, die App selbst braucht kein Netzwerk.
 *
 * [onDone] läuft im Haupt-Thread und bekommt die seit dem letzten Mal neuen Bilder.
 */
class PhotoSync(
    context: Context,
    private val folder: PhotoFolder,
    private val onDone: (List<File>) -> Unit,
) {
    private val preferences = context.getSharedPreferences("sync", Context.MODE_PRIVATE)
    private val mainHandler = Handler(Looper.getMainLooper())
    private var isRunning = false

    init {
        // Beim allerersten Start sind nicht alle Bilder neu.
        if (!preferences.contains(KNOWN)) folder.photos().takeIf { it.isNotEmpty() }?.let(::remember)
    }

    fun start() {
        if (isRunning) return
        isRunning = true
        thread {
            val newPhotos = waitForPhotos()
            mainHandler.post {
                isRunning = false
                onDone(newPhotos)
            }
        }
    }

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
        const val KNOWN = "known"

        /** Der PC meldet neue Bilder erst nach rund 10 Sekunden. */
        const val FIRST_PHOTO_MS = 20_000L
        const val NEXT_PHOTO_MS = 4_000L
        const val MAX_MS = 120_000L
    }
}
