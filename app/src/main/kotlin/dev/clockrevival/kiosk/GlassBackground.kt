package dev.clockrevival.kiosk

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.text.format.DateFormat
import android.util.AttributeSet
import android.widget.FrameLayout
import java.util.Date
import kotlin.math.min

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

    val style = GlassStyle(context.getSharedPreferences("glass", Context.MODE_PRIVATE))

    private val shader = RuntimeShader(GLASS_SHADER)
    private val shapePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        style = Paint.Style.FILL_AND_STROKE
        strokeJoin = Paint.Join.ROUND
    }

    private val ticker = MinuteTicker(context, ::updateGlass)
    private val update = Runnable { updateGlass() }

    override fun onVisibilityAggregated(isVisible: Boolean) {
        super.onVisibilityAggregated(isVisible)
        ticker.isRunning = isVisible
        if (isVisible) updateGlass()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        updateGlass()
    }

    /** Nach einer Änderung an [style]. Schnelle Änderungen hintereinander werden zusammengefasst. */
    fun onStyleChanged() {
        removeCallbacks(update)
        post(update)
    }

    private fun updateGlass() {
        if (!showGlass) {
            setRenderEffect(null)
            return
        }
        if (!ticker.isRunning || width == 0 || height == 0) return

        val size = style[GlassSetting.HEIGHT] * height
        val digits = DigitShapes(
            height = size,
            width = size * style[GlassSetting.WIDTH],
            stroke = size * style[GlassSetting.STROKE],
            gap = size * style[GlassSetting.GAP],
        )
        val outlines = digits.outlines(DateFormat.format("HH:mm", Date()).toString())
        val fit = fitToScreen(outlines)
        outlines.forEach { it.transform(fit) }
        shapePaint.strokeWidth = 2 * digits.rounding

        val maxDepth = digits.stroke / 2
        shader.setFloatUniform("maxDepth", maxDepth)
        shader.setFloatUniform("milk", style[GlassSetting.MILK])
        shader.setFloatUniform("blur", style[GlassSetting.BLUR])
        shader.setFloatUniform("refraction", style[GlassSetting.REFRACTION])
        shader.setFloatUniform("shine", style[GlassSetting.SHINE])
        val shape = BitmapShader(shapeBitmap(outlines, maxDepth), Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
        shape.filterMode = BitmapShader.FILTER_MODE_LINEAR
        shader.setInputBuffer("shape", shape)
        setRenderEffect(RenderEffect.createRuntimeShaderEffect(shader, "background"))
    }

    /** Auf die Mitte des Displays. Zu breite Uhrzeiten werden schmaler, damit nichts abgeschnitten wird. */
    private fun fitToScreen(outlines: List<Path>): Matrix {
        val all = RectF()
        val box = RectF()
        for (outline in outlines) {
            outline.computeBounds(box, true)
            all.union(box)
        }
        val scaleX = min(1f, width * 0.96f / all.width())
        return Matrix().apply {
            setScale(scaleX, 1f)
            postTranslate(width / 2f, height / 2f)
        }
    }

    /** Rot: die Form. Grün: Abstand zum Rand, 1 bei [maxDepth]. */
    private fun shapeBitmap(outlines: List<Path>, maxDepth: Float): Bitmap {
        val drawing = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(drawing)
        for (outline in outlines) canvas.drawPath(outline, shapePaint)
        val mask = alphaOf(drawing)

        val inside = BooleanArray(mask.size) { mask[it] > 127 }
        val depth = smooth(smooth(distanceInside(inside, width, height)))
        val pixels = IntArray(mask.size) { i ->
            Color.rgb(mask[i], ((depth[i] / maxDepth).coerceAtMost(1f) * 255).toInt(), 0)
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
        const val GLASS_SHADER = """
            uniform shader background;
            uniform shader shape;
            uniform float maxDepth;
            uniform float milk;
            uniform float blur;
            uniform float refraction;
            uniform float shine;

            float depthAt(float2 p) { return shape.eval(p).g * maxDepth; }

            half4 main(float2 p) {
                float3 color = float3(background.eval(p).rgb);
                float inside = shape.eval(p).r;
                if (inside <= 0.0) return half4(half3(color), 1.0);

                float depth = depthAt(p);
                float2 slope = float2(
                    depthAt(p + float2(1.5, 0.0)) - depthAt(p - float2(1.5, 0.0)),
                    depthAt(p + float2(0.0, 1.5)) - depthAt(p - float2(0.0, 1.5)));
                float2 inward = slope / max(length(slope), 0.3);

                // Gebogener Rand: Dort sieht man das Bild von weiter drüben, zusammengestaucht.
                float rim = max(3.0, maxDepth * 0.55);
                float edge = 1.0 - clamp(depth / rim, 0.0, 1.0);
                float curve = edge * edge;
                float2 bend = inward * curve * maxDepth * 2.2 * refraction;

                // Innen leicht weichgezeichnet.
                float3 glass = float3(0.0);
                for (int i = 0; i < 12; i++) {
                    float a = float(i) * 2.39996;
                    float r = blur * sqrt((float(i) + 0.5) / 12.0);
                    glass += float3(background.eval(p + bend + float2(cos(a), sin(a)) * r).rgb) / 12.0;
                }
                // Am Rand scharf und mit leichtem Farbsaum wie bei echtem Glas.
                float3 sharp = float3(
                    background.eval(p + bend * 0.92).r,
                    background.eval(p + bend).g,
                    background.eval(p + bend * 1.08).b);
                glass = mix(glass, sharp, smoothstep(0.1, 0.6, edge));

                // Milchig: dunkle Bilder werden heller, fast weiße etwas dunkler.
                float grey = dot(glass, float3(0.299, 0.587, 0.114));
                float bright = smoothstep(0.5, 0.9, grey);
                float3 tint = float3(mix(1.0, 0.2, bright));
                glass = mix(glass, tint, min(1.0, milk * (1.0 + 0.7 * bright)));

                // Glanz nur auf Kanten, die zum Licht links oben zeigen, schwächer gegenüber.
                float facing = dot(-inward, float2(-0.6, -0.8));
                float lit = facing > 0.0 ? pow(facing, 2.0) : 0.4 * pow(-facing, 3.0);
                float line = 1.0 - smoothstep(0.8, 2.4, depth);
                glass *= 1.0 + shine * 0.55 * facing * edge;
                glass += shine * lit * (line + 0.35 * edge * edge);

                return half4(half3(clamp(mix(color, glass, inside), 0.0, 1.0)), 1.0);
            }
        """
    }
}
