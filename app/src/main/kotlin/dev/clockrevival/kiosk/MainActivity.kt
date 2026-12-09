package dev.clockrevival.kiosk

import android.app.Activity
import android.graphics.Bitmap
import android.hardware.SensorManager
import android.os.Bundle
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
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
    private lateinit var background: GlassBackground
    private lateinit var glassPanel: GlassPanel
    private lateinit var slimClockView: View
    private lateinit var noPhotosView: View
    private lateinit var slideshow: Slideshow
    private lateinit var brightness: Brightness
    private lateinit var gifPlayer: GifPlayer
    private lateinit var photoSync: PhotoSync
    private lateinit var sounds: ButtonSounds
    private val gestures = ButtonGestures()

    /** Macht das Blättern rückgängig, falls sich der Tastendruck als Teil von etwas anderem herausstellt. */
    private var undoPress: (() -> Unit)? = null
    private var isNight = false
    private val handler = Handler(Looper.getMainLooper())
    private val middlePressedOnce = Runnable { toggleBrightness() }
    private val wakeSyncthing = Runnable { photoSync.wakeSyncthing() }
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
        background = findViewById(R.id.background)
        slimClockView = findViewById(R.id.slim_clock)
        noPhotosView = findViewById(R.id.no_photos)

        val pictures = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES)
        val folder = File(pictures, "Uhr")
        val photos = PhotoFolder(folder)
        slideshow = Slideshow(photos, ::showPhoto)
        slideshow.setShuffled(getPreferences(MODE_PRIVATE).getBoolean(SHUFFLED, false))
        photoSync = PhotoSync(this, photos, ::onSynced)
        sounds = ButtonSounds()
        gifPlayer = GifPlayer(findViewById(R.id.gif), folder)
        glassPanel = findViewById(R.id.glass_panel)
        glassPanel.setUp(background.style) {
            background.onStyleChanged()
            brightness.keepAwake()
        }
        updateClock()
        brightness = Brightness(getSystemService(SensorManager::class.java), ::applyBrightness)
    }

    override fun onStart() {
        super.onStart()
        slideshow.next()
        brightness.start()
        handler.postDelayed(wakeSyncthing, 30_000)
    }

    override fun onStop() {
        handler.removeCallbacks(middlePressedOnce)
        handler.removeCallbacks(wakeSyncthing)
        gifPlayer.stop()
        brightness.stop()
        slideshow.pause()
        super.onStop()
    }

    override fun onDestroy() {
        slideshow.close()
        sounds.release()
        super.onDestroy()
    }

    /**
     * Der Touchscreen ist defekt und meldet Berührungen, die es nicht gibt. Deshalb zählt er nicht.
     * Die Maus im scrcpy-Fenster kommt nicht von ihm und funktioniert weiter.
     */
    override fun dispatchTouchEvent(event: MotionEvent): Boolean {
        val device = event.device
        val fromTouchscreen = device != null && !device.isVirtual &&
            device.supportsSource(InputDevice.SOURCE_TOUCHSCREEN)
        return fromTouchscreen || super.dispatchTouchEvent(event)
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
    override fun onKeyUp(keyCode: Int, event: KeyEvent): Boolean {
        val button = ClockButton.fromKeyCode(keyCode) ?: return super.onKeyUp(keyCode, event)
        gestures.onUp(button)
        return true
    }

    // Ein Rechtsklick im scrcpy-Fenster kommt als "Zurück" an und öffnet die Regler für die Glas-Uhr.
    @Suppress("OVERRIDE_DEPRECATION")
    override fun onBackPressed() {
        if (glassPanel.visibility == View.VISIBLE) {
            glassPanel.visibility = View.GONE
        } else if (isNight) {
            brightness.keepAwake()
        } else {
            if (!background.showGlass) toggleGlass()
            glassPanel.visibility = View.VISIBLE
        }
    }

    private fun onButton(button: ClockButton, time: Long) {
        // Nachts weckt der erste Druck nur die Uhr, verstellt wird noch nichts.
        val wasNight = isNight
        brightness.keepAwake()
        if (wasNight) {
            sounds.play(button, Press.SINGLE)
            return
        }
        val press = gestures.onDown(button, time)
        sounds.play(button, press)
        when {
            press == Press.BOTH_OUTER -> syncPhotos()
            button == ClockButton.MIDDLE -> onMiddleButton(press)
            else -> onOuterButton(button, press)
        }
    }

    /** Einmal drücken: sofort blättern. Schnell zweimal: zurück zum alten Bild und GIF oder Reihenfolge ändern. */
    private fun onOuterButton(button: ClockButton, press: Press) {
        val next = button == ClockButton.NEXT
        if (press == Press.DOUBLE) {
            // Hat der erste Klick ein GIF beendet, ist der zweite ohne Wirkung.
            val undo = takeUndo() ?: return
            undo()
            if (next) gifPlayer.play(onFailed = { showMessage(getString(R.string.no_gif)) }) else toggleShuffled()
        } else if (gifPlayer.isPlaying) {
            gifPlayer.stop()
            undoPress = null
        } else if (next) {
            slideshow.next()
            undoPress = slideshow::previous
        } else {
            slideshow.previous()
            undoPress = slideshow::next
        }
    }

    /** Einmal drücken: Helligkeit. Schnell zweimal: Ansicht wechseln. */
    private fun onMiddleButton(press: Press) {
        handler.removeCallbacks(middlePressedOnce)
        if (press == Press.DOUBLE) {
            toggleGlass()
        } else {
            handler.postDelayed(middlePressedOnce, ButtonGestures.doublePressTime(ClockButton.MIDDLE))
        }
    }

    private fun takeUndo() = undoPress.also { undoPress = null }

    private fun toggleShuffled() {
        val settings = getPreferences(MODE_PRIVATE)
        val shuffled = !settings.getBoolean(SHUFFLED, false)
        settings.edit().putBoolean(SHUFFLED, shuffled).apply()
        slideshow.setShuffled(shuffled)
        showMessage(getString(if (shuffled) R.string.order_shuffled else R.string.order_by_name))
    }

    private fun syncPhotos() {
        takeUndo()?.invoke()
        showMessage(getString(R.string.sync_running))
        photoSync.start()
    }

    private fun onSynced(newPhotos: List<File>) {
        // Inzwischen dunkel oder nicht mehr im Vordergrund?
        if (isNight || !hasWindowFocus()) return
        if (newPhotos.isEmpty()) {
            showMessage(getString(R.string.sync_nothing_new))
            return
        }
        val count = newPhotos.size
        showMessage(resources.getQuantityString(R.plurals.sync_new_photos, count, count))
        gifPlayer.stop()
        slideshow.show(newPhotos.first())
    }

    private fun toggleBrightness() {
        brightness.toggleAlwaysFull()
        showMessage(getString(if (brightness.alwaysFull) R.string.brightness_full else R.string.brightness_auto))
    }

    private fun toggleGlass() {
        val settings = getPreferences(MODE_PRIVATE)
        settings.edit().putBoolean(GLASS, !settings.getBoolean(GLASS, false)).apply()
        updateClock()
    }

    private fun updateClock() {
        val glass = getPreferences(MODE_PRIVATE).getBoolean(GLASS, false)
        background.showGlass = glass
        slimClockView.visibility = if (glass) View.GONE else View.VISIBLE
    }

    private fun applyBrightness(level: Float, night: Boolean) {
        window.attributes = window.attributes.apply { screenBrightness = level }
        if (night == isNight) return
        isNight = night
        dayView.visibility = if (night) View.GONE else View.VISIBLE
        nightView.visibility = if (night) View.VISIBLE else View.GONE
        if (night) {
            gifPlayer.stop()
            handler.removeCallbacks(middlePressedOnce)
            messageView.visibility = View.GONE
            glassPanel.visibility = View.GONE
        }
        if (night) slideshow.pause() else slideshow.resume()
    }

    private fun showMessage(text: String) {
        messageView.text = text
        messageView.visibility = View.VISIBLE
        messageView.removeCallbacks(hideMessage)
        messageView.postDelayed(hideMessage, 2_500)
    }

    private fun showPhoto(photo: Bitmap?) {
        noPhotosView.visibility = if (photo == null) View.VISIBLE else View.GONE
        photoView.setImageBitmap(photo)
    }

    private fun hideSystemBars() {
        window.insetsController?.apply {
            systemBarsBehavior = WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsets.Type.systemBars())
        }
    }

    private companion object {
        const val GLASS = "glass"
        const val SHUFFLED = "shuffled"
    }
}
