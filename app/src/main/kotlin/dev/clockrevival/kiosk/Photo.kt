package dev.clockrevival.kiosk

import android.graphics.Bitmap
import android.graphics.ImageDecoder
import java.io.File
import java.io.IOException
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** Ein fertig geladenes Bild, passend zum Display verkleinert. */
class Photo(val bitmap: Bitmap) {

    /** Querformat füllt das Display. Quadratische und hochkante Bilder bleiben ganz. */
    val fillsScreen: Boolean = fillsScreen(bitmap.width, bitmap.height)

    companion object {
        private const val SCREEN_WIDTH = 800f
        private const val SCREEN_HEIGHT = 480f

        private fun fillsScreen(width: Int, height: Int) = width >= height * 1.25f

        /** Dreht nach den EXIF-Daten und lädt nie mehr Pixel als nötig, die Uhr hat nur 1 GB RAM. */
        @Throws(IOException::class)
        fun load(file: File): Photo {
            val source = ImageDecoder.createSource(file)
            val bitmap = ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                val width = info.size.width
                val height = info.size.height
                val scaleX = SCREEN_WIDTH / width
                val scaleY = SCREEN_HEIGHT / height
                val scale = if (fillsScreen(width, height)) max(scaleX, scaleY) else min(scaleX, scaleY)
                if (scale < 1) {
                    decoder.setTargetSize(
                        (width * scale).roundToInt().coerceAtLeast(1),
                        (height * scale).roundToInt().coerceAtLeast(1),
                    )
                }
            }
            return Photo(bitmap)
        }
    }
}
