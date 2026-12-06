package dev.clockrevival.kiosk

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.BlendMode
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.graphics.Typeface
import android.text.format.DateFormat
import android.util.AttributeSet
import android.view.View
import java.io.File
import java.util.Date

/**
 * Uhrzeit und Datum wie aus Glas: Die Ziffern brechen das Bild dahinter wie eine Linse.
 * Zeichnet das Bild gleich mit und liegt deshalb deckend über der normalen Ansicht.
 */
class GlassClockView(context: Context, attrs: AttributeSet) : View(context, attrs) {

    var photo: Bitmap? = null
        set(value) {
            field = value
            if (value != null) shader.setInputShader("photo", value.asShader())
            invalidate()
        }

    private val shader = RuntimeShader(GLASS_SHADER)
    private val glassPaint = Paint().apply { shader = this@GlassClockView.shader }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = roundTypeface()
        textAlign = Paint.Align.CENTER
        textScaleX = TEXT_SCALE_X
        blendMode = BlendMode.PLUS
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

    /** Malt die Schrift für den Shader: rot die Form, grün weichgezeichnet für die Wölbung, blau das Datum. */
    private fun updateShape() {
        if (width == 0 || height == 0) return
        val now = Date()
        val time = DateFormat.format("HH:mm", now).toString()
        val date = DateFormat.format(context.getString(R.string.date_format), now).toString()

        val shape = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(shape)
        canvas.drawColor(Color.BLACK)

        val timeSize = 100f * TIME_WIDTH * width / textPaint.run { textSize = 100f; measureText("00:00") }
        val dateSize = timeSize * 0.23f
        val timeHeight = digitHeight(timeSize)
        val dateHeight = digitHeight(dateSize)
        val gap = timeHeight * 0.22f
        val timeBaseline = (height - timeHeight - gap - dateHeight) / 2 + timeHeight

        drawText(canvas, time, timeSize, timeBaseline, Color.RED, bulge = timeSize * 0.04f)
        drawText(canvas, date, dateSize, timeBaseline + gap + dateHeight, Color.MAGENTA, bulge = dateSize * 0.06f)

        shader.setInputBuffer("shape", shape.asShader())
        invalidate()
    }

    private fun drawText(canvas: Canvas, text: String, size: Float, baseline: Float, color: Int, bulge: Float) {
        textPaint.textSize = size
        textPaint.color = color
        textPaint.maskFilter = null
        canvas.drawText(text, width / 2f, baseline, textPaint)
        textPaint.color = Color.GREEN
        textPaint.maskFilter = BlurMaskFilter(bulge, BlurMaskFilter.Blur.NORMAL)
        canvas.drawText(text, width / 2f, baseline, textPaint)
        textPaint.maskFilter = null
    }

    private fun digitHeight(size: Float): Float {
        textPaint.textSize = size
        return Rect().also { textPaint.getTextBounds("0", 0, 1, it) }.height().toFloat()
    }

    private fun Bitmap.asShader() =
        BitmapShader(this, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply {
            filterMode = BitmapShader.FILTER_MODE_LINEAR
        }

    private companion object {
        /** Breite der Uhrzeit im Verhältnis zum Display. */
        const val TIME_WIDTH = 0.96f

        /** Etwas schmaler als normal, dadurch werden die Ziffern bei gleicher Breite höher. */
        const val TEXT_SCALE_X = 0.86f

        /** Rubik liegt LineageOS bei. Für Glas müssen die Ziffern kräftig und rund sein. */
        fun roundTypeface(): Typeface {
            val rubik = File("/product/fonts/Rubik-Medium.ttf")
            return if (rubik.exists()) Typeface.createFromFile(rubik) else Typeface.DEFAULT_BOLD
        }

        const val GLASS_SHADER = """
            uniform shader photo;
            uniform shader shape;

            float bulge(float2 p) { return shape.eval(p).g; }

            half4 main(float2 p) {
                float inside = shape.eval(p).r;

                // Weicher Schatten, der die Schrift vom Bild abhebt.
                float3 color = float3(photo.eval(p).rgb) * (1.0 - 0.6 * bulge(p - float2(0.0, 6.0)));
                if (inside <= 0.0) return half4(half3(color), 1.0);

                // Neigung der Glasoberfläche: flach in der Mitte, steil am Rand.
                float2 slope = float2(
                    bulge(p + float2(2.0, 0.0)) - bulge(p - float2(2.0, 0.0)),
                    bulge(p + float2(0.0, 2.0)) - bulge(p - float2(0.0, 2.0)));

                // Lichtbrechung, je Farbe etwas anders wie bei echtem Glas.
                // Leicht unscharf, damit sich die Ziffern auch von unruhigen Bildern abheben.
                float2 bend = slope * -110.0;
                float3 glass = float3(0.0);
                for (int i = 0; i < 8; i++) {
                    float a = float(i) * 0.7854;
                    float2 q = p + float2(cos(a), sin(a)) * (mod(float(i), 2.0) < 0.5 ? 2.0 : 4.5);
                    glass += float3(
                        photo.eval(q + bend * 0.9).r,
                        photo.eval(q + bend).g,
                        photo.eval(q + bend * 1.1).b) / 8.0;
                }
                // Das Datum ist kleiner und braucht deshalb mehr Weiß und eine dünnere Kante.
                float small = shape.eval(p).b;
                glass = mix(glass, float3(1.0), mix(0.16, 0.55, small));

                // Glaskante: Licht von links oben, schwächer gespiegelt rechts unten.
                float core = 1.0;
                for (int i = 0; i < 8; i++) {
                    float a = float(i) * 0.7854;
                    core = min(core, float(shape.eval(p + float2(cos(a), sin(a)) * mix(2.0, 1.0, small)).r));
                }
                float2 inward = slope / max(length(slope), 0.001);
                float light = dot(inward, float2(0.5, 0.866));
                float shine = light > 0.0 ? 0.25 + 0.75 * light : 0.25 + 0.35 * -light;
                glass += (1.0 - core) * shine;

                return half4(half3(clamp(mix(color, glass, inside), 0.0, 1.0)), 1.0);
            }
        """
    }
}
