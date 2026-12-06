package dev.clockrevival.kiosk

import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.graphics.Rect
import java.io.File
import java.io.IOException
import kotlin.math.max
import kotlin.math.roundToInt

private const val SCREEN_WIDTH = 800
private const val SCREEN_HEIGHT = 480

/**
 * Lädt ein Bild so, dass es das Display füllt, und behält nur den mittleren Ausschnitt:
 * Die Uhr hat nur 1 GB RAM. Gedreht wird automatisch nach den EXIF-Daten.
 */
@Throws(IOException::class)
fun loadPhoto(file: File): Bitmap =
    ImageDecoder.decodeBitmap(ImageDecoder.createSource(file)) { decoder, info, _ ->
        val scale = max(
            SCREEN_WIDTH.toFloat() / info.size.width,
            SCREEN_HEIGHT.toFloat() / info.size.height,
        )
        // Zu kleine Bilder vergrößert erst die Anzeige.
        if (scale < 1) {
            val width = (info.size.width * scale).roundToInt().coerceAtLeast(SCREEN_WIDTH)
            val height = (info.size.height * scale).roundToInt().coerceAtLeast(SCREEN_HEIGHT)
            decoder.setTargetSize(width, height)
            val left = (width - SCREEN_WIDTH) / 2
            val top = (height - SCREEN_HEIGHT) / 2
            decoder.crop = Rect(left, top, left + SCREEN_WIDTH, top + SCREEN_HEIGHT)
        }
    }
