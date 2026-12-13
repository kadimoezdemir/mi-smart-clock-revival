// Mi Smart Clock Revival - https://github.com/kadimoezdemir/mi-smart-clock-revival
// Copyright (c) 2026 Kadim Özdemir
// SPDX-License-Identifier: MIT

package dev.clockrevival.kiosk

import kotlin.math.hypot
import org.junit.Assert.assertEquals
import org.junit.Test

class DistanceFieldTest {

    @Test
    fun `matches the brute force calculation`() {
        val width = 23
        val height = 17
        val inside = BooleanArray(width * height) { i ->
            val x = i % width
            val y = i / width
            hypot(x - 8f, y - 8f) < 6f || (x in 12..20 && y in 3..13)
        }

        val field = distanceInside(inside, width, height)

        for (i in inside.indices) {
            val expected = inside.indices.filter { !inside[it] }
                .minOf { hypot((i % width - it % width).toFloat(), (i / width - it / width).toFloat()) }
            assertEquals("Pixel $i", expected, field[i], 0.001f)
        }
    }
}
