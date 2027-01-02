package com.sushil.antara.ui.components

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.sushil.antara.sharedui.resources.Res
import com.sushil.antara.sharedui.resources.home_afternoon_dark
import com.sushil.antara.sharedui.resources.home_afternoon_dark_wide
import com.sushil.antara.sharedui.resources.home_afternoon_light
import com.sushil.antara.sharedui.resources.home_afternoon_light_wide
import com.sushil.antara.sharedui.resources.home_evening_dark
import com.sushil.antara.sharedui.resources.home_evening_dark_wide
import com.sushil.antara.sharedui.resources.home_evening_light
import com.sushil.antara.sharedui.resources.home_evening_light_wide
import com.sushil.antara.sharedui.resources.home_morning_dark
import com.sushil.antara.sharedui.resources.home_morning_dark_wide
import com.sushil.antara.sharedui.resources.home_morning_light
import com.sushil.antara.sharedui.resources.home_morning_light_wide
import com.sushil.antara.sharedui.resources.home_night_dark
import com.sushil.antara.sharedui.resources.home_night_dark_wide
import com.sushil.antara.sharedui.resources.home_night_light
import com.sushil.antara.sharedui.resources.home_night_light_wide
import java.time.LocalTime
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.imageResource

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

/** How tall the scene is from the top of a usual phone's screen to where it has faded out. */
val HOME_SCENE_HEIGHT: Dp = 186.dp

/**
 * The pictures are drawn for a page no wider than [NARROW], and for a wider
 * one. Both are [PICTURE_HEIGHT] tall, which is sky above [HOME_SCENE_HEIGHT],
 * and wider than the page, whose middle is theirs.
 */
private val NARROW = 520.dp
private val NARROW_PICTURE = 480.dp
private val WIDE_PICTURE = 1350.dp
private val PICTURE_HEIGHT = 246.dp

private fun picture(part: DayPart, dark: Boolean, wide: Boolean): DrawableResource = when (part) {
    DayPart.MORNING -> if (dark) {
        if (wide) Res.drawable.home_morning_dark_wide else Res.drawable.home_morning_dark
    } else {
        if (wide) Res.drawable.home_morning_light_wide else Res.drawable.home_morning_light
    }
    DayPart.AFTERNOON -> if (dark) {
        if (wide) Res.drawable.home_afternoon_dark_wide else Res.drawable.home_afternoon_dark
    } else {
        if (wide) Res.drawable.home_afternoon_light_wide else Res.drawable.home_afternoon_light
    }
    DayPart.EVENING -> if (dark) {
        if (wide) Res.drawable.home_evening_dark_wide else Res.drawable.home_evening_dark
    } else {
        if (wide) Res.drawable.home_evening_light_wide else Res.drawable.home_evening_light
    }
    DayPart.NIGHT -> if (dark) {
        if (wide) Res.drawable.home_night_dark_wide else Res.drawable.home_night_dark
    } else {
        if (wide) Res.drawable.home_night_light_wide else Res.drawable.home_night_light
    }
}

/** The colour along a picture's top edge, for the sky above it. */
private fun topOfSky(part: DayPart, dark: Boolean): Color = when (part) {
    DayPart.MORNING -> if (dark) Color(0xFF5B6FD6) else Color(0xFFA7B9FF)
    DayPart.AFTERNOON -> if (dark) Color(0xFF1F6FE5) else Color(0xFF7CC0FF)
    DayPart.EVENING -> if (dark) Color(0xFF2A1055) else Color(0xFFB99AF2)
    DayPart.NIGHT -> if (dark) Color(0xFF050617) else Color(0xFF7F86E0)
}

/**
 * What stands behind the top of Home: temples by a river under the sky of the
 * hour, with a record for a sun.
 *
 * It is a picture, and holds still, so Home costs no more to show or to scroll
 * than it would without it. The picture fades out toward its foot by itself,
 * so it has no edge against the page.
 *
 * Give it the page's width, and about [HOME_SCENE_HEIGHT]. It stands on its
 * bottom edge: in more room than that, its sky reaches higher.
 *
 * @param lean which part of a picture wider than the page is shown, from 0 for
 *   its leading end to 1. A page with something in the sun's way can move it.
 */
@Composable
fun HomeScene(dark: Boolean, modifier: Modifier = Modifier, lean: Float = 0.5f) {
    val part = rememberDayPart()
    BoxWithConstraints(modifier) {
        val wide = maxWidth > NARROW
        val image = imageResource(picture(part, dark, wide))
        val sky = topOfSky(part, dark)
        Spacer(
            Modifier.fillMaxSize().drawBehind {
                val natural = (if (wide) WIDE_PICTURE else NARROW_PICTURE).toPx()
                val zoom = (size.width / natural).coerceAtLeast(1f)
                val drawn = IntSize((natural * zoom).roundToInt(), (PICTURE_HEIGHT.toPx() * zoom).roundToInt())
                val top = size.height.roundToInt() - drawn.height
                // The logo and the photo change sides in these languages, and so does this.
                val mirror = if (layoutDirection == LayoutDirection.Rtl) -1f else 1f
                clipRect {
                    scale(mirror, 1f) {
                        if (top > 0) drawRect(sky, Offset.Zero, Size(size.width, top.toFloat()))
                        drawImage(
                            image,
                            dstOffset = IntOffset(((size.width - drawn.width) * lean).roundToInt(), top),
                            dstSize = drawn,
                        )
                    }
                }
            },
        )
    }
}
