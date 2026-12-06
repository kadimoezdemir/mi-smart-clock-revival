package dev.clockrevival.kiosk

import android.view.KeyEvent

/** Die drei Tasten oben auf der Uhr, von links nach rechts. */
enum class ClockButton(private val keyCode: Int) {
    PREVIOUS(KeyEvent.KEYCODE_VOLUME_DOWN),

    /** Meldet ab Werk POWER. Erst das Keylayout für mtk-pmic-keys macht daraus F9. */
    BRIGHTNESS(KeyEvent.KEYCODE_F9),

    NEXT(KeyEvent.KEYCODE_VOLUME_UP);

    companion object {
        fun fromKeyCode(keyCode: Int): ClockButton? = entries.find { it.keyCode == keyCode }
    }
}
