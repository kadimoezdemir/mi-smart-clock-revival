package dev.clockrevival.kiosk

import android.app.Activity
import android.graphics.Bitmap
import android.hardware.SensorManager
import android.os.Bundle
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.view.KeyEvent
import android.view.View
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.view.WindowManager
import android.widget.ImageView
import android.widget.TextView
import java.io.File

class MainActivity : Activity() {

    private lateinit var dayView: View
    private lateinit var nightView: View
    private lateinit var messageView: TextView
    private lateinit var photoView: ImageView
    private lateinit var glassClockView: GlassClockView
    private lateinit var slimClockView: View
    private lateinit var noPhotosView: View
    private lateinit var slideshow: Slideshow
    private lateinit var brightness: Brightness
    private lateinit var gifPlayer: GifPlayer
    private var lastNextPress = 0L
    private var isNight = false
    private val handler = Handler(Looper.getMainLooper())
    private val middlePressedOnce = Runnable { toggleBrightness() }
    private val hideMessage = Runnable { messageView.visibility = View.GONE }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        @Suppress("DEPRECATION") // erst ab API 35 ersetzt, die Uhr hat 33
        window.setDecorFitsSystemWindows(false)
        setContentView(R.layout.activity_main)

        dayView = findViewById(R.id.day)
        nightView = findViewById(R.id.night)
        messageView = findViewById(R.id.message)
        photoView = findViewById(R.id.photo)
        glassClockView = findViewById(R.id.glass_clock)
        slimClockView = findViewById(R.id.slim_clock)
        noPhotosView = findViewById(R.id.no_photos)

        val pictures = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES)
        val folder = File(pictures, "Uhr")
        slideshow = Slideshow(PhotoFolder(folder), ::showPhoto)
        gifPlayer = GifPlayer(findViewById(R.id.gif), folder)
        brightness = Brightness(getSystemService(SensorManager::class.java), ::applyBrightness)
    }

    override fun onStart() {
        super.onStart()
        slideshow.next()
        brightness.start()
    }

    override fun onStop() {
        handler.removeCallbacks(middlePressedOnce)
        gifPlayer.stop()
        brightness.stop()
        slideshow.pause()
        super.onStop()
    }

    override fun onDestroy() {
        slideshow.close()
        super.onDestroy()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideSystemBars()
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        val button = ClockButton.fromKeyCode(keyCode) ?: return super.onKeyDown(keyCode, event)
        if (event.repeatCount == 0) onButton(button, event.eventTime)
        return true
    }

    // Auch das Loslassen abfangen, sonst reagiert die Lautstärkeregelung von Android darauf.
    override fun onKeyUp(keyCode: Int, event: KeyEvent): Boolean =
        ClockButton.fromKeyCode(keyCode) != null || super.onKeyUp(keyCode, event)

    // Die App ist der Startbildschirm, "Zurück" soll sie nicht verlassen.
    @Suppress("OVERRIDE_DEPRECATION")
    override fun onBackPressed() = Unit

    private fun onButton(button: ClockButton, time: Long) {
        if (gifPlayer.isPlaying) {
            gifPlayer.stop()
            return
        }
        when (button) {
            // Nachts ist kein Bild zu sehen, also auch nicht heimlich weiterblättern.
            ClockButton.PREVIOUS -> if (!isNight) slideshow.previous()
            ClockButton.NEXT -> if (!isNight) onNextButton(time)
            ClockButton.MIDDLE -> onMiddleButton()
        }
    }

    /** Einmal drücken: nächstes Bild, ohne Wartezeit. Schnell zweimal: zurück zum alten Bild und GIF. */
    private fun onNextButton(time: Long) {
        if (time - lastNextPress < DOUBLE_PRESS_NEXT_MS) {
            lastNextPress = 0
            slideshow.previous()
            gifPlayer.play(onFailed = { showMessage(R.string.no_gif) })
        } else {
            lastNextPress = time
            slideshow.next()
        }
    }

    /** Einmal drücken: Helligkeit. Schnell zweimal: Ansicht wechseln. */
    private fun onMiddleButton() {
        if (handler.hasCallbacks(middlePressedOnce)) {
            handler.removeCallbacks(middlePressedOnce)
            if (!isNight) toggleGlass()
        } else {
            handler.postDelayed(middlePressedOnce, DOUBLE_PRESS_MS)
        }
    }

    private fun toggleBrightness() {
        brightness.toggleAlwaysFull()
        showMessage(if (brightness.alwaysFull) R.string.brightness_full else R.string.brightness_auto)
    }

    private fun toggleGlass() {
        val settings = getPreferences(MODE_PRIVATE)
        settings.edit().putBoolean(GLASS, !settings.getBoolean(GLASS, false)).apply()
        updateClock()
    }

    /** Glas braucht ein Bild zum Durchschauen, ohne Bild bleibt es bei der schlanken Uhr. */
    private fun updateClock() {
        val glass = getPreferences(MODE_PRIVATE).getBoolean(GLASS, false) && glassClockView.photo != null
        glassClockView.visibility = if (glass) View.VISIBLE else View.GONE
        slimClockView.visibility = if (glass) View.GONE else View.VISIBLE
    }

    private fun applyBrightness(level: Float, night: Boolean) {
        window.attributes = window.attributes.apply { screenBrightness = level }
        if (night == isNight) return
        isNight = night
        dayView.visibility = if (night) View.GONE else View.VISIBLE
        nightView.visibility = if (night) View.VISIBLE else View.GONE
        if (night) gifPlayer.stop()
        if (night) slideshow.pause() else slideshow.resume()
    }

    private fun showMessage(text: Int) {
        messageView.setText(text)
        messageView.visibility = View.VISIBLE
        messageView.removeCallbacks(hideMessage)
        messageView.postDelayed(hideMessage, 2_000)
    }

    private fun showPhoto(photo: Bitmap?) {
        noPhotosView.visibility = if (photo == null) View.VISIBLE else View.GONE
        photoView.setImageBitmap(photo)
        glassClockView.photo = photo
        updateClock()
    }

    private fun hideSystemBars() {
        window.insetsController?.apply {
            systemBarsBehavior = WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsets.Type.systemBars())
        }
    }

    private companion object {
        const val DOUBLE_PRESS_MS = 500L

        /** Knapper, damit zügiges Blättern kein GIF startet. */
        const val DOUBLE_PRESS_NEXT_MS = 400L
        const val GLASS = "glass"
    }
}
