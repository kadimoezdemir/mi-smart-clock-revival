package dev.clockrevival.kiosk

import java.io.File
import kotlin.random.Random

/**
 * Die Bilder der Diashow. Der Ordner wird jedes Mal neu gelesen, damit neue und
 * gelöschte Bilder ohne Neustart berücksichtigt werden.
 */
class PhotoFolder(private val dir: File) {

    /**
     * Ohne Wert sind die Bilder nach Dateiname sortiert wie im Windows-Explorer, sonst gemischt. Der gleiche Wert ergibt immer
     * die gleiche Reihenfolge, nur so kommt man mit "Bild zurück" wirklich zum vorigen Bild.
     */
    @Volatile
    var shuffleSeed: Int? = null

    /** Das Bild nach [current]. Nach dem letzten geht es von vorn los. */
    fun after(current: File?): File? {
        val order = order()
        val photos = photos().sortedWith(order)
        return photos.firstOrNull { current != null && order.compare(it, current) > 0 } ?: photos.firstOrNull()
    }

    /** Das Bild vor [current]. Vor dem ersten kommt das letzte. */
    fun before(current: File?): File? {
        val order = order()
        val photos = photos().sortedWith(order)
        return photos.lastOrNull { current != null && order.compare(it, current) < 0 } ?: photos.lastOrNull()
    }

    fun photos(): List<File> =
        dir.listFiles { file -> !file.name.startsWith(".") && file.extension.lowercase() in EXTENSIONS }
            .orEmpty()
            .toList()

    /** Ob gerade ein Bild ankommt. Syncthing legt es bis zum Ende als ".syncthing.….tmp" ab. */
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
