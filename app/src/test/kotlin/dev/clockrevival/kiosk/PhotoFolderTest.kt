// Mi Smart Clock Revival - https://github.com/kadimoezdemir/mi-smart-clock-revival
// Copyright (c) 2026 Kadim Özdemir
// SPDX-License-Identifier: MIT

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

    private fun addPhotos(count: Int) = repeat(count) { temp.newFile("photo%02d.jpg".format(it)) }

    private fun oneRound(step: (File?) -> File?): List<String> {
        var current: File? = null
        return List(folder.photos().size) { step(current)!!.also { current = it }.name }
    }

    @Test
    fun `empty folder`() {
        assertNull(folder.after(null))
    }

    @Test
    fun `sorted by file name without shuffling`() {
        addPhotos(20)
        val names = oneRound(folder::after)
        assertEquals(names.sorted(), names)
    }

    @Test
    fun `shuffled order shows every photo exactly once`() {
        addPhotos(20)
        folder.shuffleSeed = 7
        val names = oneRound(folder::after)
        assertNotEquals(names.sorted(), names)
        assertEquals(20, names.toSet().size)
    }

    @Test
    fun `going back in shuffled order returns to the previous photo`() {
        addPhotos(20)
        folder.shuffleSeed = 7
        assertEquals(oneRound(folder::after), oneRound(folder::before).reversed())
    }

    @Test
    fun `every shuffle gives a different order`() {
        addPhotos(20)
        folder.shuffleSeed = 1
        val first = oneRound(folder::after)
        folder.shuffleSeed = 2
        assertNotEquals(first, oneRound(folder::after))
    }

    @Test
    fun `ignores partial and unrelated files`() {
        temp.newFile("photo.jpg")
        temp.newFile(".syncthing.new.jpg.tmp")
        temp.newFile("text.txt")
        assertEquals(listOf("photo.jpg"), folder.photos().map { it.name })
        assertEquals(true, folder.isReceiving())
    }
}
