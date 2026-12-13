// Mi Smart Clock Revival - https://github.com/kadimoezdemir/mi-smart-clock-revival
// Copyright (c) 2026 Kadim Özdemir
// SPDX-License-Identifier: MIT

package dev.clockrevival.kiosk

import android.content.SharedPreferences

/** Adjustable properties of the glass clock. Sizes are relative to the digit height. */
enum class GlassSetting(val label: Int, val min: Float, val max: Float, val default: Float) {
    HEIGHT(R.string.glass_height, 0.35f, 0.95f, 0.72f),
    WIDTH(R.string.glass_width, 0.1f, 0.45f, 0.237f),
    STROKE(R.string.glass_stroke, 0.04f, 0.18f, 0.104f),
    GAP(R.string.glass_gap, 0.01f, 0.16f, 0.06f),
    MILK(R.string.glass_milk, 0f, 0.7f, 0.07f),
    BLUR(R.string.glass_blur, 0f, 12f, 2.4f),
    REFRACTION(R.string.glass_refraction, 0f, 3f, 2f),
    SHINE(R.string.glass_shine, 0f, 1.4f, 0.69f),
}

/** The glass clock settings, stored persistently. */
class GlassStyle(private val preferences: SharedPreferences) {

    operator fun get(setting: GlassSetting): Float =
        preferences.getFloat(setting.name, setting.default)

    operator fun set(setting: GlassSetting, value: Float) =
        preferences.edit().putFloat(setting.name, value).apply()

    fun reset() = preferences.edit().clear().apply()
}
