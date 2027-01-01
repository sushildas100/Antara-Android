package com.sushil.antara.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sushil.antara.R
import com.sushil.antara.data.settings.AppSettings
import com.sushil.antara.ui.components.FESTIVE_TILE_RISE
import com.sushil.antara.ui.components.FestiveTileArt
import com.sushil.antara.ui.components.rememberOccasion
import com.sushil.antara.ui.theme.AntaraGradient

private const val DEVELOPER_NAME = "Sushil Kumar Das"
private const val DEVELOPER_URL = "https://github.com/sushildas100"
private const val PROJECT_URL = "https://github.com/sushildas100/Antara-Android"
private const val NOTICE_URL = "$PROJECT_URL/blob/main/NOTICE.md"
private const val RELEASES_URL = "$PROJECT_URL/releases"

/** The side of the logo's tile. */
private val LOGO_TILE = 84.dp

/**
 * Settings' colophon: whose app this is, and which version.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AntaraAboutCard(version: String, modifier: Modifier = Modifier) {
    val uriHandler = LocalUriHandler.current
    val reduceAnimation by AppSettings.reduceAnimation.collectAsStateWithLifecycle()
    val drift = gradientDrift(running = !reduceAnimation)
    val shape = RoundedCornerShape(28.dp)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 32.dp, bottom = 12.dp)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .background(Brush.verticalGradient(AntaraGradient.map { it.copy(alpha = 0.14f) }))
            .border(1.dp, Brush.linearGradient(AntaraGradient.map { it.copy(alpha = 0.45f) }), shape)
            .padding(horizontal = 20.dp, vertical = 26.dp),
    ) {
        // Dressed up on the days that call for it, as Home's mark is.
        val occasion = rememberOccasion()
        if (occasion != null) Spacer(Modifier.height(LOGO_TILE * FESTIVE_TILE_RISE - 8.dp))
        Box {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(LOGO_TILE)
                    .clip(RoundedCornerShape(24.dp))
                    // Read in the draw phase, so the drift never recomposes the card.
                    .drawBehind {
                        val shift = drift.value * size.width
                        drawRect(
                            Brush.linearGradient(
                                colors = AntaraGradient,
                                start = Offset(-shift, 0f),
                                end = Offset(size.width * 1.4f - shift, size.height),
                                tileMode = TileMode.Mirror,
                            ),
                        )
                    },
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_logo),
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(width = 58.dp, height = 38.dp),
                )
            }
            if (occasion != null) FestiveTileArt(occasion, LOGO_TILE, Modifier.matchParentSize())
        }
        Spacer(Modifier.height(14.dp))
        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = stringResource(R.string.about_version, version),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = stringResource(R.string.about_developed_by, DEVELOPER_NAME),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.W700,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.height(16.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AboutLink(stringResource(R.string.about_whats_new)) { uriHandler.openUri(RELEASES_URL) }
            AboutLink(stringResource(R.string.about_developer)) { uriHandler.openUri(DEVELOPER_URL) }
        }
    }
}

/** The licence and the original authors' notices, opened from Settings' Miscellaneous. */
@Composable
internal fun LicencesDialog(onDismiss: () -> Unit) {
    val uriHandler = LocalUriHandler.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.about_licences)) },
        text = { Text(stringResource(R.string.about_licences_body)) },
        confirmButton = {
            TextButton(onClick = { uriHandler.openUri(NOTICE_URL) }) {
                Text(stringResource(R.string.about_licences))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.close)) }
        },
    )
}

@Composable
private fun AboutLink(label: String, onClick: () -> Unit) {
    Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 9.dp),
    )
}

/** 0 to 1 and back, slowly; still while [running] is off ("Reduce animation"). */
@Composable
private fun gradientDrift(running: Boolean): State<Float> {
    if (!running) return remember { mutableFloatStateOf(0f) }
    return rememberInfiniteTransition(label = "aboutLogo").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(6_000, easing = LinearEasing), RepeatMode.Reverse),
        label = "aboutLogoDrift",
    )
}
