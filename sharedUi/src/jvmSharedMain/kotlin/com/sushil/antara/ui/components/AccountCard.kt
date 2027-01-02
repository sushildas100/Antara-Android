package com.sushil.antara.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.sushil.antara.data.model.artworkAt
import com.sushil.antara.sharedui.resources.Res
import com.sushil.antara.sharedui.resources.account_wall_dark
import com.sushil.antara.sharedui.resources.account_wall_light
import org.jetbrains.compose.resources.painterResource

/*
 * Who is listening: the accounts as photos pegged on the cassette's tape, in
 * the light of a window. The wall, its light and the name on it are one
 * picture for each theme, made once, so that none of it is drawn here; and
 * nothing moves but the photos, when there are more than fit.
 *
 * All sizes are in parts of the card's width, [ACROSS] of them, so that the
 * card is the same on a small phone and a large one.
 */

/** The colour along the top of the wall, for what the card is joined to there. */
@Composable
fun accountWall(): Color =
    if (MaterialTheme.colorScheme.surface.luminance() < 0.5f) Color(0xFF3A2F2A) else Color(0xFFEFE2D0)

/** One account on the line. */
class AccountPhoto(
    val name: String,
    val detail: String,
    val avatar: String?,
    val selected: Boolean = false,
    val onClick: () -> Unit,
)

class AccountCardIcons(val manage: ImageVector, val settings: ImageVector)

class AccountCardLabels(
    val add: String,
    val addAccount: String,
    val manage: String,
    val settings: String,
    val done: String,
    val signOut: String,
    val selected: String,
)

/** As many of a name's words as there is room for under its photo. The whole of it is under the line. */
fun photoName(name: String): String {
    val words = name.trim().split(Regex("\\s+"))
    var short = words.first()
    for (word in words.drop(1)) {
        if (short.length + 1 + word.length > NAME_ROOM) break
        short += " $word"
    }
    return short
}

private const val NAME_ROOM = 13

/** A photo's place on the line, in the card's own parts: its middle, and its width. */
data class Pegged(val middle: Float, val width: Float)

/** The places on a line, and how long the line must be to hold them. */
data class PegLine(val photos: List<Pegged>, val length: Float)

/**
 * Hangs photos of [widths] side by side. The few that fit are kept in the
 * middle of the card; more than that and the line runs on past its edge.
 */
fun pegLine(widths: List<Float>): PegLine {
    val spaces = (widths.size - 1).coerceAtLeast(0)
    val photos = widths.sum()
    val apart = if (spaces == 0) 0f else ((ACROSS - 2 * EDGE - photos) / spaces).coerceIn(24f, 34f)
    val all = photos + spaces * apart
    val length = (all + 2 * EDGE).coerceAtLeast(ACROSS)
    var x = (length - all) / 2
    return PegLine(widths.map { width -> Pegged(x + width / 2, width).also { x += width + apart } }, length)
}

/**
 * @param photos everyone there is to listen as, the one listening first.
 * @param logins the accounts that can be signed out, for when they are managed.
 */
@Composable
fun AccountCard(
    photos: List<AccountPhoto>,
    logins: List<AccountPhoto>,
    labels: AccountCardLabels,
    icons: AccountCardIcons,
    onAdd: () -> Unit,
    onSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var managing by remember { mutableStateOf(false) }
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val panel = if (dark) Color(0xFF141419) else Color(0xFFFBFBFD)
    val ink = if (dark) Color.White else Color(0xFF111114)
    val faint = if (dark) Color(0xFFA0A0A8) else Color(0xFF6A6A72)
    val current = photos.firstOrNull { it.selected } ?: photos.firstOrNull()
    Column(modifier.background(panel), horizontalAlignment = Alignment.CenterHorizontally) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val part = maxWidth / ACROSS
            Box(Modifier.fillMaxWidth().height(part * TALL)) {
                Image(
                    painterResource(if (dark) Res.drawable.account_wall_dark else Res.drawable.account_wall_light),
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.FillBounds,
                )
                // The picture ends in the card's colour; this leaves no line where they meet.
                Box(
                    Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(part * 60)
                        .background(Brush.verticalGradient(listOf(panel.copy(alpha = 0f), panel))),
                )
                Line(if (managing) logins else photos, managing, part, panel, labels, onAdd)
            }
        }
        Text(
            if (managing) labels.manage else current?.name ?: labels.addAccount,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 20.dp),
        )
        Text(
            if (managing) labels.signOut else current?.detail.orEmpty(),
            style = MaterialTheme.typography.bodyMedium,
            color = faint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 20.dp),
        )
        val manage = @Composable { at: Modifier -> CardButton(icons.manage, labels.manage, ink, at) { managing = true } }
        val settings = @Composable { at: Modifier -> CardButton(icons.settings, labels.settings, ink, at, onSettings) }
        val whole = Modifier.fillMaxWidth()
        Column(whole.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            when {
                managing -> CardButton(null, labels.done, ink, whole) { managing = false }
                logins.isEmpty() -> settings(whole)
                // Large text has no room for two beside each other.
                LocalDensity.current.fontScale > 1.15f -> { manage(whole); settings(whole) }
                else -> Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    manage(Modifier.weight(1.3f).fillMaxHeight())
                    settings(Modifier.weight(1f).fillMaxHeight())
                }
            }
        }
    }
}

@Composable
private fun Line(
    photos: List<AccountPhoto>,
    managing: Boolean,
    part: Dp,
    panel: Color,
    labels: AccountCardLabels,
    onAdd: () -> Unit,
) {
    val alone = photos.size <= 1
    val line = remember(photos.size, managing) {
        pegLine(
            List(photos.size) { if (it > 0) 166f else if (alone) 226f else 212f } +
                if (managing) emptyList() else listOf(if (alone) 146f else 134f),
        )
    }
    val scroll = rememberScrollState()
    Box(Modifier.fillMaxSize().horizontalScroll(scroll, enabled = line.length > ACROSS)) {
        Box(
            Modifier.width(part * line.length).height(part * TALL)
                .hungString(panel, top = part * 68, sag = part * SAG, weight = part.value * 2),
        ) {
            line.photos.forEachIndexed { index, place ->
                val photo = photos.getOrNull(index)
                val top = 68 + SAG * hungAt(place.middle * part.value, line.length * part.value) + 15
                Photo(
                    photo = photo,
                    name = photo?.let { photoName(it.name) } ?: labels.add,
                    says = when {
                        photo == null -> labels.add
                        managing -> "${labels.signOut}, ${photo.name}"
                        photo.selected -> "${photo.name}, ${labels.selected}"
                        else -> photo.name
                    },
                    managing = managing,
                    shade = SHADES[index % SHADES.size],
                    width = part * place.width,
                    part = part,
                    modifier = Modifier
                        .offset(part * (place.middle - place.width / 2), part * top)
                        .graphicsLayer {
                            rotationZ = TILTS[index % TILTS.size]
                            transformOrigin = TransformOrigin(0.5f, 0f)
                        },
                    onClick = photo?.onClick ?: onAdd,
                )
            }
        }
    }
}

/** A photo, or where there is none the empty one that adds an account. */
@Composable
private fun Photo(
    photo: AccountPhoto?,
    name: String,
    says: String,
    managing: Boolean,
    shade: List<Color>,
    width: Dp,
    part: Dp,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val edge = width * 0.06f
    val picture = width - edge * 2
    val chosen = photo?.selected == true && !managing
    // Written on the photo, which does not grow with the phone's text size. Its name is also under the line, which does.
    val letters = with(LocalDensity.current) { 
        // "Add" is a longer word in some languages, and its photo the smallest.
        val fit = if (photo == null) (9.5f / name.length).coerceAtMost(1f) else 1f
        (maxOf(width * 0.115f, part * 21) * fit).toSp()
    }
    val initial = with(LocalDensity.current) { (picture * 0.5f).toSp() }
    Box(modifier.size(width, width * 1.28f)) {
        val paper = RoundedCornerShape(part * 12)
        Column(
            Modifier.fillMaxSize().shadow(part * 14, paper).clip(paper).background(PAPER)
                .clickable(role = if (photo == null || managing) Role.Button else Role.RadioButton, onClick = onClick)
                .semantics(mergeDescendants = true) {
                    contentDescription = says
                    if (photo != null && !managing) selected = photo.selected
                },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(edge))
            Box(
                Modifier.size(picture).clip(RoundedCornerShape(part * 8))
                    .background(if (photo == null) Brush.linearGradient(EMPTY) else Brush.linearGradient(shade)),
                contentAlignment = Alignment.Center,
            ) {
                if (photo == null) {
                    Icon(Icons.Rounded.Add, null, Modifier.size(picture * 0.42f), tint = Color(0xFF5F594D))
                } else {
                    // Under the picture, for while it loads and for when there is none.
                    Text(
                        photo.name.trim().take(1).uppercase(),
                        color = Color.White, fontSize = initial, lineHeight = initial, fontWeight = FontWeight.Bold,
                    )
                    if (photo.avatar != null) {
                        AsyncImage(photo.avatar.artworkAt(400), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                    }
                }
            }
            Box(Modifier.weight(1f).fillMaxWidth().padding(horizontal = edge), contentAlignment = Alignment.Center) {
                Text(
                    name,
                    color = Color(0xFF17171B),
                    fontSize = letters,
                    lineHeight = letters * 1.15f,
                    letterSpacing = 0.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (photo != null) {
                Box(
                    Modifier.fillMaxWidth().height(width * 0.11f).drawBehind {
                        val band = size.height / STRIPES.size
                        STRIPES.forEachIndexed { row, colour ->
                            drawRect(colour, Offset(0f, band * row), Size(size.width, band + 0.5f))
                        }
                    },
                )
            }
        }
        if (chosen || managing) {
            val badge = part * 46
            val at = if (managing) Modifier.offset(width - badge * 0.7f, badge * -0.3f) else Modifier.offset(picture - badge * 0.72f, picture - badge * 0.72f)
            Box(
                at.size(badge).clip(CircleShape).background(PAPER).padding(part * 5)
                    .clip(CircleShape).background(if (managing) Color(0xFFE5372C) else STRIPES[1]),
                contentAlignment = Alignment.Center,
            ) {
                Icon(if (managing) Icons.Rounded.Remove else Icons.Rounded.Check, null, Modifier.size(part * 28), tint = Color.White)
            }
        }
        // The peg that holds it.
        Box(
            Modifier.align(Alignment.TopCenter).offset(y = part * -30).size(part * 18, part * 50)
                .clip(RoundedCornerShape(part * 5)).background(if (chosen) STRIPES[1] else Color(0xFFD9A860))
                .drawBehind {
                    drawRect(Color.White.copy(alpha = 0.28f), size = Size(size.width / 3, size.height))
                    drawRect(Color.Black.copy(alpha = 0.30f), Offset(0f, size.height * 0.42f), Size(size.width, size.height * 0.06f))
                },
        )
    }
}

@Composable
private fun CardButton(icon: ImageVector?, label: String, ink: Color, modifier: Modifier, onClick: () -> Unit) {
    Row(
        modifier.heightIn(min = 48.dp).clip(RoundedCornerShape(15.dp)).background(ink.copy(alpha = 0.07f))
            .clickable(role = Role.Button, onClick = onClick).padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, null, Modifier.size(20.dp), tint = ink)
            Spacer(Modifier.width(7.dp))
        }
        Text(
            label,
            style = MaterialTheme.typography.labelLarge,
            color = ink,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** The parts the card's width is divided in, the height of its wall in them, and the room left at a line's ends. */
private const val ACROSS = 648f
private const val TALL = 508f
private const val EDGE = 40f

/** How far under its ends the line's bend is. It hangs three quarters as low. */
private const val SAG = 50f

private val PAPER = Color(0xFFFFF6E3)
private val STRIPES = listOf(Color(0xFFFFA51F), Color(0xFFFF6A2B), Color(0xFFF0357A), Color(0xFF7A2DF2))
private val EMPTY = listOf(Color(0xFFE4DDD0), Color(0xFFCFC6B5))
private val TILTS = listOf(-3f, 3f, -3.5f, 2.5f)
private val SHADES = listOf(
    listOf(Color(0xFF4F86C6), Color(0xFF1F3B69)),
    listOf(Color(0xFFFF9F4A), Color(0xFFD3246F)),
    listOf(Color(0xFF3FB59B), Color(0xFF0D4F4C)),
    listOf(Color(0xFFA06BFF), Color(0xFF3A1A86)),
)
