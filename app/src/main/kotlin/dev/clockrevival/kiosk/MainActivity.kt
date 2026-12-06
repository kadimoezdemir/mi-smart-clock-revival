package dev.clockrevival.kiosk

import android.app.Activity
import android.graphics.RenderEffect
import android.graphics.Shader
import android.hardware.SensorManager
import android.os.Bundle
import android.os.Environment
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
    private lateinit var backdropView: ImageView
    private lateinit var photoView: ImageView
    private lateinit var noPhotosView: View
    private lateinit var slideshow: Slideshow
    private lateinit var brightness: Brightness
    private var isNight = false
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
        backdropView = findViewById(R.id.backdrop)
        backdropView.setRenderEffect(RenderEffect.createBlurEffect(40f, 40f, Shader.TileMode.CLAMP))
        photoView = findViewById(R.id.photo)
        noPhotosView = findViewById(R.id.no_photos)

        val pictures = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES)
        slideshow = Slideshow(PhotoFolder(File(pictures, "Uhr")), ::showPhoto)
        brightness = Brightness(getSystemService(SensorManager::class.java), ::applyBrightness)
    }

    override fun onStart() {
        super.onStart()
        slideshow.next()
        brightness.start()
    }

    override fun onStop() {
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
        if (event.repeatCount == 0) onButton(button)
        return true
    }

    // Auch das Loslassen abfangen, sonst reagiert die Lautstärkeregelung von Android darauf.
    override fun onKeyUp(keyCode: Int, event: KeyEvent): Boolean =
        ClockButton.fromKeyCode(keyCode) != null || super.onKeyUp(keyCode, event)

    // Die App ist der Startbildschirm, "Zurück" soll sie nicht verlassen.
    @Suppress("OVERRIDE_DEPRECATION")
    override fun onBackPressed() = Unit

    private fun onButton(button: ClockButton) {
        when (button) {
            // Nachts ist kein Bild zu sehen, also auch nicht heimlich weiterblättern.
            ClockButton.PREVIOUS -> if (!isNight) slideshow.previous()
            ClockButton.NEXT -> if (!isNight) slideshow.next()
            ClockButton.BRIGHTNESS -> {
                brightness.toggleAlwaysFull()
                showMessage(if (brightness.alwaysFull) R.string.brightness_full else R.string.brightness_auto)
            }
        }
    }

    private fun applyBrightness(level: Float, night: Boolean) {
        window.attributes = window.attributes.apply { screenBrightness = level }
        if (night == isNight) return
        isNight = night
        dayView.visibility = if (night) View.GONE else View.VISIBLE
        nightView.visibility = if (night) View.VISIBLE else View.GONE
        if (night) slideshow.pause() else slideshow.resume()
    }

    private fun showMessage(text: Int) {
        messageView.setText(text)
        messageView.visibility = View.VISIBLE
        messageView.removeCallbacks(hideMessage)
        messageView.postDelayed(hideMessage, 2_000)
    }

    private fun showPhoto(photo: Photo?) {
        noPhotosView.visibility = if (photo == null) View.VISIBLE else View.GONE
        photoView.setImageBitmap(photo?.bitmap)
        photoView.scaleType =
            if (photo?.fillsScreen == true) ImageView.ScaleType.CENTER_CROP else ImageView.ScaleType.FIT_END
        // Hinter einem Bild, das alles ausfüllt, braucht es keinen Hintergrund.
        backdropView.setImageBitmap(photo?.takeUnless { it.fillsScreen }?.bitmap)
    }

    private fun hideSystemBars() {
        window.insetsController?.apply {
            systemBarsBehavior = WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsets.Type.systemBars())
        }
    }
}
