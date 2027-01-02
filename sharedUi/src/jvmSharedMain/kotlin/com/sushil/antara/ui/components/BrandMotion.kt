package com.sushil.antara.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.FloatState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sushil.antara.ui.player.PlayerSettings
import com.sushil.antara.ui.screens.LocalArtworkMotion
import com.sushil.antara.ui.screens.LocalArtworkScrolling
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first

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

/** Whether the brand's own art may move at all: the page is in view, and motion is wanted. */
@Composable
internal fun rememberArtMotion(): Boolean {
    val reduced by PlayerSettings.reduceAnimation.collectAsStateWithLifecycle()
    return LocalArtworkMotion.current && !reduced
}

/** Whether what turns with the music may turn: [rememberArtMotion], and a song is playing. */
@Composable
internal fun rememberBrandMotion(isPlaying: Boolean): Boolean = rememberArtMotion() && isPlaying
