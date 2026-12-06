package dev.clockrevival.kiosk

import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PointF
import android.graphics.RectF
import kotlin.math.hypot
import kotlin.math.max

/**
 * Ziffern als Linien, die überall gleich dick gezeichnet werden. Eine normale Schrift in die Länge
 * zu ziehen geht nicht, die Querstriche würden dabei viel dicker als die Längsstriche.
 *
 * @param width Breite einer Ziffer ohne die Strichdicke
 * @param space Breite eines Leerzeichens, der Abstand kommt auf beiden Seiten dazu
 * @param rounding Halbmesser der leicht runden Strichenden
 * @param heavy für fette Ziffern: die 1 bekommt eine geschwungene Fahne
 */
class DigitShapes(
    height: Float,
    width: Float,
    val stroke: Float,
    private val gap: Float,
    private val space: Float = 0f,
    val rounding: Float = stroke * 0.14f,
    private val heavy: Boolean = false,
) {
    // Maße der Mittellinien, der Strich ragt auf jeder Seite noch um stroke / 2 darüber hinaus.
    private val w = width
    private val h = height - stroke
    private val r = w / 2
    private val end = stroke / 2
    private val dot = stroke * 0.58f

    private val linePaint = Paint().apply {
        style = Paint.Style.STROKE
        strokeWidth = stroke - 2 * rounding
        strokeCap = Paint.Cap.BUTT
        strokeJoin = Paint.Join.MITER
    }

    /** Umrisse der Striche, um (0, 0) zentriert. Noch ohne [rounding], das kommt als runder Rand dazu. */
    fun outlines(text: String): List<Path> {
        val result = mutableListOf<Path>()
        var x = 0f
        for (char in text) {
            val (shapes, width) = when (char) {
                ':' -> colon() to 2 * dot
                ' ' -> emptyList<Path>() to space
                else -> digit(char)
            }
            for (shape in shapes) result += shape.apply { offset(x, 0f) }
            x += width + gap
        }
        val center = Matrix().apply { setTranslate(-(x - gap) / 2, -(h + stroke) / 2) }
        result.forEach { it.transform(center) }
        return result
    }

    private fun colon() = listOf(0.287f, 0.713f).map { y ->
        Path().apply { addCircle(dot, (h + stroke) * y, dot - rounding, Path.Direction.CW) }
    }

    private fun digit(char: Char): Pair<List<Path>, Float> {
        polygons(char)?.let { (polygons, width) -> return polygons.map(::shrunk) to width }
        val width = if (char == '1') w * 0.6f else w
        val outlines = lines(char).map { line ->
            line.offset(end, end)
            Path().also {
                linePaint.getFillPath(line, it)
                if (char == '1') it.op(box(width), Path.Op.INTERSECT)
            }
        }
        return outlines to width + stroke
    }

    /** Die Fahne der 1 ragt oben etwas heraus und wird hiermit bündig abgeschnitten. */
    private fun box(width: Float) = Path().apply {
        addRect(rounding, rounding, width + stroke - rounding, h + stroke - rounding, Path.Direction.CW)
    }

    /** Ziffern mit schrägen Strichen: Ecken im Uhrzeigersinn, dazu die Breite. Null, wenn [lines] zuständig ist. */
    private fun polygons(char: Char): Pair<List<List<PointF>>, Float>? {
        val s = stroke
        val bottom = h + s
        return when (char) {
            '1' -> {
                if (heavy) return null
                val flag = s * 0.6f + w * 0.225f
                listOf(
                    polygon(
                        flag, 0f, flag + s, 0f, flag + s, bottom, flag, bottom,
                        flag, s, 0f, s + flag * 0.79f, 0f, flag,
                    ),
                ) to flag + s
            }
            '4' -> {
                val width = w + s * 1.2f
                val stemRight = width - s * 0.6f
                val stemLeft = stemRight - s * 0.96f
                val barTop = bottom * 0.726f
                val barBottom = barTop + s * 0.93f
                val slopeEnd = barTop + s * 0.2f
                val holeTop = s * 1.45f
                // Außen- und Innenkante des schrägen Strichs sind parallel.
                val thickness = s * 0.92f
                val topLeft = (stemLeft - thickness) / (1 - holeTop / slopeEnd)
                fun slope(y: Float) = topLeft * (1 - y / slopeEnd)
                listOf(
                    polygon(
                        topLeft, 0f, stemRight, 0f, stemRight, holeTop, stemLeft, holeTop,
                        slope(barBottom) + thickness, barBottom, 0f, barBottom, 0f, slopeEnd,
                    ),
                    polygon(stemLeft, 0f, stemRight, 0f, stemRight, bottom, stemLeft, bottom),
                    polygon(0f, barTop, width, barTop, width, barBottom, 0f, barBottom),
                ) to width
            }
            '7' -> {
                val width = w + s
                val bar = s * 0.94f
                val foot = width * 0.18f
                listOf(
                    polygon(
                        0f, 0f, width, 0f, width, bar, foot + s * 1.03f, bottom,
                        foot, bottom, width - s * 1.08f, bar, 0f, bar,
                    ),
                ) to width
            }
            else -> null
        }
    }

    private fun polygon(vararg xy: Float) = xy.toList().chunked(2) { (x, y) -> PointF(x, y) }

    /** Alle Kanten um [rounding] nach innen geschoben. */
    private fun shrunk(corners: List<PointF>): Path {
        val path = Path()
        corners.forEachIndexed { i, corner ->
            val before = corners[(i + corners.size - 1) % corners.size]
            val after = corners[(i + 1) % corners.size]
            val length1 = hypot(corner.x - before.x, corner.y - before.y)
            val length2 = hypot(after.x - corner.x, after.y - corner.y)
            val dx1 = (corner.x - before.x) / length1
            val dy1 = (corner.y - before.y) / length1
            val dx2 = (after.x - corner.x) / length2
            val dy2 = (after.y - corner.y) / length2
            // Der Punkt, der von beiden Kanten den Abstand rounding hat.
            val scale = rounding / (1 + dx1 * dx2 + dy1 * dy2)
            val x = corner.x - (dy1 + dy2) * scale
            val y = corner.y + (dx1 + dx2) * scale
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        return path.apply { close() }
    }

    private fun lines(char: Char): List<Path> = when (char) {
        '0' -> listOf(loop(0f, h))
        '1' -> listOf(
            line { moveTo(w * 0.6f, -tip); lineTo(w * 0.6f, h + tip) },
            line {
                moveTo(-tip, h * 0.2f)
                cubicTo(w * 0.25f, h * 0.2f, w * 0.5f, h * 0.14f, w * 0.56f, -tip)
            },
        )
        '2' -> listOf(
            line {
                moveTo(0f, h * 0.28f)
                lineTo(0f, r)
                arch(0f)
                lineTo(w, max(r, h * 0.2f))
                slopeToBase()
            },
            line { moveTo(-tip, h); lineTo(w + tip, h) },
        )
        '3' -> listOf(
            line {
                moveTo(0f, h * 0.24f)
                lineTo(0f, r)
                arch(0f)
                lineTo(w, h * 0.47f - r)
                cubicTo(w, h * 0.47f - r * 0.35f, w * 0.75f, h * 0.47f, w * 0.35f, h * 0.47f)
            },
            line {
                moveTo(w * 0.35f, h * 0.47f)
                cubicTo(w * 0.75f, h * 0.47f, w, h * 0.47f + r * 0.35f, w, h * 0.47f + r)
                lineTo(w, h - r)
                bowl(h)
                lineTo(0f, h * 0.76f)
            },
        )
        '5' -> listOf(
            line { moveTo(-tip, 0f); lineTo(w * 0.94f + tip, 0f) },
            line { moveTo(0f, -tip); lineTo(0f, h * 0.56f) },
            line {
                moveTo(0f, h * 0.38f + r)
                arch(h * 0.38f)
                lineTo(w, h - r)
                bowl(h)
                lineTo(0f, h * 0.71f)
            },
        )
        '6' -> listOf(
            loop(h * 0.39f, h),
            line {
                moveTo(0f, h - r)
                lineTo(0f, r)
                arch(0f)
                lineTo(w, h * 0.25f)
            },
        )
        '8' -> listOf(loop(0f, h * 0.47f, inset = w * 0.03f), loop(h * 0.47f, h))
        '9' -> lines('6').onEach {
            it.transform(Matrix().apply { setRotate(180f, w / 2, h / 2) })
        }
        else -> emptyList()
    }

    /** So weit ragen gerade Enden über die Mittellinie der Nachbarstriche hinaus. */
    private val tip get() = end - rounding

    private fun line(draw: Path.() -> Unit) = Path().apply(draw)

    private fun loop(top: Float, bottom: Float, inset: Float = 0f) =
        Path().apply { addRoundRect(inset, top, w - inset, bottom, r - inset, r - inset, Path.Direction.CW) }

    /** Schräger Strich der 2. Seine linke Kante endet genau an der oberen linken Ecke des Querstrichs. */
    private fun Path.slopeToBase() {
        val startX = w * 0.7f
        val startY = h * 0.566f
        var endX = 0f
        var endY = h
        // Wo der Strich endet, hängt von seiner Neigung ab und umgekehrt.
        repeat(5) {
            val length = hypot(startX - endX, endY - startY)
            endX = -tip + tip * (endY - startY) / length
            endY = h - tip + tip * (startX - endX) / length
        }
        val bendY = startY - (w - startX) * (endY - startY) / (startX - endX)
        quadTo(w, bendY, startX, startY)
        lineTo(endX, endY)
    }

    /** Halbkreis oben, von links nach rechts. */
    private fun Path.arch(top: Float) = arcTo(RectF(0f, top, w, top + w), 180f, 180f)

    /** Halbkreis unten, von rechts nach links. */
    private fun Path.bowl(bottom: Float) = arcTo(RectF(0f, bottom - w, w, bottom), 0f, 180f)
}
