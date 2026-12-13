// Mi Smart Clock Revival - https://github.com/kadimoezdemir/mi-smart-clock-revival
// Copyright (c) 2026 Kadim Özdemir
// SPDX-License-Identifier: MIT

package dev.clockrevival.kiosk

import org.junit.Assert.assertEquals
import org.junit.Test

class ExplorerOrderTest {

    private fun sorted(vararg names: String) = names.sortedWith(ExplorerOrder)

    @Test
    fun `sorts numbers by value`() {
        assertEquals(
            listOf("clock (1).jpg", "clock (2).jpg", "clock (10).jpg"),
            sorted("clock (10).jpg", "clock (2).jpg", "clock (1).jpg"),
        )
    }

    @Test
    fun `ignores case`() {
        assertEquals(listOf("apple.jpg", "Banana.jpg", "cherry.jpg"), sorted("cherry.jpg", "Banana.jpg", "apple.jpg"))
    }

    @Test
    fun `mixed digits and letters as in downloaded files`() {
        assertEquals(
            listOf("0e0ae0b6.jpg", "01a0317f.jpg", "104f3109.jpg", "16230d31.jpg", "19293c06.jpg"),
            sorted("16230d31.jpg", "104f3109.jpg", "01a0317f.jpg", "19293c06.jpg", "0e0ae0b6.jpg"),
        )
    }

    @Test
    fun `very long numbers`() {
        assertEquals(
            listOf("a 99999999999999999999.jpg", "a 100000000000000000000.jpg"),
            sorted("a 100000000000000000000.jpg", "a 99999999999999999999.jpg"),
        )
    }

    @Test
    fun `umlauts sort like their base letter`() {
        assertEquals(listOf("Apfel.jpg", "Äpfel.jpg", "Birne.jpg"), sorted("Birne.jpg", "Äpfel.jpg", "Apfel.jpg"))
    }
}
