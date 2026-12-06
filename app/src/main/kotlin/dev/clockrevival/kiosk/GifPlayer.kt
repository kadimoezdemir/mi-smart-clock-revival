package dev.clockrevival.kiosk

import android.graphics.ImageDecoder
import android.graphics.drawable.AnimatedImageDrawable
import android.util.Log
import android.view.View
import android.widget.ImageView
import java.io.File
import java.io.IOException
import kotlin.concurrent.thread

/** Spielt ein GIF in [view] ab, in Dauerschleife bis [stop]. Bei mehreren GIFs entscheidet der Zufall. */
class GifPlayer(private val view: ImageView, private val folder: File) {

    /** Ab dem Tastendruck wahr, auch wenn das GIF noch lädt. */
    var isPlaying = false
        private set

    private var playCount = 0

    fun play(onFailed: () -> Unit) {
        isPlaying = true
        val thisPlay = ++playCount
        thread {
            val gif = load()
            view.post {
                // Beim Laden schon wieder beendet oder neu gestartet?
                if (!isPlaying || thisPlay != playCount) return@post
                if (gif == null) {
                    isPlaying = false
                    onFailed()
                    return@post
                }
                view.setImageDrawable(gif)
                view.visibility = View.VISIBLE
                gif.repeatCount = AnimatedImageDrawable.REPEAT_INFINITE
                gif.start()
            }
        }
    }

    fun stop() {
        isPlaying = false
        (view.drawable as? AnimatedImageDrawable)?.stop()
        view.setImageDrawable(null)
        view.visibility = View.GONE
    }

    private fun load(): AnimatedImageDrawable? {
        val file = findGifs().randomOrNull() ?: return null
        return try {
            ImageDecoder.decodeDrawable(ImageDecoder.createSource(file)) as? AnimatedImageDrawable
        } catch (e: IOException) {
            Log.w("Kiosk", "GIF nicht lesbar: ${file.name}", e)
            null
        }
    }

    /** Im Ordner selbst und in seinen Unterordnern, egal wie die heißen. */
    private fun findGifs(): List<File> =
        folder.walk().maxDepth(2)
            .onEnter { !it.name.startsWith(".") }
            .filter { it.isFile && !it.name.startsWith(".") && it.extension.equals("gif", ignoreCase = true) }
            .toList()
}
