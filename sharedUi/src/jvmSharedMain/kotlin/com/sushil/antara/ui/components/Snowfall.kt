package com.sushil.antara.ui.components

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.CacheDrawScope
import androidx.compose.ui.draw.DrawResult
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/** [block] painted once into a bitmap of [size], or null for an empty size. */
private fun CacheDrawScope.rasterize(size: Size, block: DrawScope.() -> Unit): ImageBitmap? {
    val w = ceil(size.width).toInt()
    val h = ceil(size.height).toInt()
    if (w <= 0 || h <= 0) return null
    val image = ImageBitmap(w, h)
    CanvasDrawScope().draw(this, layoutDirection, Canvas(image), Size(w.toFloat(), h.toFloat()), block)
    return image
}

/** How long one flurry lasts, its last [SNOW_FADE] seconds fading out. */
private const val SNOW_SECONDS = 9f
private const val SNOW_FADE = 1.4f
private const val FLAKES = 72
/** The sprites' side, in px: big enough for the largest flake on a dense screen. */
private const val SPRITE_PX = 64

/**
 * A flurry of snow over [modifier]'s bounds, started each time [burst] changes
 * to a new non-zero value; zero is no snow.
 *
 * Built to sit over a page while a song is starting: nothing here recomposes
 * per frame. The clock is a float state read only in the draw phase, so a frame
 * is one redraw of this layer — FLAKES bitmap blits from two sprites painted
 * once, no allocation. When the flurry ends the layer leaves composition, and
 * touches pass straight through it while it runs.
 *
 * Given [confetti] colours, what falls is slips of paper in those instead.
 */
@Composable
fun Snowfall(burst: Int, modifier: Modifier = Modifier, confetti: List<Color> = emptyList()) {
    // Seconds into the flurry, or -1 when there is none.
    val clock = remember { mutableFloatStateOf(-1f) }
    LaunchedEffect(burst) {
        if (burst == 0) return@LaunchedEffect
        val start = withFrameNanos { it }
        do {
            val t = (withFrameNanos { it } - start) / 1_000_000_000f
            clock.floatValue = t
        } while (t < SNOW_SECONDS)
        clock.floatValue = -1f
    }
    val snowing by remember { derivedStateOf { clock.floatValue >= 0f } }
    if (!snowing) return
    val flakes = remember(burst) { Flakes(Random(burst)) }
    Spacer(
        modifier
            .fillMaxSize()
            .drawWithCache {
                if (confetti.isEmpty()) snow(flakes) { clock.floatValue } else confetti(flakes, confetti) { clock.floatValue }
            },
    )
}

/** Each flake's fixed character, as parallel arrays so a frame touches no objects. */
private class Flakes(r: Random) {
    val x = FloatArray(FLAKES)
    val delay = FloatArray(FLAKES)
    val size = FloatArray(FLAKES)
    val speed = FloatArray(FLAKES)
    val sway = FloatArray(FLAKES)
    val swayRate = FloatArray(FLAKES)
    val phase = FloatArray(FLAKES)
    val spin = FloatArray(FLAKES)
    val alpha = FloatArray(FLAKES)
    val crystal = BooleanArray(FLAKES)

    init {
        for (i in 0 until FLAKES) {
            // Mostly far, small and slow; a few near, big and quick.
            val depth = r.nextFloat().pow(1.4f)
            x[i] = r.nextFloat()
            delay[i] = r.nextFloat() * 2.6f
            crystal[i] = depth > 0.4f && r.nextFloat() < 0.75f
            size[i] = if (crystal[i]) 7f + depth * 11f else 3f + depth * 6f // dp
            speed[i] = 70f + depth * 150f + r.nextFloat() * 30f // dp / s
            sway[i] = 6f + r.nextFloat() * 18f // dp
            swayRate[i] = (0.25f + r.nextFloat() * 0.45f) * 2 * PI.toFloat()
            phase[i] = r.nextFloat() * 2 * PI.toFloat()
            spin[i] = (r.nextFloat() - 0.5f) * 90f // degrees / s
            alpha[i] = 0.55f + depth * 0.45f
        }
    }
}

private fun CacheDrawScope.snow(flakes: Flakes, time: () -> Float): DrawResult {
    val spriteSize = Size(SPRITE_PX.toFloat(), SPRITE_PX.toFloat())
    val soft = rasterize(spriteSize) { softFlake() }!!
    val star = rasterize(spriteSize) { crystalFlake() }!!
    val src = IntSize(SPRITE_PX, SPRITE_PX)
    val dp = density
    return onDrawBehind {
        val t = time()
        if (t < 0f) return@onDrawBehind
        val fade = ((SNOW_SECONDS - t) / SNOW_FADE).coerceIn(0f, 1f)
        val height = size.height
        for (i in 0 until FLAKES) {
            val local = t - flakes.delay[i]
            if (local < 0f) continue
            val side = flakes.size[i] * dp
            val cy = -side + local * flakes.speed[i] * dp
            if (cy - side > height) continue
            val cx = flakes.x[i] * size.width + sin(local * flakes.swayRate[i] + flakes.phase[i]) * flakes.sway[i] * dp
            val px = side.roundToInt().coerceAtLeast(1)
            val dst = IntOffset((cx - px / 2f).roundToInt(), (cy - px / 2f).roundToInt())
            val a = flakes.alpha[i] * fade
            if (flakes.crystal[i]) {
                rotate(flakes.spin[i] * local, pivot = Offset(cx, cy)) {
                    drawImage(star, IntOffset.Zero, src, dst, IntSize(px, px), alpha = a)
                }
            } else {
                drawImage(soft, IntOffset.Zero, src, dst, IntSize(px, px), alpha = a)
            }
        }
    }
}

/** The flurry's own fall and sway, with each flake a turning slip of paper. */
private fun CacheDrawScope.confetti(flakes: Flakes, colors: List<Color>, time: () -> Float): DrawResult {
    val dp = density
    return onDrawBehind {
        val t = time()
        if (t < 0f) return@onDrawBehind
        val fade = ((SNOW_SECONDS - t) / SNOW_FADE).coerceIn(0f, 1f)
        for (i in 0 until FLAKES) {
            val local = t - flakes.delay[i]
            if (local < 0f) continue
            val w = (4f + flakes.size[i] * 0.35f) * dp
            val cy = -2 * w + local * flakes.speed[i] * 1.25f * dp
            if (cy - 2 * w > size.height) continue
            val cx = flakes.x[i] * size.width + sin(local * flakes.swayRate[i] + flakes.phase[i]) * flakes.sway[i] * dp
            // Turning over in the air: its height foreshortens and comes back.
            val h = w * 1.7f * (0.2f + 0.8f * abs(cos(local * flakes.swayRate[i] * 2.2f + flakes.phase[i])))
            rotate(flakes.spin[i] * 3 * local + i * 37f, pivot = Offset(cx, cy)) {
                drawRect(colors[i % colors.size], Offset(cx - w / 2, cy - h / 2), Size(w, h), alpha = fade)
            }
        }
    }
}

/** A distant flake: a soft round blur. */
private fun DrawScope.softFlake() {
    val c = center
    drawCircle(
        Brush.radialGradient(
            0f to Color.White,
            0.35f to Color.White.copy(alpha = 0.85f),
            1f to Color.White.copy(alpha = 0f),
            center = c,
            radius = size.minDimension / 2,
        ),
        radius = size.minDimension / 2,
        center = c,
    )
}

/** A near flake: six branched arms over a faint glow. */
private fun DrawScope.crystalFlake() {
    val c = center
    val r = size.minDimension / 2
    drawCircle(
        Brush.radialGradient(
            0f to Color.White.copy(alpha = 0.35f),
            1f to Color.White.copy(alpha = 0f),
            center = c,
            radius = r,
        ),
        radius = r,
        center = c,
    )
    val arm = r * 0.86f
    val width = r * 0.11f
    fun line(a: Float, from: Float, to: Float, ox: Float = c.x, oy: Float = c.y) {
        drawLine(
            Color.White,
            Offset(ox + cos(a) * from, oy + sin(a) * from),
            Offset(ox + cos(a) * to, oy + sin(a) * to),
            strokeWidth = width,
            cap = StrokeCap.Round,
        )
    }
    for (k in 0 until 6) {
        val a = k * PI.toFloat() / 3
        line(a, 0f, arm)
        for ((at, len) in listOf(0.48f to 0.26f, 0.72f to 0.18f)) {
            val bx = c.x + cos(a) * arm * at
            val by = c.y + sin(a) * arm * at
            line(a + PI.toFloat() / 4, 0f, r * len, bx, by)
            line(a - PI.toFloat() / 4, 0f, r * len, bx, by)
        }
    }
}
