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
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.text.format.DateFormat
import android.util.AttributeSet
import android.widget.FrameLayout
import java.util.Date

/**
 * Enthält das Bild oder GIF und legt auf Wunsch die Uhrzeit aus Glas darüber, nach dem Vorbild von
 * Apples "Liquid Glass": innen fast klar, nur am Rand bricht sich der Hintergrund.
 */
class GlassBackground(context: Context, attrs: AttributeSet) : FrameLayout(context, attrs) {

    var showGlass = false
        set(value) {
            if (field == value) return
            field = value
            updateGlass()
        }

    private val shader = RuntimeShader(GLASS_SHADER)
    private val shapePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        style = Paint.Style.FILL_AND_STROKE
        strokeJoin = Paint.Join.ROUND
    }

    private var isOnScreen = false
    private val timeListener = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) = updateGlass()
    }

    override fun onVisibilityAggregated(isVisible: Boolean) {
        super.onVisibilityAggregated(isVisible)
        if (isVisible == isOnScreen) return
        isOnScreen = isVisible
        if (isVisible) {
            val filter = IntentFilter(Intent.ACTION_TIME_TICK).apply {
                addAction(Intent.ACTION_TIME_CHANGED)
                addAction(Intent.ACTION_TIMEZONE_CHANGED)
            }
            context.registerReceiver(timeListener, filter)
            updateGlass()
        } else {
            context.unregisterReceiver(timeListener)
        }
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        updateGlass()
    }

    private fun updateGlass() {
        if (!showGlass) {
            setRenderEffect(null)
            return
        }
        if (!isOnScreen || width == 0 || height == 0) return
        val digits = TallDigits(TIME_HEIGHT * height)
        val outlines = digits.outlines(DateFormat.format("HH:mm", Date()).toString())
        outlines.forEach { it.offset(width / 2f, height / 2f) }
        shapePaint.strokeWidth = 2 * digits.rounding

        val bevel = digits.stroke * 0.36f
        shader.setFloatUniform("bevel", bevel)
        val shape = BitmapShader(shapeBitmap(outlines, bevel), Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
        shape.filterMode = BitmapShader.FILTER_MODE_LINEAR
        shader.setInputBuffer("shape", shape)
        setRenderEffect(RenderEffect.createRuntimeShaderEffect(shader, "background"))
    }

    /** Rot: die Form. Grün: Höhe des Glases, am Rand 0. Blau: weicher Schatten. */
    private fun shapeBitmap(outlines: List<Path>, bevel: Float): Bitmap {
        val drawing = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(drawing)
        for (outline in outlines) canvas.drawPath(outline, shapePaint)
        val mask = alphaOf(drawing)

        val blurred = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val offset = IntArray(2)
        val blur = Paint().apply { maskFilter = BlurMaskFilter(SHADOW_BLUR, BlurMaskFilter.Blur.NORMAL) }
        val blurredAlpha = drawing.extractAlpha(blur, offset)
        Canvas(blurred).drawBitmap(blurredAlpha, offset[0].toFloat(), offset[1].toFloat(), Paint())
        val shadow = alphaOf(blurred)

        val inside = BooleanArray(mask.size) { mask[it] > 127 }
        val depth = smooth(smooth(distanceInside(inside, width, height)))
        val pixels = IntArray(mask.size) { i ->
            val glassHeight = (depth[i] / bevel).coerceAtMost(1f)
            Color.rgb(mask[i], (glassHeight * 255).toInt(), shadow[i])
        }
        return Bitmap.createBitmap(pixels, width, height, Bitmap.Config.ARGB_8888)
    }

    private fun alphaOf(bitmap: Bitmap): IntArray {
        val pixels = IntArray(width * height)
        bitmap.getPixels(pixels, 0, width, 0, 0, width, height)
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

    private companion object {
        /** Höhe der Ziffern im Verhältnis zum Display. */
        const val TIME_HEIGHT = 0.72f

        const val SHADOW_BLUR = 10f

        const val GLASS_SHADER = """
            uniform shader background;
            uniform shader shape;
            uniform float bevel;

            float glassHeight(float2 p) { return shape.eval(p).g; }

            /** 1 bei x = 0, fällt zu beiden Seiten weich auf 0 ab. */
            float stripe(float x, float halfWidth) { return 1.0 - smoothstep(0.0, halfWidth, abs(x)); }

            half4 main(float2 p) {
                float inside = shape.eval(p).r;

                // Weicher Schatten, der die Schrift vom Hintergrund abhebt.
                float3 color = float3(background.eval(p).rgb) * (1.0 - 0.3 * shape.eval(p - float2(0.0, 3.0)).b);
                if (inside <= 0.0) return half4(half3(color), 1.0);

                float h = glassHeight(p);
                float2 slope = float2(
                    glassHeight(p + float2(1.5, 0.0)) - glassHeight(p - float2(1.5, 0.0)),
                    glassHeight(p + float2(0.0, 1.5)) - glassHeight(p - float2(0.0, 1.5)));
                float2 inward = slope / max(length(slope), 0.02);

                // Runder Rand wie ein Viertelkreis: innen flach, außen immer steiler.
                float edge = 1.0 - h;
                float curve = 1.0 - sqrt(max(0.0, 1.0 - edge * edge));
                float2 q = p + inward * curve * bevel * 2.5;

                // Innen nur ganz leicht weichgezeichnet, gerade genug für den Eindruck von Glas.
                float3 glass = float3(0.0);
                for (int i = 0; i < 10; i++) {
                    float a = float(i) * 2.39996;
                    float r = 3.2 * sqrt((float(i) + 0.5) / 10.0);
                    glass += float3(background.eval(q + float2(cos(a), sin(a)) * r).rgb) / 10.0;
                }
                float grey = dot(glass, float3(0.299, 0.587, 0.114));
                glass = mix(glass, float3(1.0), 0.11);

                // Auf fast weißen Bildern wird das Glas dunkler statt heller.
                glass *= 1.0 - 0.16 * smoothstep(0.65, 1.0, grey);

                // Feine doppelte Lichtkante: außen hell, dann ein dunkler Saum, innen noch ein Schimmer.
                float depth = h * bevel;
                float light = abs(dot(inward, float2(0.5, 0.866)));
                glass *= 1.0 - 0.14 * stripe(depth - 3.4, 1.6);
                glass += stripe(depth - 5.6, 1.6) * 0.09;
                glass += stripe(depth - 1.1, 1.3) * (0.18 + 0.38 * light);

                return half4(half3(clamp(mix(color, glass, inside), 0.0, 1.0)), 1.0);
            }
        """
    }
}
