// Mi Smart Clock Revival - https://github.com/kadimoezdemir/mi-smart-clock-revival
// Copyright (c) 2026 Kadim Özdemir
// SPDX-License-Identifier: MIT

package dev.clockrevival.kiosk

import java.io.File
import kotlin.random.Random

/**
 * The slideshow photos. The folder is read again every time, so that added and
 * deleted photos are picked up without a restart.
 */
class PhotoFolder(private val dir: File) {

    /**
     * Without a value the photos are sorted by file name like in Windows Explorer, otherwise shuffled. The same value always
     * gives the same order, which is what makes "previous photo" return to the actual previous one.
     */
    @Volatile
    var shuffleSeed: Int? = null

    /** The photo after [current]. Wraps around after the last one. */
    fun after(current: File?): File? {
        val order = order()
        val photos = photos().sortedWith(order)
        return photos.firstOrNull { current != null && order.compare(it, current) > 0 } ?: photos.firstOrNull()
    }

    /** The photo before [current]. Wraps around before the first one. */
    fun before(current: File?): File? {
        val order = order()
        val photos = photos().sortedWith(order)
        return photos.lastOrNull { current != null && order.compare(it, current) < 0 } ?: photos.lastOrNull()
    }

    fun photos(): List<File> =
        dir.listFiles { file -> !file.name.startsWith(".") && file.extension.lowercase() in EXTENSIONS }
            .orEmpty()
            .toList()

    /** Whether a photo is being received. Syncthing stores it as ".syncthing.….tmp" until it is complete. */
    fun isReceiving(): Boolean {
        val recently = System.currentTimeMillis() - 10_000
        val unfinished = dir.listFiles { file -> file.name.startsWith(".syncthing.") }.orEmpty()
        return unfinished.any { it.lastModified() > recently }
    }

    private fun order(): Comparator<File> {
        val byName = compareBy<File, String>(ExplorerOrder) { it.name }
        val seed = shuffleSeed ?: return byName
        return compareBy<File> { Random(seed xor it.name.hashCode()).nextInt() }.then(byName)
    }

    private companion object {
        val EXTENSIONS = setOf("jpg", "jpeg", "png", "webp", "heic")
    }
}
