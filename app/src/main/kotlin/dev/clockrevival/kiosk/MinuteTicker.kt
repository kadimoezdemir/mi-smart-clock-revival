package dev.clockrevival.kiosk

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter

/** Meldet sich zu jeder vollen Minute, solange [isRunning] wahr ist. */
class MinuteTicker(private val context: Context, private val onTick: () -> Unit) {

    var isRunning = false
        set(value) {
            if (field == value) return
            field = value
            if (value) {
                val filter = IntentFilter(Intent.ACTION_TIME_TICK).apply {
                    addAction(Intent.ACTION_TIME_CHANGED)
                    addAction(Intent.ACTION_TIMEZONE_CHANGED)
                }
                context.registerReceiver(receiver, filter)
            } else {
                context.unregisterReceiver(receiver)
            }
        }

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) = onTick()
    }
}
