package dev.clockrevival.kiosk

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class PhotoFolderTest {

    @get:Rule
    val temp = TemporaryFolder()

    private lateinit var folder: PhotoFolder

    @Before
    fun setUp() {
        folder = PhotoFolder(temp.root)
    }

    private fun addPhotos(count: Int) = repeat(count) { temp.newFile("bild%02d.jpg".format(it)) }

    private fun oneRound(step: (File?) -> File?): List<String> {
        var current: File? = null
        return List(folder.photos().size) { step(current)!!.also { current = it }.name }
    }

    @Test
    fun `leerer Ordner`() {
        assertNull(folder.after(null))
    }

    @Test
    fun `ohne Mischen nach Dateiname`() {
        addPhotos(20)
        val names = oneRound(folder::after)
        assertEquals(names.sorted(), names)
    }

    @Test
    fun `gemischt kommt jedes Bild genau einmal dran`() {
        addPhotos(20)
        folder.shuffleSeed = 7
        val names = oneRound(folder::after)
        assertNotEquals(names.sorted(), names)
        assertEquals(20, names.toSet().size)
    }

    @Test
    fun `gemischt führt zurück wieder zum vorigen Bild`() {
        addPhotos(20)
        folder.shuffleSeed = 7
        assertEquals(oneRound(folder::after), oneRound(folder::before).reversed())
    }

    @Test
    fun `jedes Mischen ergibt eine andere Reihenfolge`() {
        addPhotos(20)
        folder.shuffleSeed = 1
        val first = oneRound(folder::after)
        folder.shuffleSeed = 2
        assertNotEquals(first, oneRound(folder::after))
    }

    @Test
    fun `angefangene und fremde Dateien zählen nicht`() {
        temp.newFile("bild.jpg")
        temp.newFile(".syncthing.neu.jpg.tmp")
        temp.newFile("text.txt")
        assertEquals(listOf("bild.jpg"), folder.photos().map { it.name })
        assertEquals(true, folder.isReceiving())
    }
}
