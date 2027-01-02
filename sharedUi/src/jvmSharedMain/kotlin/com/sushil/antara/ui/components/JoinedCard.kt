package com.sushil.antara.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/*
 * A card that is one piece with the round button it opens from: the button sits
 * in a tab, and the card comes down and across out of that. The two are cut out
 * of the page by a single outline, so there is no seam for a gap to show in.
 *
 * Opening it only changes that outline, as it is drawn. The card is laid out
 * once, where it will be.
 */

/** From the middle of the button to the edge of its tab. */
private val TAB = 28.dp
private val CORNER = 26.dp

/** The curve from the side of the tab into the top of the card. */
private val FILLET = 20.dp

/** The card on a wide screen. */
private val WIDEST = 380.dp

/** The room left under the card. */
private val FOOT = 16.dp

/**
 * The outline's measures with the card part of the way out. The tab is a
 * circle of radius [tab], ending where the card begins.
 *
 * @param left how far in from its full width the card still is.
 * @param drop how far down it has come.
 */
class Joint(
    val left: Float,
    val drop: Float,
    /** The top corner away from the tab, and the curve from there up into the tab. */
    val shoulder: Float,
    val fillet: Float,
    /** The corners under these two. */
    val farFoot: Float,
    val nearFoot: Float,
)

fun joint(open: Float, width: Float, height: Float, tab: Float, corner: Float, fillet: Float): Joint {
    val shelf = (width - 2 * tab).coerceAtLeast(0f) * open
    val drop = height * open
    val curve = minOf(fillet, shelf / 2)
    return Joint(
        left = (width - 2 * tab).coerceAtLeast(0f) - shelf,
        drop = drop,
        shoulder = minOf(corner, shelf - curve, drop / 2),
        fillet = curve,
        // Alone, the tab is round underneath too.
        farFoot = between(tab, minOf(corner, drop / 2), (shelf / fillet).coerceIn(0f, 1f)),
        nearFoot = between(tab, corner, (drop / corner).coerceIn(0f, 1f)),
    )
}

private fun between(from: Float, to: Float, at: Float) = from + (to - from) * at

/** The outline for a tab at the right, from its own top left corner. */
private fun Path.trace(joint: Joint, width: Float, tab: Float) = with(joint) {
    val neck = width - 2 * tab
    val top = 2 * tab
    val foot = top + drop
    fun corner(x: Float, y: Float, radius: Float, from: Float, sweep: Float = 90f) =
        arcTo(Rect(Offset(x, y), radius), from, sweep, forceMoveTo = false)
    reset()
    moveTo(left + shoulder, top)
    lineTo(neck - fillet, top)
    corner(neck - fillet, top - fillet, fillet, 90f, -90f)
    lineTo(neck, tab)
    corner(width - tab, tab, tab, 180f, 180f)
    lineTo(width, foot - nearFoot)
    corner(width - nearFoot, foot - nearFoot, nearFoot, 0f)
    lineTo(left + farFoot, foot)
    corner(left + farFoot, foot - farFoot, farFoot, 90f)
    lineTo(left, top + shoulder)
    corner(left + shoulder, top + shoulder, shoulder, 180f)
    close()
}

/**
 * @param button the middle of the button on the page, in px. Null for a page
 * without one: the tab is then put where the button usually is.
 * @param open how far open the card is, from 0 to 1. Read only as it is drawn.
 * @param paper the tab's colour, which is that of the top of the card.
 * @param edge the hairline round the whole of it.
 * @param face what the button shows, [faceSize] across in the tab, and [faceFrom] in the button.
 */
@Composable
fun JoinedCard(
    button: Offset?,
    open: () -> Float,
    paper: Color,
    edge: Color,
    faceSize: Dp,
    faceFrom: Dp,
    onFace: () -> Unit,
    face: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    card: @Composable () -> Unit,
) {
    // Which side the tab is on, as last laid out.
    val side = remember { booleanArrayOf(true) }
    Layout(
        modifier = modifier,
        content = {
            Joined(open, paper, edge, atRight = { side[0] }) {
                Box(Modifier.clickable(remember { MutableInteractionSource() }, indication = null, onClick = {})) { card() }
                Box(
                    Modifier
                        .size(faceSize)
                        .graphicsLayer {
                            val size = between(faceFrom / faceSize, 1f, open())
                            scaleX = size
                            scaleY = size
                        }
                        .clickable(remember { MutableInteractionSource() }, indication = null, onClick = onFace),
                    contentAlignment = Alignment.Center,
                ) { face() }
            }
        },
    ) { measurables, constraints ->
        val page = constraints.maxWidth
        val tab = TAB.toPx()
        val at = button ?: Offset(page - 36.dp.toPx(), 72.dp.toPx())
        val atRight = at.x > page / 2f
        side[0] = atRight
        // As far from one edge of the page as the tab is from the other.
        val margin = (if (atRight) page - at.x - tab else at.x - tab).coerceAtLeast(0f)
        val width = (page - 2 * margin).coerceAtMost(WIDEST.toPx()).coerceAtLeast(2 * tab).roundToInt()
        val above = at.y - tab
        val room = (constraints.maxHeight - above - FOOT.toPx()).roundToInt().coerceAtLeast((2 * tab).roundToInt() + 1)
        val whole = measurables.first().measure(Constraints(width, width, 0, room))
        layout(constraints.maxWidth, constraints.maxHeight) {
            val x = if (atRight) page - margin - width else margin
            whole.place(x.roundToInt(), above.roundToInt())
        }
    }
}

/** The card with its tab over it, cut to their outline. */
@Composable
private fun Joined(
    open: () -> Float,
    paper: Color,
    edge: Color,
    atRight: () -> Boolean,
    content: @Composable () -> Unit,
) {
    Layout(
        content = content,
        modifier = Modifier
            // It is a second button over the first at the very start, and comes in softly.
            .graphicsLayer { alpha = (open() / 0.12f).coerceIn(0f, 1f) }
            .drawWithCache {
                val tab = TAB.toPx()
                val path = Path()
                val line = Stroke(0.5.dp.toPx())
                onDrawWithContent {
                    val shape = joint(
                        open().coerceIn(0f, 1f), size.width, size.height - 2 * tab, tab, CORNER.toPx(), FILLET.toPx(),
                    )
                    path.trace(shape, size.width, tab)
                    val flip = if (atRight()) 1f else -1f
                    val inside = this
                    scale(flip, 1f) {
                        clipPath(path) {
                            drawRect(paper)
                            scale(flip, 1f) { inside.drawContent() }
                        }
                        drawPath(path, edge, style = line)
                    }
                }
            },
    ) { (card, face), constraints ->
        val tab = TAB.roundToPx()
        val body = card.measure(constraints.copy(maxHeight = constraints.maxHeight - 2 * tab))
        val photo = face.measure(Constraints(maxWidth = 2 * tab, maxHeight = 2 * tab))
        layout(constraints.maxWidth, body.height + 2 * tab) {
            body.place(0, 2 * tab)
            val middle = if (atRight()) constraints.maxWidth - tab else tab
            photo.place(middle - photo.width / 2, tab - photo.height / 2)
        }
    }
}
