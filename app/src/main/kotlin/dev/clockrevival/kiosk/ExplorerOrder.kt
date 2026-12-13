// Mi Smart Clock Revival - https://github.com/kadimoezdemir/mi-smart-clock-revival
// Copyright (c) 2026 Kadim Özdemir
// SPDX-License-Identifier: MIT

package dev.clockrevival.kiosk

import java.text.Collator
import java.util.Locale

/**
 * Sorts file names like Windows Explorer: numbers by value, so "Photo 2" comes before "Photo 10",
 * ignoring case. The photos appear in the same order as on the PC.
 */
object ExplorerOrder : Comparator<String> {

    private val collator = Collator.getInstance(Locale.GERMAN).apply { strength = Collator.SECONDARY }
    private val chunk = Regex("[0-9]+|[^0-9]+")

    override fun compare(a: String, b: String): Int {
        val first = chunk.findAll(a).map { it.value }.toList()
        val second = chunk.findAll(b).map { it.value }.toList()
        for (i in 0 until minOf(first.size, second.size)) {
            val result = compareChunks(first[i], second[i])
            if (result != 0) return result
        }
        return (first.size - second.size).takeIf { it != 0 } ?: a.compareTo(b)
    }

    private fun compareChunks(a: String, b: String): Int {
        if (!a[0].isDigit() || !b[0].isDigit()) return collator.compare(a, b)
        // Compares numbers of any length without converting them to Long.
        val x = a.trimStart('0')
        val y = b.trimStart('0')
        return if (x.length != y.length) x.length - y.length else x.compareTo(y)
    }
}
