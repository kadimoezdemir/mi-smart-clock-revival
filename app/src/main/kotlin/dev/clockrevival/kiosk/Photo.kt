// Mi Smart Clock Revival - https://github.com/kadimoezdemir/mi-smart-clock-revival
// Copyright (c) 2026 Kadim Özdemir
// SPDX-License-Identifier: MIT

package dev.clockrevival.kiosk

import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.graphics.Rect
import android.util.Log
import java.io.File
import kotlin.math.max
import kotlin.math.roundToInt

private const val SCREEN_WIDTH = 800
private const val SCREEN_HEIGHT = 480

/**
 * Loads a photo so that it fills the display and keeps only the center crop:
 * the clock has just 1 GB of RAM. Rotation follows the EXIF data automatically.
 */
fun loadPhoto(file: File): Bitmap =
    ImageDecoder.decodeBitmap(ImageDecoder.createSource(file)) { decoder, info, _ ->
        val scale = max(
            SCREEN_WIDTH.toFloat() / info.size.width,
            SCREEN_HEIGHT.toFloat() / info.size.height,
        )
        val width = (info.size.width * scale).roundToInt().coerceAtLeast(SCREEN_WIDTH)
        val height = (info.size.height * scale).roundToInt().coerceAtLeast(SCREEN_HEIGHT)
        decoder.setTargetSize(width, height)
        val left = (width - SCREEN_WIDTH) / 2
        val top = (height - SCREEN_HEIGHT) / 2
        decoder.crop = Rect(left, top, left + SCREEN_WIDTH, top + SCREEN_HEIGHT)
    }

/**
 * Runs [decode] and returns null if the file cannot be shown. Damaged files cause an IOException, extreme
 * proportions an IllegalStateException and oversized files an OutOfMemoryError. None of them may end the app:
 * as the home screen it would start again with the same file and crash again.
 */
fun <T> decodeOrNull(file: File, decode: (File) -> T): T? =
    try {
        decode(file)
    } catch (e: Exception) {
        logSkipped(file, e)
    } catch (e: OutOfMemoryError) {
        logSkipped(file, e)
    }

private fun logSkipped(file: File, reason: Throwable): Nothing? {
    Log.w("Kiosk", "Skipped file: ${file.name}", reason)
    return null
}
