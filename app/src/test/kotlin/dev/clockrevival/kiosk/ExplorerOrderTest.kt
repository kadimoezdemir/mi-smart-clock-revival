package dev.clockrevival.kiosk

import org.junit.Assert.assertEquals
import org.junit.Test

class ExplorerOrderTest {

    private fun sorted(vararg names: String) = names.sortedWith(ExplorerOrder)

    @Test
    fun `Zahlen nach ihrem Wert`() {
        assertEquals(
            listOf("Uhr (1).jpg", "Uhr (2).jpg", "Uhr (10).jpg"),
            sorted("Uhr (10).jpg", "Uhr (2).jpg", "Uhr (1).jpg"),
        )
    }

    @Test
    fun `Groß- und Kleinschreibung egal`() {
        assertEquals(listOf("apfel.jpg", "Birne.jpg", "kiwi.jpg"), sorted("kiwi.jpg", "Birne.jpg", "apfel.jpg"))
    }

    @Test
    fun `Namen aus Zahlen und Buchstaben wie bei Downloads`() {
        assertEquals(
            listOf("0e0ae0b6.jpg", "01a0317f.jpg", "104f3109.jpg", "16230d31.jpg", "19293c06.jpg"),
            sorted("16230d31.jpg", "104f3109.jpg", "01a0317f.jpg", "19293c06.jpg", "0e0ae0b6.jpg"),
        )
    }

    @Test
    fun `sehr lange Zahlen`() {
        assertEquals(
            listOf("a 99999999999999999999.jpg", "a 100000000000000000000.jpg"),
            sorted("a 100000000000000000000.jpg", "a 99999999999999999999.jpg"),
        )
    }

    @Test
    fun `Umlaute wie ihr Grundbuchstabe`() {
        assertEquals(listOf("Apfel.jpg", "Äpfel.jpg", "Birne.jpg"), sorted("Birne.jpg", "Äpfel.jpg", "Apfel.jpg"))
    }
}
