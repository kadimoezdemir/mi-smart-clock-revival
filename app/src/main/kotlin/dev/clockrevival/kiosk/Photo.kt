// Mi Smart Clock Revival - https://github.com/kadimoezdemir/mi-smart-clock-revival
// Copyright (c) 2026 Kadim Özdemir
// SPDX-License-Identifier: MIT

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
 * Loads a photo so that it fills the display and keeps only the center crop:
 * the clock has just 1 GB of RAM. Rotation follows the EXIF data automatically.
 */
@Throws(IOException::class)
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
