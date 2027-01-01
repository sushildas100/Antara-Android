package com.sushil.antara.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sushil.antara.sharedui.resources.Res
import com.sushil.antara.sharedui.resources.cassette_dark
import com.sushil.antara.sharedui.resources.cassette_light
import org.jetbrains.compose.resources.painterResource

// The ending is drawn on a board BOARD_W units wide, scaled to the room it gets.
private const val BOARD_W = 720f
private const val BOARD_H = 760f

/** Where the cassette's own 640 x 404 drawing sits on the board, and how it leans. */
private const val TAPE_X = 66f
private const val TAPE_Y = 286f
private const val TAPE_SCALE = 0.92f
private const val TAPE_LEAN = 5f

/** The cassette picture's margin around that drawing, which holds its shadow. */
private const val ART_X = -60f
private const val ART_Y = -40f
private const val ART_W = 760f
private const val ART_H = 540f

/** Far past any screen's edge, for the tape to run out of sight. */
private const val OFF_SCREEN = 4000f

/** The line Home ends on. The brand's own, so it is not translated. */
private val WORDS = listOf("Every song has", "its Antara")

/**
 * What Home's scroll ends on, once there is nothing more to load: a cassette
 * with its tape run out across the page. The reels turn while a song plays.
 */
@Composable
internal fun HomeEnding(isPlaying: Boolean, modifier: Modifier = Modifier) {
    val page = MaterialTheme.colorScheme.background
    val dark = page.luminance() < 0.5f
    val cassette = painterResource(if (dark) Res.drawable.cassette_dark else Res.drawable.cassette_light)
    val seconds = rememberMotionSeconds(rememberBrandMotion(isPlaying))
    val measurer = rememberTextMeasurer()
    val family = MaterialTheme.typography.displayLarge.fontFamily
    // Measured at the board's own scale, so the words keep their place beside
    // the cassette whatever the system's font size is.
    val words = remember(measurer, family) {
        val style = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 98.sp,
            letterSpacing = (-4).sp,
        )
        WORDS.map { measurer.measure(it, style, softWrap = false, density = Density(1f, 1f)) }
    }
    val ribbon = remember { tapePath() }
    val heart = remember { heartPath() }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .semantics { contentDescription = "Every song has its Antara. By Sushil Kumar Das" },
        contentAlignment = Alignment.TopCenter,
    ) {
        Spacer(
            Modifier
                .widthIn(max = 440.dp)
                .fillMaxWidth()
                .aspectRatio(BOARD_W / BOARD_H)
                .drawWithCache {
                    val unit = size.width / BOARD_W
                    val ink = if (dark) Color.White else Color(0xFF1B1030)
                    // Mixed into the page rather than see-through: the letters
                    // are set close enough to touch, and would show double there.
                    val inkTop = ink.copy(alpha = if (dark) 0.30f else 0.26f).compositeOver(page)
                    val inkBottom = ink.copy(alpha = if (dark) 0.13f else 0.12f).compositeOver(page)
                    val glow = if (dark) 0.85f else 0.5f
                    onDrawBehind {
                        scale(unit, unit, pivot = Offset.Zero) {
                            glow(Color(0xFFFF9F1C), 0.30f * glow, 160f, 560f, 300f, 260f)
                            glow(Color(0xFFFF2D78), 0.42f * glow, 380f, 540f, 390f, 310f)
                            glow(Color(0xFF7B2FF7), 0.45f * glow, 610f, 460f, 330f, 330f)
                            words.forEachIndexed { line, text ->
                                drawText(
                                    textLayoutResult = text,
                                    brush = Brush.verticalGradient(
                                        listOf(inkTop, inkBottom),
                                        startY = text.firstBaseline - 72f,
                                        endY = text.firstBaseline + 20f,
                                    ),
                                    topLeft = Offset(30f, 100f + line * 98f - text.firstBaseline),
                                )
                            }
                            translate(30f + words.last().size.width + 46f, 167f) {
                                drawPath(heart, HEART_BRUSH)
                            }
                            tape(ribbon)
                            withTransform({
                                translate(TAPE_X, TAPE_Y)
                                rotate(TAPE_LEAN, pivot = Offset(320f, 202f))
                                scale(TAPE_SCALE, TAPE_SCALE, pivot = Offset.Zero)
                            }) {
                                translate(ART_X, ART_Y) {
                                    with(cassette) { draw(Size(ART_W, ART_H)) }
                                }
                                // The fuller reel turns the slower, as on a real one.
                                val turn = seconds.floatValue * 360f
                                hub(206f, 10f - (turn * 0.20f) % 360f)
                                hub(434f, 35f - (turn * 0.28f) % 360f)
                            }
                        }
                    }
                },
        )
    }
}

private val HEART_BRUSH = Brush.linearGradient(
    listOf(Color(0xFFFF9F1C), Color(0xFFFF2D78), Color(0xFF7B2FF7)),
    start = Offset(-30f, -28f),
    end = Offset(30f, 30f),
)

/** A soft light [rx] by [ry] across, fading out to nothing at its edge. */
private fun DrawScope.glow(color: Color, alpha: Float, cx: Float, cy: Float, rx: Float, ry: Float) {
    scale(1f, ry / rx, pivot = Offset(cx, cy)) {
        drawCircle(
            brush = Brush.radialGradient(
                listOf(color.copy(alpha = alpha), color.copy(alpha = 0f)),
                center = Offset(cx, cy),
                radius = rx,
            ),
            radius = rx,
            center = Offset(cx, cy),
        )
    }
}

/** The run of brown tape: its shadow, itself, and the light along it. */
private fun DrawScope.tape(path: Path) {
    translate(0f, 8f) { drawPath(path, Color.Black.copy(alpha = 0.22f), style = Stroke(26f)) }
    drawPath(path, Color(0xFF3A241E), style = Stroke(22f))
    translate(0f, -6f) { drawPath(path, Color(0xFF9A6A55).copy(alpha = 0.8f), style = Stroke(3f)) }
}

private val HUB_WHITE = Color(0xFFF4F2F7)

/** One reel's hub at [x] in the cassette's window, turned to [angle] degrees. */
private fun DrawScope.hub(x: Float, angle: Float) {
    val center = Offset(x, 180f)
    drawCircle(Color.Black.copy(alpha = 0.45f), 47f, center)
    drawCircle(HUB_WHITE, 42f, center)
    drawCircle(Color(0xFFB9B4C6), 41f, center, style = Stroke(2f))
    drawCircle(Color(0xFF101014), 26f, center)
    for (tooth in 0 until 6) {
        rotate(angle + tooth * 60f, pivot = center) {
            drawRoundRect(HUB_WHITE, Offset(x - 4f, 180f - 28.6f), Size(8f, 12.6f), CornerRadius(2f))
        }
    }
}

/** The tape pulled out of the cassette: off to the leading side, and a loop off to the other. */
private fun tapePath() = Path().apply {
    moveTo(238f, 642f)
    cubicTo(214f, 726f, 40f, 720f, -30f, 660f)
    cubicTo(-88f, 610f, -180f, 604f, -260f, 604f)
    lineTo(-OFF_SCREEN, 604f)
    moveTo(444f, 626f)
    cubicTo(470f, 730f, 560f, 756f, 612f, 680f)
    cubicTo(664f, 600f, 560f, 540f, 560f, 620f)
    cubicTo(560f, 680f, 660f, 700f, 760f, 620f)
    cubicTo(820f, 572f, 900f, 560f, 980f, 560f)
    lineTo(OFF_SCREEN, 560f)
}

/** A heart about 60 units wide around the origin. */
private fun heartPath() = Path().apply {
    val k = 48f
    moveTo(0f, -0.28f * k)
    cubicTo(-0.12f * k, -0.62f * k, -0.62f * k, -0.62f * k, -0.62f * k, -0.16f * k)
    cubicTo(-0.62f * k, 0.18f * k, -0.2f * k, 0.42f * k, 0f, 0.62f * k)
    cubicTo(0.2f * k, 0.42f * k, 0.62f * k, 0.18f * k, 0.62f * k, -0.16f * k)
    cubicTo(0.62f * k, -0.62f * k, 0.12f * k, -0.62f * k, 0f, -0.28f * k)
    close()
}
