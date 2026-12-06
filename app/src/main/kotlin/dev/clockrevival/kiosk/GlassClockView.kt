package dev.clockrevival.kiosk

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.graphics.Typeface
import android.text.format.DateFormat
import android.util.AttributeSet
import android.view.View
import java.util.Date

/**
 * Große Uhrzeit aus Glas, nach dem Vorbild von Apples "Liquid Glass": innen ruhig und
 * leicht milchig, nur am runden Rand bricht sich das Bild.
 * Zeichnet das Bild gleich mit und liegt deshalb deckend über der normalen Ansicht.
 */
class GlassClockView(context: Context, attrs: AttributeSet) : View(context, attrs) {

    var photo: Bitmap? = null
        set(value) {
            field = value
            if (value != null) {
                shader.setInputShader("photo", value.asShader())
                // Verkleinert ist das Bild schon halb weichgezeichnet, den Rest macht der Shader.
                val half = Bitmap.createScaledBitmap(value, value.width / 2, value.height / 2, true)
                val small = Bitmap.createScaledBitmap(half, value.width / 4, value.height / 4, true)
                shader.setInputShader("frost", small.asShader(scale = 4f))
            }
            invalidate()
        }

    private val shader = RuntimeShader(GLASS_SHADER)
    private val glassPaint = Paint().apply { shader = this@GlassClockView.shader }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.SANS_SERIF
        textSize = EM
        letterSpacing = -0.03f
    }

    /** Der runde Strich um die Buchstaben macht ihre Ecken weich. */
    private val shapePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        style = Paint.Style.FILL_AND_STROKE
        strokeJoin = Paint.Join.ROUND
    }

    private var isListening = false
    private val timeListener = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) = updateShape()
    }

    override fun onVisibilityAggregated(isVisible: Boolean) {
        super.onVisibilityAggregated(isVisible)
        if (isVisible == isListening) return
        isListening = isVisible
        if (isVisible) {
            val filter = IntentFilter(Intent.ACTION_TIME_TICK).apply {
                addAction(Intent.ACTION_TIME_CHANGED)
                addAction(Intent.ACTION_TIMEZONE_CHANGED)
            }
            context.registerReceiver(timeListener, filter)
            updateShape()
        } else {
            context.unregisterReceiver(timeListener)
        }
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) = updateShape()

    override fun onDraw(canvas: Canvas) {
        if (photo != null) canvas.drawPaint(glassPaint)
    }

    private fun updateShape() {
        if (width == 0 || height == 0) return
        val now = Date()
        val time = timePath(
            DateFormat.format("HH", now).toString(),
            DateFormat.format("mm", now).toString(),
        )
        val box = time.bounds()
        val scale = TIME_HEIGHT * height / box.height()
        time.transform(Matrix().apply {
            setTranslate(-box.centerX(), -box.centerY())
            postScale(scale * TIME_NARROW, scale)
            postTranslate(width / 2f, height / 2f)
        })

        val bevel = scale * EM * 0.055f
        shapePaint.strokeWidth = scale * EM * 0.035f
        shader.setFloatUniform("bevel", bevel)
        shader.setInputBuffer("shape", shapeBitmap(time, bevel).asShader())
        invalidate()
    }

    /** Rot: die Form. Grün: Höhe des Glases, am Rand 0. Blau: weicher Schatten. */
    private fun shapeBitmap(path: Path, bevel: Float): Bitmap {
        val mask = drawMask(path, blur = null)
        val shadow = drawMask(path, blur = BlurMaskFilter(SHADOW_BLUR, BlurMaskFilter.Blur.NORMAL))
        val inside = BooleanArray(mask.size) { mask[it] > 127 }
        val depth = smooth(smooth(distanceInside(inside, width, height)))
        val pixels = IntArray(mask.size) { i ->
            val glassHeight = (depth[i] / bevel).coerceAtMost(1f)
            Color.rgb(mask[i], (glassHeight * 255).toInt(), shadow[i])
        }
        return Bitmap.createBitmap(pixels, width, height, Bitmap.Config.ARGB_8888)
    }

    private fun drawMask(path: Path, blur: BlurMaskFilter?): IntArray {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        shapePaint.maskFilter = blur
        Canvas(bitmap).drawPath(path, shapePaint)
        val pixels = IntArray(width * height)
        bitmap.getPixels(pixels, 0, width, 0, 0, width, height)
        bitmap.recycle()
        for (i in pixels.indices) pixels[i] = Color.alpha(pixels[i])
        return pixels
    }

    /** Mittelt über 3x3 Pixel, sonst wirft die Glaskante Treppenstufen. */
    private fun smooth(values: FloatArray): FloatArray {
        val result = FloatArray(values.size)
        for (y in 1 until height - 1) for (x in 1 until width - 1) {
            val i = y * width + x
            if (values[i] == 0f && values[i - 1] == 0f && values[i + 1] == 0f) continue
            result[i] = (values[i - width - 1] + values[i - width] + values[i - width + 1] +
                values[i - 1] + values[i] + values[i + 1] +
                values[i + width - 1] + values[i + width] + values[i + width + 1]) / 9f
        }
        return result
    }

    /** Die Punkte sind selbst gezeichnet, in Roboto sind sie eckig. */
    private fun timePath(hours: String, minutes: String): Path {
        val path = textPath(hours)
        val digits = path.bounds()
        val dot = EM * 0.058f
        val dotX = digits.right + EM * 0.08f + dot
        path.addCircle(dotX, digits.top + digits.height() * 0.3f, dot, Path.Direction.CW)
        path.addCircle(dotX, digits.top + digits.height() * 0.74f, dot, Path.Direction.CW)
        val right = textPath(minutes)
        path.addPath(right, dotX + dot + EM * 0.08f - right.bounds().left, 0f)
        return path
    }

    private fun textPath(text: String) =
        Path().also { textPaint.getTextPath(text, 0, text.length, 0f, 0f, it) }

    private fun Path.bounds() = RectF().also { computeBounds(it, true) }

    private fun Bitmap.asShader(scale: Float = 1f) =
        BitmapShader(this, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply {
            filterMode = BitmapShader.FILTER_MODE_LINEAR
            if (scale != 1f) setLocalMatrix(Matrix().apply { setScale(scale, scale) })
        }

    private companion object {
        const val EM = 100f

        /** Höhe der Ziffern im Verhältnis zum Display. */
        const val TIME_HEIGHT = 0.37f

        /** Etwas schmaler als normal, damit die Ziffern hoch und eng stehen. */
        const val TIME_NARROW = 0.92f

        const val SHADOW_BLUR = 14f

        const val GLASS_SHADER = """
            uniform shader photo;
            uniform shader frost;
            uniform shader shape;
            uniform float bevel;

            float glassHeight(float2 p) { return shape.eval(p).g; }

            half4 main(float2 p) {
                float inside = shape.eval(p).r;

                // Weicher Schatten, der die Schrift vom Bild abhebt.
                float3 color = float3(photo.eval(p).rgb) * (1.0 - 0.42 * shape.eval(p - float2(0.0, 5.0)).b);
                if (inside <= 0.0) return half4(half3(color), 1.0);

                float h = glassHeight(p);
                float2 slope = float2(
                    glassHeight(p + float2(1.5, 0.0)) - glassHeight(p - float2(1.5, 0.0)),
                    glassHeight(p + float2(0.0, 1.5)) - glassHeight(p - float2(0.0, 1.5)));
                float2 inward = slope / max(length(slope), 0.02);

                // Runder Rand wie ein Viertelkreis: innen flach, außen immer steiler.
                float edge = 1.0 - h;
                float curve = 1.0 - sqrt(max(0.0, 1.0 - edge * edge));
                float2 q = p + inward * curve * bevel * 3.2;

                // Milchglas: das Bild dahinter weichgezeichnet, kräftiger in der Farbe, heller.
                float3 glass = float3(0.0);
                for (int i = 0; i < 16; i++) {
                    float a = float(i) * 2.39996;
                    float r = 4.5 * sqrt((float(i) + 0.5) / 16.0);
                    glass += float3(frost.eval(q + float2(cos(a), sin(a)) * r).rgb) / 16.0;
                }
                float grey = dot(glass, float3(0.299, 0.587, 0.114));
                glass = clamp(mix(float3(grey), glass, 1.35), 0.0, 1.0);
                glass = mix(glass, float3(1.0), 0.18);

                // Auf fast weißen Bildern wird das Glas dunkler statt heller.
                glass *= 1.0 - 0.14 * smoothstep(0.65, 1.0, grey);

                // Schimmer vom Rand nach innen und feine Lichtkante links oben und rechts unten.
                float facing = dot(inward, float2(0.5, 0.866));
                float light = facing > 0.0 ? facing : -0.6 * facing;
                glass += 0.2 * edge * edge;
                float rim = 1.0 - smoothstep(0.6, 2.4, h * bevel);
                glass += rim * (0.10 + 0.75 * light * light);

                return half4(half3(clamp(mix(color, glass, inside), 0.0, 1.0)), 1.0);
            }
        """
    }
}
