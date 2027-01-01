package com.sushil.antara.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.FloatState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sushil.antara.ui.player.PlayerSettings
import com.sushil.antara.ui.screens.LocalArtworkMotion
import com.sushil.antara.ui.screens.LocalArtworkScrolling
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.sin
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first

/** The brand's five stripes, warm to cool: the wave's run of colour, and the cassette's label. */
internal val AntaraStripes = listOf(
    Color(0xFFFF9F1C),
    Color(0xFFFF6A3D),
    Color(0xFFFF2D78),
    Color(0xFFB52FC0),
    Color(0xFF7B2FF7),
)

/** The stripes as one continuous run, at [t] from 0 to 1. */
internal fun stripeColor(t: Float): Color {
    val at = t.coerceIn(0f, 1f) * (AntaraStripes.size - 1)
    val i = at.toInt().coerceAtMost(AntaraStripes.size - 2)
    return lerp(AntaraStripes[i], AntaraStripes[i + 1], at - i)
}

/** A bar's width, and from one bar to the next. */
private val BAR = 4.5.dp
private val STEP = 8.25.dp

/** A bar at rest, and how much a full one adds to it. */
private val BAR_MIN = 6.dp
private val BAR_SWING = 55.dp

/** Too few bars to read as a wave: none are drawn in less room than this. */
private val MIN_SPAN = 72.dp

/** How much of its full height the wave keeps while nothing plays. */
private const val RESTING = 0.16f

/** How many bars fit in [span], both in px. */
fun soundWaveBars(span: Float, step: Float): Int =
    if (span <= 0f || step <= 0f) 0 else floor(span / step).toInt() + 1

/**
 * How tall bar [index] of [count] stands, 0 to 1, [seconds] into the motion:
 * nothing at either end, fullest in the middle, each bar on its own beat.
 */
fun soundWaveLevel(index: Int, count: Int, seconds: Float): Float {
    if (count < 2) return 0f
    val swell = sin(PI.toFloat() * index / (count - 1)).coerceAtLeast(0f)
    val beat = index * 1.15f + 0.4f + seconds * 2.3f + 0.9f * sin(index * 0.7f + seconds * 1.7f) - 0.9f * sin(index * 0.7f)
    return swell * (0.3f + 0.7f * abs(sin(beat)))
}

/**
 * Seconds of motion so far, counting only while [running] and while nothing is
 * being scrolled. Read it in the draw phase: a frame is then one redraw, and
 * nothing recomposes.
 */
@Composable
internal fun rememberMotionSeconds(running: Boolean): FloatState {
    val seconds = remember { mutableFloatStateOf(0f) }
    val scrolling = LocalArtworkScrolling.current
    LaunchedEffect(running, scrolling) {
        if (!running) return@LaunchedEffect
        var last = Long.MIN_VALUE
        while (true) {
            if (scrolling()) {
                snapshotFlow { scrolling() }.first { !it }
                last = Long.MIN_VALUE
            }
            withFrameNanos { now ->
                if (last != Long.MIN_VALUE) seconds.floatValue += (now - last) / 1_000_000_000f
                last = now
            }
            delay(MOTION_FRAME_GAP_MS)
        }
    }
    return seconds
}

/** Whether the brand's own art may move: a song is playing, the page is in view, and motion is wanted. */
@Composable
internal fun rememberBrandMotion(isPlaying: Boolean): Boolean {
    val reduced by PlayerSettings.reduceAnimation.collectAsStateWithLifecycle()
    return isPlaying && LocalArtworkMotion.current && !reduced
}

/**
 * The logo's own little sound wave, carried on across the top of Home to the
 * account photo. It dances while a song plays and settles into a low line when
 * none does.
 *
 * It draws outside its bounds: it starts level with the mark it stands beside,
 * and ends [endRise] above its own top, where the photo's centre is.
 *
 * @param endInset how far short of its trailing edge the wave stops, in px.
 *   Asked while drawing, so the wave follows the top bar's buttons as they
 *   come and go without anything being laid out again.
 */
@Composable
internal fun SoundWave(
    isPlaying: Boolean,
    endRise: Dp,
    endInset: () -> Float,
    modifier: Modifier = Modifier,
) {
    val reduced by PlayerSettings.reduceAnimation.collectAsStateWithLifecycle()
    val seconds = rememberMotionSeconds(rememberBrandMotion(isPlaying))
    val swell = animateFloatAsState(
        targetValue = if (isPlaying) 1f else RESTING,
        animationSpec = if (reduced) snap() else spring(dampingRatio = 0.7f, stiffness = 120f),
        label = "soundWave",
    )
    Spacer(
        modifier.drawBehind {
            val bar = BAR.toPx()
            val span = size.width - endInset() - bar
            if (span < MIN_SPAN.toPx()) return@drawBehind
            val count = soundWaveBars(span, STEP.toPx())
            val step = span / (count - 1)
            val from = size.height / 2f
            val to = -endRise.toPx()
            val low = BAR_MIN.toPx()
            val swing = BAR_SWING.toPx() * swell.value
            val t = seconds.floatValue
            val corner = CornerRadius(bar / 2f)
            val mirrored = layoutDirection == LayoutDirection.Rtl
            for (i in 0 until count) {
                val u = i / (count - 1f)
                val middle = from + (to - from) * (u * u * (3f - 2f * u))
                val height = low + swing * soundWaveLevel(i, count, t)
                val x = i * step
                drawRoundRect(
                    color = stripeColor(u),
                    topLeft = Offset(if (mirrored) size.width - x - bar else x, middle - height / 2f),
                    size = Size(bar, height),
                    cornerRadius = corner,
                )
            }
        },
    )
}
