// Mi Smart Clock Revival - https://github.com/kadimoezdemir/mi-smart-clock-revival
// Copyright (c) 2026 Kadim Özdemir
// SPDX-License-Identifier: MIT

package dev.clockrevival.kiosk

import android.graphics.ImageDecoder
import android.graphics.drawable.AnimatedImageDrawable
import android.view.View
import android.widget.ImageView
import java.io.File
import kotlin.concurrent.thread

/** Plays a GIF in [view], looping until [stop]. Picks one at random if there are several. */
class GifPlayer(private val view: ImageView, private val folder: File) {

    /** True from the button press on, even while the GIF is still loading. */
    var isPlaying = false
        private set

    private var playCount = 0

    fun play(onFailed: () -> Unit) {
        isPlaying = true
        val thisPlay = ++playCount
        thread {
            val gif = load()
            view.post {
                // Stopped or restarted while loading?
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
        return decodeOrNull(file) {
            ImageDecoder.decodeDrawable(ImageDecoder.createSource(it)) { _, info, _ ->
                require(maxOf(info.size.width, info.size.height) <= MAX_SIDE) { "Too large: ${info.size}" }
            } as? AnimatedImageDrawable
        }
    }

    /** In the folder itself and in its subfolders, whatever they are called. */
    private fun findGifs(): List<File> =
        folder.walk().maxDepth(2)
            .onEnter { !it.name.startsWith(".") }
            .filter { it.isFile && !it.name.startsWith(".") && it.extension.equals("gif", ignoreCase = true) }
            .toList()

    private companion object {
        /** Larger GIFs use so much memory that Android stops other apps, Syncthing among them. */
        const val MAX_SIDE = 2000
    }
}
