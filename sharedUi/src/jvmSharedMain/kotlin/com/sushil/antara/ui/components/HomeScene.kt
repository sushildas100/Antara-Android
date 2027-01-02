package com.sushil.antara.ui.components

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.FloatState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.sushil.antara.ui.player.PlayerSettings
import java.time.LocalTime
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.delay

/** Which of Home's four skies an hour belongs to. The Apple apps keep the same hours. */
enum class DayPart {
    MORNING, AFTERNOON, EVENING, NIGHT;

    companion object {
        /** [hour] from 0 to 23. */
        fun at(hour: Int): DayPart = when (hour) {
            in 5..11 -> MORNING
            in 12..16 -> AFTERNOON
            in 17..19 -> EVENING
            else -> NIGHT
        }
    }
}

/** The part of the day it is, looked at again while the page is in front. */
@Composable
private fun rememberDayPart(): DayPart {
    var part by remember { mutableStateOf(DayPart.at(LocalTime.now().hour)) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                part = DayPart.at(LocalTime.now().hour)
                delay(CLOCK_GAP_MS)
            }
        }
    }
    return part
}

private const val CLOCK_GAP_MS = 20_000L

// The scene is drawn on a board BOARD units tall and as wide as the page,
// standing on the scene's bottom edge. Places across it are given for a board
// PHONE units wide, a usual phone's, and keep their proportion on a wider one.
private val UNIT = 0.5.dp
private const val BOARD = 372f
private const val PHONE = 720f

/** How tall the scene's picture is. Given more room than this, its sky reaches higher. */
val HOME_SCENE_HEIGHT: Dp = UNIT * BOARD

/** How the scene dissolves into the page: gradually, and over most of its height, so there is no edge. */
private val FADE = arrayOf(
    0f to 1f, 0.34f to 1f, 0.46f to 0.93f, 0.58f to 0.74f,
    0.70f to 0.45f, 0.82f to 0.19f, 0.92f to 0.05f, 1f to 0f,
)

/** One sky's colours. [face], [groove], [label] and [hole] are the record's, which is its sun or moon. */
private class Palette(
    val sky: List<Color>,
    val far: Color,
    val near: Color,
    val mist: Color,
    val glow: Color,
    val face: Color,
    val groove: Color,
    val label: Color,
    val hole: Color,
)

private fun palette(part: DayPart, dark: Boolean): Palette = when (part) {
    DayPart.MORNING -> if (dark) MorningDark else MorningLight
    DayPart.AFTERNOON -> if (dark) AfternoonDark else AfternoonLight
    DayPart.EVENING -> if (dark) EveningDark else EveningLight
    DayPart.NIGHT -> if (dark) NightDark else NightLight
}

private val MorningDark = Palette(
    listOf(Color(0xFF5B6FD6), Color(0xFFC98FD0), Color(0xFFFFB59A), Color(0xFFFFE3B0)),
    far = Color(0xFFF0A7AE), near = Color(0xFF33224F), mist = Color(0xFFFFD9BD), glow = Color(0xFFFFD28A),
    face = Color(0xFFFFF1CF), groove = Color(0xFFF3B873), label = Color(0xFFFF8F5A), hole = Color(0xFFFFF1CF),
)
private val MorningLight = Palette(
    listOf(Color(0xFFA7B9FF), Color(0xFFDCC3F5), Color(0xFFFFC9CF), Color(0xFFFFE7CC)),
    far = Color(0xFFFFC3C0), near = Color(0xFFC391CF), mist = Color(0xFFFFF3EA), glow = Color(0xFFFFF0C2),
    face = Color(0xFFFFFAF0), groove = Color(0xFFFFC98F), label = Color(0xFFFF9A6E), hole = Color(0xFFFFFAF0),
)
private val AfternoonDark = Palette(
    listOf(Color(0xFF1F6FE5), Color(0xFF4EA6F8), Color(0xFF9FD6FF), Color(0xFFD9F3FF)),
    far = Color(0xFF9FD0EE), near = Color(0xFF0F3A4A), mist = Color(0xFFDFF5FF), glow = Color(0xFFFFF3C4),
    face = Color(0xFFFFFBE8), groove = Color(0xFFF5CF6B), label = Color(0xFFFFB52E), hole = Color(0xFFFFFBE8),
)
private val AfternoonLight = Palette(
    listOf(Color(0xFF7CC0FF), Color(0xFFA5D6FF), Color(0xFFCFEAFF), Color(0xFFF0FBFF)),
    far = Color(0xFFBFE3F7), near = Color(0xFF63B4C6), mist = Color(0xFFFFFFFF), glow = Color(0xFFFFFBE0),
    face = Color(0xFFFFFFFF), groove = Color(0xFFFFD877), label = Color(0xFFFFBE3D), hole = Color(0xFFFFFFFF),
)
private val EveningDark = Palette(
    listOf(Color(0xFF2A1055), Color(0xFF8F2A78), Color(0xFFF2566B), Color(0xFFFFB04F)),
    far = Color(0xFFC23E74), near = Color(0xFF1F0A33), mist = Color(0xFFFF8D63), glow = Color(0xFFFF9A4A),
    face = Color(0xFFFFE6B8), groove = Color(0xFFFF9A4A), label = Color(0xFFFF5A5F), hole = Color(0xFFFFE6B8),
)
private val EveningLight = Palette(
    listOf(Color(0xFFB99AF2), Color(0xFFF0A5D2), Color(0xFFFFB0A6), Color(0xFFFFD9A3)),
    far = Color(0xFFFFA9A4), near = Color(0xFFA673CC), mist = Color(0xFFFFE9DC), glow = Color(0xFFFFE2A6),
    face = Color(0xFFFFF6E2), groove = Color(0xFFFFB267), label = Color(0xFFFF7A73), hole = Color(0xFFFFF6E2),
)
private val NightDark = Palette(
    listOf(Color(0xFF050617), Color(0xFF171449), Color(0xFF332A7C), Color(0xFF473A9C)),
    far = Color(0xFF3B3488), near = Color(0xFF070718), mist = Color(0xFF5B50B8), glow = Color(0xFFB9B4FF),
    face = Color(0xFFF2EFFF), groove = Color(0xFFB6AEE6), label = Color(0xFFCFC8F5), hole = Color(0xFF171449),
)
private val NightLight = Palette(
    listOf(Color(0xFF7F86E0), Color(0xFFA09FEC), Color(0xFFC2BCF7), Color(0xFFE2DBFF)),
    far = Color(0xFFB9B2F3), near = Color(0xFF7C76D2), mist = Color(0xFFF4F1FF), glow = Color(0xFFFFFFFF),
    face = Color(0xFFFFFFFF), groove = Color(0xFFCFC8FB), label = Color(0xFFB3A9F2), hole = Color(0xFF8F8AE0),
)

/** The record's place in a sky, its radius, and how far it lights the air around it. */
private class Sun(val x: Float, val y: Float, val radius: Float, val reach: Float)

private fun sun(part: DayPart): Sun = when (part) {
    DayPart.MORNING -> Sun(262f, 136f, 50f, 200f)
    DayPart.AFTERNOON -> Sun(372f, 96f, 44f, 180f)
    DayPart.EVENING -> Sun(452f, 132f, 56f, 235f)
    DayPart.NIGHT -> Sun(404f, 96f, 42f, 150f)
}

/**
 * One line of hills, far to near. Its crest keeps within [swell] above [base];
 * [stretch] and [rough] shape it, and [left] and [right] are how much higher
 * the land stands at either side, which leaves the valley the sun sits in. It
 * sways [drift] units to either side, the nearer the further.
 */
private class Ridge(
    val base: Float,
    val swell: Float,
    val stretch: Float,
    val rough: Float,
    val left: Float,
    val right: Float,
    val drift: Float,
    val seeds: IntArray,
)

private val Ridges = listOf(
    Ridge(163.4f, 46f, 0.0052f, 0.42f, 4f, 10f, 3f, intArrayOf(2458324, 912976, 2840776, 1447465, 2265277)),
    Ridge(182.8f, 46f, 0.0068f, 0.44f, 12f, 16f, 6f, intArrayOf(211844, 1609157, 604882, 530968, 2073269)),
    Ridge(203.0f, 40f, 0.0085f, 0.44f, 26f, 26f, 11f, intArrayOf(2969022, 1528756, 1733602, 1927862, 1778709)),
    Ridge(219.5f, 36f, 0.0105f, 0.42f, 46f, 40f, 17f, intArrayOf(2989880, 2685462, 916074, 629892, 474152)),
    Ridge(241.9f, 30f, 0.0125f, 0.36f, 76f, 54f, 25f, intArrayOf(648668, 982129, 2347505, 1253387, 2208992)),
)

/** The lines of hills there are. */
val HOME_RIDGES: Int = Ridges.size

/** How far the hills are drawn past either side: more than any of them sways. */
private const val MARGIN = 48f

/** A number from 0 to 1 that is always the same for the same [index]. */
private fun scatter(index: Int): Float {
    var h = index * 374761393 + 668265263
    h = (h xor (h ushr 13)) * 1274126177
    h = h xor (h ushr 16)
    return (h and 0xFFFF) / 65535f
}

private fun roll(x: Float, seed: Int): Float {
    val whole = floor(x)
    val part = x - whole
    val ease = part * part * (3f - 2f * part)
    val i = whole.toInt() + seed
    return scatter(i) * (1f - ease) + scatter(i + 1) * ease
}

/** How far down the board the crest of ridge [index] is at [x], on a board [width] wide, all in units. */
fun homeRidgeLine(index: Int, x: Float, width: Float): Float {
    val ridge = Ridges[index]
    var height = 0f
    var share = 1f
    var stretch = ridge.stretch
    for (seed in ridge.seeds) {
        height += share * (1f - abs(2f * roll(x * stretch, seed) - 1f))
        share *= ridge.rough
        stretch *= 2.07f
    }
    val at = x * PHONE / width
    val sides = ridge.left * exp(-((at - 30f) / 150f).pow(2)) + ridge.right * exp(-((at - 730f) / 120f).pow(2))
    return ridge.base - ridge.swell * height / 1.94f - sides
}

/** From 0 to 1 and back, easing at both ends, [period] seconds each way. */
private fun swing(seconds: Float, period: Float, start: Float = 0f): Float =
    0.5f - 0.5f * cos(PI.toFloat() * (seconds / period + start))

/** Between two colours channel by channel: Compose's own lerp goes by eye, and comes out darker. */
private fun mix(from: Color, to: Color, t: Float): Color = Color(
    red = from.red + (to.red - from.red) * t,
    green = from.green + (to.green - from.green) * t,
    blue = from.blue + (to.blue - from.blue) * t,
)

private val Density.unit: Float get() = UNIT.toPx()

/** A piece [width] by [height] units, its middle at [x] of the way across the page and [y] units down the board. */
private fun Modifier.onBoard(x: Float, y: Float, width: Float, height: Float): Modifier =
    layout { measurable, constraints ->
        val piece = measurable.measure(
            Constraints.fixed((width * unit).roundToInt(), (height * unit).roundToInt()),
        )
        layout(constraints.maxWidth, constraints.maxHeight) {
            piece.place(
                (x * constraints.maxWidth - piece.width / 2f).roundToInt(),
                (constraints.maxHeight - (BOARD - y) * unit - piece.height / 2f).roundToInt(),
            )
        }
    }

/** A band right across the page and [MARGIN] past it, from [top] to [bottom] units down the board. */
private fun Modifier.acrossBoard(top: Float, bottom: Float): Modifier = layout { measurable, constraints ->
    val margin = (MARGIN * unit).roundToInt()
    val band = measurable.measure(
        Constraints.fixed(constraints.maxWidth + 2 * margin, ((bottom - top) * unit).roundToInt()),
    )
    layout(constraints.maxWidth, constraints.maxHeight) {
        band.place(-margin, (constraints.maxHeight - (BOARD - top) * unit).roundToInt())
    }
}

/** The sky last shown, so its sun rises once and not each time Home is come back to. */
private var risen: DayPart? = null

/**
 * What stands behind the top of Home: hills under the sky of the hour, with a
 * record for a sun. The record turns while a song plays; the clouds, the mist,
 * the birds and the stars are always gently on the move.
 *
 * It dissolves into whatever it is drawn over, so it has no edge of its own.
 * Give it the page's width, and [HOME_SCENE_HEIGHT] or more.
 *
 * Each piece is a layer that is moved rather than drawn again, so a frame is
 * cheap enough to go on for as long as Home is open.
 *
 * @param sunAt where across the page the record stands, 0 to 1, for a page
 *   with something in the way of its usual place.
 */
@Composable
fun HomeScene(
    isPlaying: Boolean,
    dark: Boolean,
    modifier: Modifier = Modifier,
    sunAt: Float? = null,
) {
    val reduced by PlayerSettings.reduceAnimation.collectAsStateWithLifecycle()
    val drift = rememberMotionSeconds(rememberArtMotion())
    val spin = rememberMotionSeconds(rememberBrandMotion(isPlaying))
    // The valley opens toward the trailing side, where the account photo is.
    val mirrored = LocalLayoutDirection.current == LayoutDirection.Rtl
    Box(
        modifier
            .graphicsLayer {
                compositingStrategy = CompositingStrategy.Offscreen
                scaleX = if (mirrored) -1f else 1f
            }
            .drawWithCache {
                val fade = Brush.verticalGradient(
                    *FADE.map { (at, alpha) -> at to Color.Black.copy(alpha = alpha) }.toTypedArray(),
                    startY = size.height - BOARD * unit,
                    endY = size.height,
                )
                onDrawWithContent {
                    drawContent()
                    drawRect(fade, blendMode = BlendMode.DstIn)
                }
            },
    ) {
        Crossfade(rememberDayPart(), animationSpec = tween(1400), label = "homeScene") { part ->
            Box(Modifier.fillMaxSize()) {
                val colors = palette(part, dark)
                val sun = sun(part)
                val sunX = sunAt ?: (sun.x / PHONE)
                Sky(colors)
                if (part == DayPart.NIGHT) NightSky(sun, sunX, colors, dark, drift)
                Record(part, sun, sunX, colors, rises = !reduced, drift, spin)
                Clouds(part, dark, drift)
                Ridges.indices.forEach { index ->
                    Hills(index, sunX, colors, dark, drift)
                    if (index in 1..3) Mist(index, colors, dark, drift)
                }
                if (part != DayPart.NIGHT) Birds(part, dark, drift)
            }
        }
    }
}

@Composable
private fun Sky(colors: Palette) {
    Spacer(
        Modifier.fillMaxSize().drawWithCache {
            val top = size.height - BOARD * unit
            val sky = Brush.verticalGradient(
                0f to colors.sky[0], 0.4f to colors.sky[1], 0.72f to colors.sky[2], 1f to colors.sky[3],
                startY = top,
                endY = top + 200f * unit,
            )
            onDrawBehind { drawRect(sky) }
        },
    )
}

/** An oval of light, [rx] by [ry] and densest at [middle], all in px. */
private class Haze(val middle: Offset, val rx: Float, val ry: Float, color: Color, alpha: Float) {
    private val brush = Brush.radialGradient(
        listOf(color.copy(alpha = alpha), color.copy(alpha = 0f)),
        center = middle,
        radius = rx,
    )

    fun draw(scope: DrawScope) = with(scope) {
        withTransform({ scale(1f, ry / rx, middle) }) { drawCircle(brush, rx, middle) }
    }
}

private fun mistDensity(dark: Boolean) = if (dark) 0.5f else 0.95f

/** A star: its place and size in px, how bright it gets, and which beat it twinkles to. */
private class Star(val at: Offset, val radius: Float, val light: Float, val beat: Int)

private val TWINKLES = floatArrayOf(3.2f, 2.3f, 4.1f, 2.8f, 5f)

/** The four larger stars, drawn with points. */
private val SPARKLES = listOf(226f to 92f, 520f to 58f, 300f to 128f, 120f to 112f)

/** Seconds from one shooting star to the next, and the part of them it is seen in. */
private const val SHOOTING_EVERY = 9f
private const val SHOOTING_FROM = 0.62f
private const val SHOOTING_TO = 0.82f

@Composable
private fun NightSky(sun: Sun, sunX: Float, colors: Palette, dark: Boolean, drift: FloatState) {
    Spacer(
        Modifier.fillMaxSize().drawWithCache {
            val u = unit
            val top = size.height - BOARD * u
            val wide = size.width / (PHONE * u)
            fun place(x: Float, y: Float) = Offset(x * wide * u, top + y * u)
            val lights = listOf(
                Haze(place(230f, 70f), 330f * wide * u, 46f * u, colors.mist, mistDensity(dark) * 0.34f),
                Haze(place(560f, 30f), 300f * wide * u, 50f * u, colors.mist, mistDensity(dark) * 0.3f),
            )
            val moon = Offset(sunX * size.width, top + sun.y * u)
            val sky = top + 158f * u
            val stars = List((95 * wide).roundToInt()) { i ->
                Star(
                    at = Offset(scatter(i * 5) * size.width, scatter(i * 5 + 1) * sky),
                    radius = (0.8f + 1.6f * scatter(i * 5 + 2).pow(3)) * u,
                    light = 0.4f + 0.6f * scatter(i * 5 + 3),
                    beat = i % TWINKLES.size,
                )
            }.filter { hypot(it.at.x - moon.x, it.at.y - moon.y) > (sun.radius + 14f) * u }
            val point = 9f * u
            val sparkle = Path().apply {
                moveTo(0f, -point)
                quadraticTo(0f, 0f, point, 0f)
                quadraticTo(0f, 0f, 0f, point)
                quadraticTo(0f, 0f, -point, 0f)
                quadraticTo(0f, 0f, 0f, -point)
                close()
            }
            val sparkles = SPARKLES.map { (x, y) -> place(x, y) }
            val tail = place(176f, 62f)
            val head = tail + Offset(86f * u, 26f * u)
            val streak = Brush.linearGradient(listOf(Color.White.copy(alpha = 0f), Color.White), tail, head)
            onDrawBehind {
                val t = drift.floatValue
                fun twinkle(beat: Int) = 0.15f + 0.85f * swing(t, TWINKLES[beat], beat * 0.43f)
                translate(left = (swing(t, 15f, 0.5f) * 150f - 75f) * u) { lights.forEach { it.draw(this) } }
                stars.forEach { drawCircle(Color.White, it.radius, it.at, alpha = it.light * twinkle(it.beat)) }
                sparkles.forEachIndexed { i, at ->
                    translate(at.x, at.y) { drawPath(sparkle, Color.White, alpha = twinkle(i)) }
                }
                val turn = t / SHOOTING_EVERY
                val flight = (turn - floor(turn) - SHOOTING_FROM) / (SHOOTING_TO - SHOOTING_FROM)
                if (flight in 0f..1f) {
                    val gone = flight * flight
                    translate((-170f + 420f * gone) * u, (-52f + 128f * gone) * u) {
                        drawLine(
                            streak, tail, head,
                            strokeWidth = 2.8f * u,
                            cap = StrokeCap.Round,
                            alpha = (minOf(flight, 1f - flight) * 4f).coerceAtMost(1f),
                        )
                    }
                }
            }
        },
    )
}

/** How far below its place the record starts out, and how long it takes to rise. */
private const val RISE = 70f
private const val RISE_MS = 2400

/** One turn of the record. */
private const val TURN_SECONDS = 9f

@Composable
private fun Record(
    part: DayPart,
    sun: Sun,
    sunX: Float,
    colors: Palette,
    rises: Boolean,
    drift: FloatState,
    spin: FloatState,
) {
    val rise = remember { Animatable(if (risen == part || !rises) 1f else 0f) }
    LaunchedEffect(Unit) {
        risen = part
        rise.animateTo(1f, tween(RISE_MS, easing = CubicBezierEasing(0.2f, 0.8f, 0.2f, 1f)))
    }
    Box(Modifier.fillMaxSize().graphicsLayer { translationY = (1f - rise.value) * RISE * unit }) {
        Spacer(
            Modifier
                .onBoard(sunX, sun.y, sun.reach * 2, sun.reach * 2)
                .graphicsLayer {
                    compositingStrategy = CompositingStrategy.ModulateAlpha
                    alpha = 0.72f + 0.28f * swing(drift.floatValue, 5f, 1f)
                }
                .drawWithCache {
                    val glow = Brush.radialGradient(
                        0f to colors.glow.copy(alpha = 0.9f),
                        0.3f to colors.glow.copy(alpha = 0.42f),
                        1f to colors.glow.copy(alpha = 0f),
                    )
                    onDrawBehind { drawCircle(glow) }
                },
        )
        Spacer(
            Modifier
                .onBoard(sunX, sun.y, sun.radius * 2 + 2f, sun.radius * 2 + 2f)
                .graphicsLayer {
                    compositingStrategy = CompositingStrategy.Offscreen
                    rotationZ = spin.floatValue / TURN_SECONDS * 360f % 360f
                }
                .drawWithCache {
                    val u = unit
                    val r = sun.radius * u
                    val label = r * 0.34f
                    val shine = Size(r * 2f, r * 2f)
                    onDrawBehind {
                        drawCircle(colors.face, r)
                        var groove = r - 5f * u
                        while (groove > r * 0.42f) {
                            drawCircle(colors.groove, groove, alpha = 0.55f, style = Stroke(1.1f * u))
                            groove -= 4.6f * u
                        }
                        val corner = Offset(center.x - r, center.y - r)
                        // Two glints, without which a turning record looks still.
                        drawArc(Color.White, -69.9f, 18.7f, true, corner, shine, alpha = 0.55f)
                        drawArc(Color.White, 110.1f, 18.7f, true, corner, shine, alpha = 0.55f)
                        drawCircle(colors.label, label)
                        drawArc(
                            Color.Black, 0f, 180f, true,
                            Offset(center.x - label, center.y - label), Size(label * 2f, label * 2f),
                            alpha = 0.1f,
                        )
                        drawCircle(colors.hole, r * 0.06f)
                    }
                },
        )
    }
}

/** A cloud: its left end, its height and width, how solid it is, and how it drifts. */
private class Cloud(val x: Float, val y: Float, val width: Float, val light: Float, val period: Float, val start: Float)

private fun clouds(part: DayPart): List<Cloud> = when (part) {
    DayPart.MORNING -> listOf(
        Cloud(388f, 86f, 128f, 0.58f, 26f, 0.4f),
        Cloud(150f, 74f, 70f, 0.5f, 34f, 1.4f),
        Cloud(500f, 126f, 80f, 0.52f, 21f, 0.5f),
    )
    DayPart.AFTERNOON -> listOf(
        Cloud(176f, 98f, 104f, 0.9f, 26f, 0.4f),
        Cloud(474f, 54f, 76f, 0.8f, 34f, 1.4f),
        Cloud(446f, 124f, 118f, 0.7f, 21f, 0.5f),
    )
    DayPart.EVENING -> listOf(
        Cloud(170f, 88f, 120f, 0.34f, 26f, 0.4f),
        Cloud(508f, 84f, 84f, 0.4f, 34f, 1.4f),
        Cloud(300f, 62f, 90f, 0.28f, 21f, 0.5f),
    )
    DayPart.NIGHT -> emptyList()
}

@Composable
private fun Clouds(part: DayPart, dark: Boolean, drift: FloatState) {
    clouds(part).forEach { cloud ->
        val w = cloud.width
        Spacer(
            Modifier
                .onBoard((cloud.x + w * 0.43f) / PHONE, cloud.y + 4f, w * 1.14f, 30f)
                .graphicsLayer {
                    translationX = (-46f + 110f * swing(drift.floatValue, cloud.period, cloud.start)) * unit
                }
                .drawWithCache {
                    val u = unit
                    val shape = Path().apply {
                        fun puff(x: Float, y: Float, width: Float, height: Float) = addRoundRect(
                            RoundRect(
                                Rect(Offset(x * u, y * u), Size(width * u, height * u)),
                                CornerRadius(height * u / 2f),
                            ),
                        )
                        puff(w * 0.14f, 11f, w, 14f)
                        puff(w * 0.34f, 0f, w * 0.46f, 20f)
                        puff(0f, 21f, w * 0.62f, 9f)
                    }
                    val light = (cloud.light * if (dark) 1f else 1.25f).coerceAtMost(1f)
                    onDrawBehind { drawPath(shape, Color.White, alpha = light) }
                },
        )
    }
}

@Composable
private fun Hills(index: Int, sunX: Float, colors: Palette, dark: Boolean, drift: FloatState) {
    val ridge = Ridges[index]
    val nearest = index == Ridges.lastIndex
    val far = index / (Ridges.size - 1f)
    // No taller than is seen: the next line of hills covers the rest.
    val top = ridge.base - ridge.swell - max(ridge.left, ridge.right) - if (nearest) 34f else 2f
    val bottom = if (nearest) BOARD else Ridges[index + 1].base + 4f
    Spacer(
        Modifier
            .acrossBoard(top, bottom)
            .graphicsLayer {
                // Kept as a picture, so that swaying it is not drawing it again.
                compositingStrategy = CompositingStrategy.Offscreen
                translationX = sin(PI.toFloat() * drift.floatValue / 18f) * ridge.drift * unit
            }
            .drawWithCache {
                val u = unit
                val width = size.width / u - 2 * MARGIN
                fun place(x: Float, y: Float) = Offset((x + MARGIN) * u, (y - top) * u)
                val crest = Path()
                var x = -MARGIN
                while (x <= width + MARGIN + 4f) {
                    val at = place(x, homeRidgeLine(index, x, width))
                    if (x == -MARGIN) crest.moveTo(at.x, at.y) else crest.lineTo(at.x, at.y)
                    x += 4f
                }
                val land = Path().apply {
                    addPath(crest)
                    lineTo(size.width + 4f * u, size.height)
                    lineTo(0f, size.height)
                    close()
                }
                val color = mix(colors.far, colors.near, far.pow(0.9f))
                val misted = mix(color, colors.mist, if (dark) 0.5f * (1f - far) + 0.05f else 0.72f - 0.07f * index)
                val ground = Brush.verticalGradient(
                    listOf(color, misted),
                    startY = (ridge.base - 60f - top) * u,
                    endY = (ridge.base + 18f + index * 8f - top) * u,
                )
                val sunlit = Brush.radialGradient(
                    listOf(colors.face.copy(alpha = 0.8f), colors.face.copy(alpha = 0f)),
                    center = place(sunX * width, 170f),
                    radius = 250f * width / PHONE * u,
                )
                val trees = Path()
                if (nearest) {
                    fun plant(from: Float, to: Float, step: Float) {
                        var at = from
                        while (at < to) {
                            val seed = (at * 7f).toInt()
                            val foot = at + 8f * scatter(seed) - 4f
                            val stand = place(foot, homeRidgeLine(index, foot, width) + 4f)
                            trees.pine(stand, (17f + 16f * scatter(seed + 1)) * u, u)
                            at += step
                        }
                    }
                    plant(width * 0.208f, width * 0.375f, 12f)
                    plant(width * 0.75f, width + MARGIN, 13f)
                }
                val wood = if (dark) colors.near else mix(colors.near, Color(0xFF3A2A6A), 0.16f)
                onDrawBehind {
                    drawPath(land, ground)
                    if (nearest) {
                        drawPath(trees, wood)
                    } else {
                        drawPath(crest, sunlit, alpha = 0.9f - 0.18f * index, style = Stroke(2f * u))
                    }
                }
            },
    )
}

/** A pine [height] tall standing at [foot]: four tiers and a trunk. */
private fun Path.pine(foot: Offset, height: Float, unit: Float) {
    for (tier in 0..3) {
        val half = height * (0.13f + 0.075f * tier)
        val tip = foot.y - height + tier * height * 0.2f
        moveTo(foot.x, tip)
        lineTo(foot.x + half, tip + height * 0.33f)
        lineTo(foot.x - half, tip + height * 0.33f)
        close()
    }
    addRect(Rect(Offset(foot.x - 1.3f * unit, foot.y - height * 0.15f), Size(2.6f * unit, height * 0.2f)))
}

@Composable
private fun Mist(index: Int, colors: Palette, dark: Boolean, drift: FloatState) {
    val period = when (index) {
        1 -> 13f
        2 -> 17f
        else -> 11f
    }
    Spacer(
        Modifier
            .fillMaxSize()
            .graphicsLayer {
                val along = swing(drift.floatValue, period, if (index == 2) 1.5f else 0.5f)
                compositingStrategy = CompositingStrategy.ModulateAlpha
                translationX = (-70f + 150f * along) * unit
                alpha = 0.55f + 0.45f * along
            }
            .drawWithCache {
                val u = unit
                val wide = size.width / (PHONE * u)
                val level = size.height - (BOARD - Ridges[index].base) * u
                val banks = listOf(
                    Haze(
                        Offset((230f + 90f * index) * wide * u, level + 6f * u),
                        250f * wide * u, (15f + 3f * index) * u, colors.mist, mistDensity(dark) * 0.8f,
                    ),
                    Haze(
                        Offset((600f - 120f * index) * wide * u, level + 12f * u),
                        200f * wide * u, (13f + 2f * index) * u, colors.mist, mistDensity(dark) * 0.7f,
                    ),
                )
                onDrawBehind { banks.forEach { it.draw(this) } }
            },
    )
}

/** A bird's place beside the first one, its size, and the seconds of one wingbeat. */
private class Bird(val x: Float, val y: Float, val size: Float, val beat: Float)

private val Flock = listOf(Bird(0f, 0f, 1f, 0.62f), Bird(26f, -9f, 0.8f, 0.5f), Bird(44f, 6f, 0.65f, 0.55f))

/** Seconds the birds take to cross the page. */
private const val CROSSING = 24f

@Composable
private fun Birds(part: DayPart, dark: Boolean, drift: FloatState) {
    val (x, y, color) = when (part) {
        DayPart.MORNING -> Triple(430f, 62f, Color(0xFF5A3A68))
        DayPart.EVENING -> Triple(330f, 72f, Color(0xFF3A1550))
        else -> Triple(250f, 62f, Color(0xFF1D5B86))
    }
    Spacer(
        Modifier.fillMaxSize().drawWithCache {
            val u = unit
            val wide = size.width / (PHONE * u)
            val from = Offset(x * wide * u, size.height - (BOARD - y) * u)
            val birds = Flock.map { bird ->
                val z = bird.size * u
                Path().apply {
                    moveTo(-11f * z, -3f * z)
                    quadraticTo(-5f * z, -8f * z, 0f, 0f)
                    quadraticTo(5f * z, -8f * z, 11f * z, -3f * z)
                } to Stroke((2.4f * bird.size + 0.5f) * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
            }
            onDrawBehind {
                val t = drift.floatValue
                val turn = t / CROSSING + 0.472f // In the middle of the sky while nothing moves.
                val along = turn - floor(turn)
                val left = from.x + (-420f + 890f * along) * wide * u
                val top = from.y + (34f - 60f * along) * u
                Flock.forEachIndexed { i, bird ->
                    val (wings, stroke) = birds[i]
                    withTransform({
                        translate(left + bird.x * u, top + bird.y * u)
                        scale(1f, 1f - 1.35f * swing(t, bird.beat), Offset.Zero)
                    }) {
                        drawPath(wings, color, alpha = if (dark) 1f else 0.8f, style = stroke)
                    }
                }
            }
        },
    )
}
