package dev.clockrevival.kiosk

import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF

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

    private fun colon() = listOf(0.28f, 0.72f).map { y ->
        Path().apply { addCircle(dot, (h + stroke) * y, dot - rounding, Path.Direction.CW) }
    }

    private fun digit(char: Char): Pair<List<Path>, Float> {
        val width = if (char == '1') w * 0.6f else w
        val outlines = lines(char).map { line ->
            line.offset(end, end)
            Path().also {
                linePaint.getFillPath(line, it)
                if (char in "14") it.op(box(width), Path.Op.INTERSECT)
            }
        }
        return outlines to width + stroke
    }

    /** Schräge Striche von 1 und 4 laufen zu weit und werden hiermit bündig abgeschnitten. */
    private fun box(width: Float) = Path().apply {
        addRect(rounding, rounding, width + stroke - rounding, h + stroke - rounding, Path.Direction.CW)
    }

    private fun lines(char: Char): List<Path> = when (char) {
        '0' -> listOf(loop(0f, h))
        '1' -> listOf(
            line { moveTo(w * 0.6f, -tip); lineTo(w * 0.6f, h + tip) },
            if (heavy) line {
                moveTo(-tip, h * 0.2f)
                cubicTo(w * 0.25f, h * 0.2f, w * 0.5f, h * 0.14f, w * 0.56f, -tip)
            } else line { moveTo(-tip, h * 0.17f); lineTo(w * 0.6f, h * 0.035f) },
        )
        '2' -> listOf(
            line {
                moveTo(0f, h * 0.28f)
                lineTo(0f, r)
                arch(0f)
                lineTo(w, h * 0.2f)
                cubicTo(w, h * 0.45f, w * 0.1f, h * 0.68f, 0f, h)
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
        '4' -> listOf(
            line { moveTo(w * 0.74f, -tip); lineTo(w * 0.74f, h + tip) },
            line { moveTo(w * 0.8f, -h * 0.2f); lineTo(0f, h * 0.74f) },
            line { moveTo(-tip, h * 0.74f); lineTo(w + tip, h * 0.74f) },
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
        '7' -> listOf(
            line { moveTo(-tip, 0f); lineTo(w + tip, 0f) },
            line { moveTo(w, 0f); cubicTo(w * 0.9f, h * 0.32f, w * 0.3f, h * 0.5f, w * 0.28f, h + tip) },
        )
        '8' -> listOf(loop(0f, h * 0.47f), loop(h * 0.47f, h))
        '9' -> lines('6').onEach {
            it.transform(Matrix().apply { setRotate(180f, w / 2, h / 2) })
        }
        else -> emptyList()
    }

    /** So weit ragen gerade Enden über die Mittellinie der Nachbarstriche hinaus. */
    private val tip get() = end - rounding

    private fun line(draw: Path.() -> Unit) = Path().apply(draw)

    private fun loop(top: Float, bottom: Float) =
        Path().apply { addRoundRect(0f, top, w, bottom, r, r, Path.Direction.CW) }

    /** Halbkreis oben, von links nach rechts. */
    private fun Path.arch(top: Float) = arcTo(RectF(0f, top, w, top + w), 180f, 180f)

    /** Halbkreis unten, von rechts nach links. */
    private fun Path.bowl(bottom: Float) = arcTo(RectF(0f, bottom - w, w, bottom), 0f, 180f)
}
