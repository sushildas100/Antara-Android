package com.sushil.antara.ui.components

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import kotlin.math.hypot

/*
 * Lengths of the cassette's tape: the loop across the head of Home, which ends
 * on [HomeEnding]'s cassette with more of it, and the line the account card's
 * photos hang on. Nothing here moves.
 */

/** The loop across the head of Home, over and past the mark, whose foot is [markFoot] down. */
internal fun Modifier.homeHeadString(page: Color, markFoot: Dp): Modifier =
    stringBehind(page) { width -> headString(width, markFoot.value) }

/** The same loop on the TV, between the mark and the tab bar, running on under the bar. */
fun Modifier.tvHeadString(page: Color): Modifier =
    stringBehind(page, weight = TV_WEIGHT) { width -> tvHeadString(width) }

/** One length of the tape hung from side to side, [weight] as wide as on Home. [hungAt] tells how low it hangs. */
internal fun Modifier.hungString(page: Color, top: Dp, sag: Dp, weight: Float): Modifier =
    stringBehind(page, weight) { width ->
        val low = top.value + sag.value
        StringRun(-OUT, top.value, lit = 1f)
            .to(width * HUNG, low, width * (1 - HUNG), low, width + OUT, top.value)
    }

/** How far under its ends a [hungString] is at [x] across [width], for each 1 of its sag. */
internal fun hungAt(x: Float, width: Float): Float {
    var (from, to) = 0f to 1f
    repeat(16) {
        val t = (from + to) / 2
        val s = 1 - t
        val at = s * s * s * -OUT + 3 * s * s * t * width * HUNG +
            3 * s * t * t * width * (1 - HUNG) + t * t * t * (width + OUT)
        if (at < x) from = t else to = t
    }
    return 3 * from * (1 - from)
}

/** Where along its width a hung string bends, from either end. */
private const val HUNG = 0.22f

/** How much of the phone's width a string has on a TV, whose dp are seen from further off. */
private const val TV_WEIGHT = 0.85f

// ---- Where they run, in dp ---------------------------------------------------------

/** How far past the page's edges a string goes on. */
private const val OUT = 24f

/**
 * One string: cubic curves end to end. [lit] is the side its light is on as it
 * runs, 1 for the left of its way and -1 for the right. Of the curve [over],
 * the part round its crossing at [crossing] lies on top of the rest.
 */
private class StringRun(x: Float, y: Float, val lit: Float, val over: Int = -1, val crossing: Float = 0f) {
    val points = mutableListOf(x, y)

    fun to(x1: Float, y1: Float, x2: Float, y2: Float, x: Float, y: Float) = apply {
        points += listOf(x1, y1, x2, y2, x, y)
    }

    val curves get() = (points.size - 2) / 6
}

/** The width the loop was drawn for. A wider page gives the extra to the two runs beside it. */
private const val DRAWN = 360f

private fun headString(width: Float, markFoot: Float): StringRun {
    val half = (width - DRAWN) / 2
    val y = markFoot - 106.5f
    fun before(x: Float) = x * (120f + half) / 120f
    fun after(x: Float) = x + half + (x - 218f) / 112f * half
    // Into the loop the string keeps its slope however far the page stretches it: a kink shows otherwise.
    val lean = 32f + (half / 12f).coerceIn(-2f, 14f)
    return StringRun(-OUT, y + 54f, lit = 1f, over = 3, crossing = 0.73f)
        .to(before(40f), y + 31f, 120f + half - lean, y + 79f - lean * 1.05f, 120f + half, y + 79f)
        .to(134f + half, y + 94f, 145f + half, y + 105f, 163f + half, y + 105f)
        .to(202f + half, y + 103f, 216f + half, y + 50f, 188f + half, y + 50f)
        .to(161f + half, y + 50f, 166f + half, y + 106f, 218f + half, y + 108f)
        .to(after(270f), y + 110f, after(292f), y + 92f, after(330f), y + 95f)
        .to(after(345f), y + 96f, after(360f), y + 99f, width + OUT, y + 98f)
}

private fun tvHeadString(width: Float): StringRun {
    fun x(x: Float) = 20f + x * 0.86f
    fun y(y: Float) = 61f - (108f - y) * 0.86f
    return StringRun(-OUT, y(54f), lit = 1f, over = 3, crossing = 0.73f)
        .to(x(30f), y(36f), x(88f), y(45f), x(120f), y(79f))
        .to(x(134f), y(94f), x(145f), y(105f), x(163f), y(105f))
        .to(x(202f), y(103f), x(216f), y(50f), x(188f), y(50f))
        .to(x(161f), y(50f), x(166f), y(106f), x(218f), y(108f))
        .to(x(330f), y(110f), width - 260f, 57f, width + OUT, 60f)
}

// ---- Drawing them ------------------------------------------------------------------

/** A string's width, and that of the light along it. */
private const val WIDTH = 8.5f
private const val LIGHT = 1.2f

private class Tape(val body: Color, val light: Color, val shadow: Color)

private val OnDark = Tape(Color(0xFF55352B), Color(0xFFC08A6D), Color.Black.copy(alpha = 0.30f))
private val OnLight = Tape(Color(0xFF5A382C), Color(0xFFC4917A), Color.Black.copy(alpha = 0.10f))

/** One string ready to draw: itself, its light, and what of both lies on top at a crossing. */
private class DrawnString(val body: Path, val light: Path, val over: Crossing?)

/** The part lying on top, and the shorter part whose shade falls on the string under it. */
private class Crossing(val body: Path, val light: Path, val shade: Path)

/** Points along each curve, for the light, which runs beside it. */
private const val STEPS = 20

private fun StringRun.drawn(unit: Float, weight: Float): DrawnString {
    val p = points
    val aside = WIDTH * 0.27f * weight * lit

    /** The string at [t] along curve [c], and the light beside it. */
    fun at(c: Int, t: Float, offset: Float): Offset {
        val i = c * 6
        val s = 1 - t
        fun place(a: Int) = s * s * s * p[i + a] + 3 * s * s * t * p[i + 2 + a] + 3 * s * t * t * p[i + 4 + a] + t * t * t * p[i + 6 + a]
        fun slope(a: Int) = s * s * (p[i + 2 + a] - p[i + a]) + 2 * s * t * (p[i + 4 + a] - p[i + 2 + a]) + t * t * (p[i + 6 + a] - p[i + 4 + a])
        val (dx, dy) = slope(0) to slope(1)
        val long = hypot(dx, dy).coerceAtLeast(0.001f)
        return Offset(place(0) + dy / long * offset, place(1) - dx / long * offset) * unit
    }

    fun line(c: Int, from: Float, to: Float, offset: Float, path: Path) {
        for (step in 0..STEPS) {
            val spot = at(c, from + (to - from) * step / STEPS, offset)
            if (path.isEmpty) path.moveTo(spot.x, spot.y) else path.lineTo(spot.x, spot.y)
        }
    }

    val body = Path().apply {
        moveTo(p[0] * unit, p[1] * unit)
        for (c in 0 until curves) {
            val i = c * 6 + 2
            cubicTo(p[i] * unit, p[i + 1] * unit, p[i + 2] * unit, p[i + 3] * unit, p[i + 4] * unit, p[i + 5] * unit)
        }
    }
    val light = Path().also { for (c in 0 until curves) line(c, 0f, 1f, aside, it) }
    if (over < 0) return DrawnString(body, light, null)
    fun part(reach: Float, offset: Float) = Path().also { line(over, crossing - reach, crossing + reach, offset, it) }
    return DrawnString(body, light, Crossing(part(0.09f, 0f), part(0.09f, aside), part(0.05f, 0f)))
}

private fun Modifier.stringBehind(
    page: Color,
    weight: Float = 1f,
    run: (width: Float) -> StringRun,
): Modifier = drawWithCache {
    val unit = density
    val string = run(size.width / unit).drawn(unit, weight)
    val tape = if (page.luminance() < 0.5f) OnDark else OnLight
    val wide = Stroke(WIDTH * weight * unit, join = StrokeJoin.Round)
    val shadow = Stroke((WIDTH + 1f) * weight * unit, join = StrokeJoin.Round)
    val shade = Stroke((WIDTH + 3f) * weight * unit, join = StrokeJoin.Round)
    val thin = Stroke(LIGHT * weight * unit, join = StrokeJoin.Round)
    val mirrored = layoutDirection == LayoutDirection.Rtl
    onDrawBehind {
        scale(if (mirrored) -1f else 1f, 1f) {
            translate(0f, 2.5f * weight * unit) { drawPath(string.body, tape.shadow, style = shadow) }
            strand(string.body, string.light, tape, wide, thin)
            string.over?.let { over ->
                drawPath(over.shade, lerp(tape.body, Color.Black, 0.5f), style = shade)
                strand(over.body, over.light, tape, wide, thin)
            }
        }
    }
}

private fun DrawScope.strand(line: Path, light: Path, tape: Tape, wide: Stroke, thin: Stroke) {
    drawPath(line, tape.body, style = wide)
    drawPath(light, tape.light, style = thin)
}
