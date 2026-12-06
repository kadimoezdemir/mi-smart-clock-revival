package dev.clockrevival.kiosk

enum class Press { SINGLE, DOUBLE, BOTH_OUTER }

/** Erkennt Doppelklicks und wenn Leiser und Lauter zusammen gedrückt werden. Zeiten in Millisekunden. */
class ButtonGestures {

    private var lastButton: ClockButton? = null
    private var lastTime = 0L
    private val held = mutableSetOf<ClockButton>()

    /** Der erste Druck gilt immer sofort als [Press.SINGLE], erst der zweite kann mehr daraus machen. */
    fun onDown(button: ClockButton, time: Long): Press {
        val previous = lastButton
        val pause = time - lastTime
        val press = when {
            previous == null -> Press.SINGLE
            previous == button ->
                if (pause < doublePressTime(button)) Press.DOUBLE else Press.SINGLE
            previous == ClockButton.MIDDLE || button == ClockButton.MIDDLE -> Press.SINGLE
            else -> {
                val limit = if (previous in held) BOTH_HELD_MS else BOTH_MS
                if (pause < limit) Press.BOTH_OUTER else Press.SINGLE
            }
        }
        held += button
        lastButton = button.takeIf { press == Press.SINGLE }
        lastTime = time
        return press
    }

    fun onUp(button: ClockButton) {
        held -= button
    }

    companion object {
        fun doublePressTime(button: ClockButton) = if (button == ClockButton.MIDDLE) 500L else 400L

        /** So schnell nacheinander trifft man zwei verschiedene Tasten nur mit Absicht. */
        private const val BOTH_MS = 150L
        private const val BOTH_HELD_MS = 600L
    }
}
