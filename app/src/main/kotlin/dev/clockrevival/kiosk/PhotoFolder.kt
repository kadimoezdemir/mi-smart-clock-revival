package dev.clockrevival.kiosk

import java.io.File

/**
 * Die Bilder der Diashow, nach Dateiname sortiert. Der Ordner wird jedes Mal neu
 * gelesen, damit neue und gelöschte Bilder ohne Neustart berücksichtigt werden.
 */
class PhotoFolder(private val dir: File) {

    /** Das Bild nach [current]. Nach dem letzten geht es von vorn los. */
    fun after(current: File?): File? {
        val photos = list()
        return photos.firstOrNull { current != null && it.name > current.name } ?: photos.firstOrNull()
    }

    /** Das Bild vor [current]. Vor dem ersten kommt das letzte. */
    fun before(current: File?): File? {
        val photos = list()
        return photos.lastOrNull { current != null && it.name < current.name } ?: photos.lastOrNull()
    }

    private fun list(): List<File> =
        dir.listFiles { file -> !file.name.startsWith(".") && file.extension.lowercase() in EXTENSIONS }
            .orEmpty()
            .sortedBy { it.name }

    private companion object {
        val EXTENSIONS = setOf("jpg", "jpeg", "png", "webp", "heic")
    }
}
