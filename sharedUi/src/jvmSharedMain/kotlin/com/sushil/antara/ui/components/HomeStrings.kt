package com.sushil.antara.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.hypot

/*
 * The cassette's tape, run up the whole of Home. One length of it makes a loop
 * across the head of the page; its two ends come down the two sides, slipping
 * behind each row of cards and out again under it, to the two ends that
 * [HomeEnding]'s cassette has pulled out of it.
 *
 * Nothing here moves. A row's strings belong to that row, and are laid out
 * once for its size, so that scrolling draws nothing anew. Rows need not know
 * of each other: every string leaves by the side it came from.
 */

/** The page the strings lie on, where there are any: on Home. Null elsewhere. */
internal val LocalHomeStrings = staticCompositionLocalOf<Color?> { null }

/** Where a row's two strings come down between its cards, in dp from the leading edge. */
data class StringGaps(val leading: Float?, val trailing: Float?)

/**
 * The gaps, in a row [width] wide of cards [card] wide and [gap] apart, for
 * the leading string and the trailing one to come down through: the first, and
 * the last that is clear of the far edge. With a single gap on the page, it is
 * the string's whose side it is on, and the other stays behind the cards.
 */
fun stringGaps(width: Float, gutter: Float, card: Float, gap: Float): StringGaps {
    val first = gutter + card + gap / 2
    val edge = width - gap - 2
    if (card <= 0 || first > edge) return StringGaps(null, null)
    val last = first + ((edge - first) / (card + gap)).toInt() * (card + gap)
    return when {
        last > first -> StringGaps(first, last)
        first > width * 0.6f -> StringGaps(null, first)
        else -> StringGaps(first, null)
    }
}

/**
 * Draws Home's two strings behind a row of cards this is the modifier of. Does
 * nothing off Home.
 *
 * @param card how wide each card is, and [gap] the space between two.
 * @param art how tall the cards' pictures are, where there are names under
 * them. The strings then come down between the names rather than behind them.
 * Null for cards that fill the row's height.
 * @param top the room the row leaves over its cards, and [bottom] under them.
 * @param drop how far under the row the strings run out to the sides.
 */
@Composable
fun Modifier.homeStrings(
    card: Dp,
    gap: Dp,
    art: Dp? = null,
    gutter: Dp = PAGE_GUTTER,
    top: Dp = 0.dp,
    bottom: Dp = 0.dp,
    drop: Dp = if (art != null) 16.dp else 14.dp,
    weight: Float = 1f,
): Modifier {
    val page = LocalHomeStrings.current ?: return this
    return stringsBehind(page, weight, shadeEnd = { height -> top + (art ?: (height - top - bottom)) }) { width, height ->
        val row = height - top.value - bottom.value
        val gaps = stringGaps(width, gutter.value, card.value, gap.value)
        rowStrings(width, top.value, art?.value, row, gaps, (card + gap).value, drop.value)
    }
}

/** Keeps a name readable where a string passes behind it as its row is swiped. */
@Composable
internal fun Modifier.overStrings(): Modifier {
    val page = LocalHomeStrings.current ?: return this
    return background(page, RoundedCornerShape(5.dp))
}

/** The loop across the head of Home, over and past the mark, whose foot is [markFoot] down. */
@Composable
internal fun Modifier.homeHeadString(markFoot: Dp): Modifier {
    val page = LocalHomeStrings.current ?: return this
    return stringsBehind(page) { width, _ -> listOf(headString(width, markFoot.value)) }
}

/** The same loop on the TV, between the mark and the tab bar, running on under the bar. */
@Composable
fun Modifier.tvHeadString(page: Color): Modifier =
    stringsBehind(page, weight = TV_WEIGHT) { width, _ -> listOf(tvHeadString(width)) }

/** One length of the tape hung from side to side, [weight] as wide as on Home. [hungAt] tells how low it hangs. */
internal fun Modifier.hungString(page: Color, top: Dp, sag: Dp, weight: Float): Modifier =
    stringsBehind(page, weight) { width, _ ->
        val (low, end) = top.value + sag.value to width + OUT
        listOf(
            StringRun(-OUT, top.value, lit = 1f)
                .to(width * HUNG, low, width * (1 - HUNG), low, end, top.value),
        )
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

/** Turns the strings on for [content]'s rows, on a page of colour [page]. */
@Composable
fun ProvideHomeStrings(page: Color, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalHomeStrings provides page, content = content)
}

/** How much of the phone's width a string has on a TV, whose dp are seen from further off. */
const val TV_WEIGHT = 0.85f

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

private fun rowStrings(
    width: Float,
    top: Float,
    art: Float?,
    row: Float,
    gaps: StringGaps,
    pitch: Float,
    drop: Float,
): List<StringRun> = buildList {
    val out = top + row + drop
    val enter = top + 21f
    if (art == null) {
        // Nothing to keep clear of under the cards: each string swings in
        // behind them and back out.
        add(
            StringRun(-OUT, enter, lit = -1f)
                .to(30f, enter, 125f, top + row * 0.20f, 125f, top + row * 0.49f)
                .to(125f, top + row * 0.84f, 125f, out, -OUT, out),
        )
        val turn = ((gaps.trailing ?: gaps.leading ?: (width * 0.65f)) - 110f).coerceAtLeast(60f)
        add(
            StringRun(width + OUT, enter, lit = 1f)
                .to(width - 40f, enter, turn, top + row * 0.20f, turn, top + row * 0.49f)
                .to(turn, top + row * 0.84f, width - 100f, out, width + OUT, out),
        )
        return@buildList
    }
    val foot = top + art
    val names = top + row - 4f
    // Down through the gap as far as the names go, then round and out.
    fun StringRun.leave(x: Float, side: Float): StringRun {
        val straight = foot + (names - foot) * 0.45f
        val end = if (side < 0) -OUT else width + OUT
        val turned = x + side * 26f
        return to(x, straight + 4f, x, names - 4f, x, names)
            .to(x, names + 10f, x + side * 10f, out, turned, out)
            .to(turned + (end - turned) * 0.35f, out, turned + (end - turned) * 0.7f, out + 8f, end, out + 4f)
    }
    val straight = foot + (names - foot) * 0.45f
    val leading = gaps.leading
    val trailing = gaps.trailing
    if (leading != null) {
        add(
            StringRun(-OUT, enter, lit = -1f)
                .to(leading * 0.5f, enter, leading, top + art * 0.35f, leading, straight)
                .leave(leading, -1f),
        )
    } else {
        // In behind the first card, and out again the way it came.
        add(
            StringRun(-OUT, enter, lit = -1f)
                .to(80f, enter, 80f, top + art * 0.86f, -OUT, top + art * 0.86f),
        )
    }
    if (trailing != null) {
        // Round behind the card before the gap, and back to it.
        val turn = (trailing - pitch * 0.68f).coerceAtLeast(40f)
        add(
            StringRun(width + OUT, enter, lit = 1f)
                .to(width - 20f, enter, turn, top + art * 0.10f, turn, top + art * 0.42f)
                .to(turn, top + art * 0.78f, trailing, top + art * 0.66f, trailing, straight)
                .leave(trailing, 1f),
        )
    }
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

private fun Modifier.stringsBehind(
    page: Color,
    weight: Float = 1f,
    /** The line the cards end on: the strings are in their shade down to it. */
    shadeEnd: ((Dp) -> Dp)? = null,
    runs: (width: Float, height: Float) -> List<StringRun>,
): Modifier = drawWithCache {
    val unit = density
    val strings = runs(size.width / unit, size.height / unit).map { it.drawn(unit, weight) }
    val tape = if (page.luminance() < 0.5f) OnDark else OnLight
    val body: Brush = if (shadeEnd == null) {
        SolidColor(tape.body)
    } else {
        val foot = shadeEnd((size.height / unit).dp).toPx()
        Brush.verticalGradient(
            listOf(lerp(tape.body, Color.Black, 0.38f), tape.body),
            startY = foot,
            endY = foot + 11.dp.toPx(),
        )
    }
    val wide = Stroke(WIDTH * weight * unit, join = StrokeJoin.Round)
    val shadow = Stroke((WIDTH + 1f) * weight * unit, join = StrokeJoin.Round)
    val shade = Stroke((WIDTH + 3f) * weight * unit, join = StrokeJoin.Round)
    val thin = Stroke(LIGHT * weight * unit, join = StrokeJoin.Round)
    val mirrored = layoutDirection == LayoutDirection.Rtl
    onDrawBehind {
        scale(if (mirrored) -1f else 1f, 1f) {
            strings.forEach { string ->
                translate(0f, 2.5f * weight * unit) { drawPath(string.body, tape.shadow, style = shadow) }
                strand(string.body, string.light, body, tape.light, wide, thin)
                string.over?.let { over ->
                    drawPath(over.shade, lerp(tape.body, Color.Black, 0.5f), style = shade)
                    strand(over.body, over.light, body, tape.light, wide, thin)
                }
            }
        }
    }
}

private fun DrawScope.strand(line: Path, light: Path, body: Brush, lit: Color, wide: Stroke, thin: Stroke) {
    drawPath(line, body, style = wide)
    drawPath(light, lit, style = thin)
}
