// Mi Smart Clock Revival - https://github.com/kadimoezdemir/mi-smart-clock-revival
// Copyright (c) 2026 Kadim Özdemir
// SPDX-License-Identifier: MIT

package dev.clockrevival.kiosk

import android.view.KeyEvent

/** The three buttons on top of the clock, from left to right. */
enum class ClockButton(private val keyCode: Int) {
    PREVIOUS(KeyEvent.KEYCODE_VOLUME_DOWN),

    /** Reports POWER by default. The key layout for mtk-pmic-keys turns it into F9. */
    MIDDLE(KeyEvent.KEYCODE_F9),

    NEXT(KeyEvent.KEYCODE_VOLUME_UP);

    companion object {
        fun fromKeyCode(keyCode: Int): ClockButton? = entries.find { it.keyCode == keyCode }
    }
}
