package dev.clockrevival.kiosk

import android.app.Activity
import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Bundle
import android.os.Environment
import android.util.Log
import android.view.KeyEvent
import android.view.View
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.view.WindowManager
import android.widget.ImageView
import java.io.File

class MainActivity : Activity() {

    private lateinit var backdropView: ImageView
    private lateinit var photoView: ImageView
    private lateinit var noPhotosView: View
    private lateinit var slideshow: Slideshow

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        @Suppress("DEPRECATION") // erst ab API 35 ersetzt, die Uhr hat 33
        window.setDecorFitsSystemWindows(false)
        setContentView(R.layout.activity_main)

        backdropView = findViewById(R.id.backdrop)
        backdropView.setRenderEffect(RenderEffect.createBlurEffect(40f, 40f, Shader.TileMode.CLAMP))
        photoView = findViewById(R.id.photo)
        noPhotosView = findViewById(R.id.no_photos)

        val pictures = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES)
        slideshow = Slideshow(PhotoFolder(File(pictures, "Uhr")), ::showPhoto)
    }

    override fun onStart() {
        super.onStart()
        slideshow.next()
    }

    override fun onStop() {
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

    private fun onButton(button: ClockButton) {
        when (button) {
            ClockButton.PREVIOUS -> slideshow.previous()
            ClockButton.NEXT -> slideshow.next()
            // TODO: Helligkeit anschließen. Bis dahin: adb logcat -s Kiosk
            ClockButton.BRIGHTNESS -> Log.i(TAG, "Taste: $button")
        }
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

    private companion object {
        const val TAG = "Kiosk"
    }
}
