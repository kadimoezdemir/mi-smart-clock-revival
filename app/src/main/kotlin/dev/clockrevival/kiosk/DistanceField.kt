// Mi Smart Clock Revival - https://github.com/kadimoezdemir/mi-smart-clock-revival
// Copyright (c) 2026 Kadim Özdemir
// SPDX-License-Identifier: MIT

package dev.clockrevival.kiosk

import kotlin.math.sqrt

/**
 * Distance of every pixel to the edge of the shape, in pixels. 0 outside the shape.
 * Algorithm: Felzenszwalb & Huttenlocher, "Distance Transforms of Sampled Functions".
 */
fun distanceInside(inside: BooleanArray, width: Int, height: Int): FloatArray {
    val field = FloatArray(width * height) { if (inside[it]) FAR else 0f }
    val longest = maxOf(width, height)
    val line = FloatArray(longest)
    val parabolas = IntArray(longest)
    val borders = FloatArray(longest + 1)

    for (x in 0 until width) transformLine(field, x, width, height, line, parabolas, borders)
    for (y in 0 until height) transformLine(field, y * width, 1, width, line, parabolas, borders)
    for (i in field.indices) field[i] = sqrt(field[i])
    return field
}

private const val FAR = 1e9f

/** Squared distance along a row or column, computed as the lower envelope of parabolas. */
private fun transformLine(
    field: FloatArray, start: Int, step: Int, count: Int,
    line: FloatArray, parabolas: IntArray, borders: FloatArray,
) {
    for (i in 0 until count) line[i] = field[start + i * step]
    var last = 0
    parabolas[0] = 0
    borders[0] = Float.NEGATIVE_INFINITY
    borders[1] = Float.POSITIVE_INFINITY
    for (q in 1 until count) {
        var border: Float
        while (true) {
            val v = parabolas[last]
            border = ((line[q] - line[v]) + (q * q - v * v)) / (2f * (q - v))
            if (border > borders[last]) break
            last--
        }
        last++
        parabolas[last] = q
        borders[last] = border
        borders[last + 1] = Float.POSITIVE_INFINITY
    }
    var k = 0
    for (q in 0 until count) {
        while (borders[k + 1] < q) k++
        val distance = q - parabolas[k]
        field[start + q * step] = distance * distance + line[parabolas[k]]
    }
}
