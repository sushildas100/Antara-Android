package com.sushil.antara.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import com.sushil.antara.sharedui.resources.Res
import com.sushil.antara.sharedui.resources.festive_christmas
import com.sushil.antara.sharedui.resources.festive_diwali
import com.sushil.antara.sharedui.resources.festive_eid
import com.sushil.antara.sharedui.resources.festive_ganesh
import com.sushil.antara.sharedui.resources.festive_halloween
import com.sushil.antara.sharedui.resources.festive_harvest
import com.sushil.antara.sharedui.resources.festive_holi
import com.sushil.antara.sharedui.resources.festive_independence_day
import com.sushil.antara.sharedui.resources.festive_janmashtami
import com.sushil.antara.sharedui.resources.festive_navratri
import com.sushil.antara.sharedui.resources.festive_new_year
import com.sushil.antara.sharedui.resources.festive_raksha
import com.sushil.antara.sharedui.resources.festive_republic_day
import com.sushil.antara.sharedui.resources.festive_valentine
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import java.time.LocalDate
import java.time.MonthDay

/**
 * The days the Antara mark dresses up for, in order of precedence: where two
 * overlap, the one listed first is worn.
 *
 * Festivals that follow the moon have a date per year and are worn for a few
 * days around it, which also covers the day's difference there can be between
 * regions. The list runs to 2031; a year without a date is simply not
 * decorated. The Apple app keeps the same list in Occasion.swift.
 */
enum class Occasion(
    val art: DrawableResource,
    /** The confetti a tap on the mark sets off. Empty for snow. */
    val confetti: List<Color>,
    private val fixed: ClosedRange<MonthDay>? = null,
    private val lunar: List<String> = emptyList(),
    private val daysBefore: Long = 0,
    private val daysAfter: Long = 0,
) {
    DIWALI(
        Res.drawable.festive_diwali, colors(0xFFFFC928, 0xFFFF7A00, 0xFFFF2D78),
        lunar = listOf("2027-10-29", "2028-10-17", "2029-11-05", "2030-10-26", "2031-11-14"),
        daysBefore = 4, daysAfter = 2,
    ),
    HOLI(
        Res.drawable.festive_holi, colors(0xFFFF2D8A, 0xFFFFC21F, 0xFF22C55E, 0xFF2F9BFF, 0xFF9B3DF5),
        lunar = listOf("2027-03-22", "2028-03-11", "2029-03-01", "2030-03-20", "2031-03-09"),
        daysBefore = 2, daysAfter = 1,
    ),
    EID(
        Res.drawable.festive_eid, colors(0xFFFFD02E, 0xFF12846C, 0xFFFFF6D0),
        lunar = listOf("2027-03-10", "2028-02-27", "2029-02-15", "2030-02-05", "2031-01-25"),
        daysBefore = 1, daysAfter = 1,
    ),
    RAKSHA_BANDHAN(
        Res.drawable.festive_raksha, colors(0xFFFF2D78, 0xFFFF8A1F, 0xFFFFC21F),
        lunar = listOf("2027-08-17", "2028-08-05", "2029-08-23", "2030-08-13", "2031-08-02"),
        daysBefore = 1,
    ),
    JANMASHTAMI(
        Res.drawable.festive_janmashtami, colors(0xFF18B5C9, 0xFF2FAE5E, 0xFFFFC21F),
        lunar = listOf("2027-08-25", "2028-08-13", "2029-09-01", "2030-08-21", "2031-08-10"),
        daysBefore = 1,
    ),
    GANESH_CHATURTHI(
        Res.drawable.festive_ganesh, colors(0xFFFF9A1F, 0xFFF4511E, 0xFFFFC53D),
        lunar = listOf("2027-09-04", "2028-08-23", "2029-09-11", "2030-09-01", "2031-09-20"),
        daysBefore = 1, daysAfter = 3,
    ),
    /** The nine nights, up to and including Dussehra. */
    NAVRATRI(
        Res.drawable.festive_navratri, colors(0xFFFF2D78, 0xFFFFC21F, 0xFF22C1A4, 0xFF7B2FF7),
        lunar = listOf("2027-10-09", "2028-09-27", "2029-10-16", "2030-10-06", "2031-10-25"),
        daysBefore = 9,
    ),
    NEW_YEAR(
        Res.drawable.festive_new_year, colors(0xFFFF9F1C, 0xFFFF2D78, 0xFF7B2FF7, 0xFF45C8FF),
        fixed = MonthDay.of(12, 31)..MonthDay.of(1, 7),
    ),
    /** Makar Sankranti, Pongal and Lohri. */
    HARVEST(
        Res.drawable.festive_harvest, colors(0xFFFF2D78, 0xFFFFC21F, 0xFF22C1A4, 0xFF45C8FF),
        fixed = MonthDay.of(1, 13)..MonthDay.of(1, 15),
    ),
    REPUBLIC_DAY(
        Res.drawable.festive_republic_day, colors(0xFFFF8A1F, 0xFFFFFFFF, 0xFF149A3C),
        fixed = MonthDay.of(1, 24)..MonthDay.of(1, 26),
    ),
    VALENTINE(
        Res.drawable.festive_valentine, colors(0xFFFF2D5F, 0xFFFF7BA8, 0xFFFF9CBD),
        fixed = MonthDay.of(2, 12)..MonthDay.of(2, 14),
    ),
    INDEPENDENCE_DAY(
        Res.drawable.festive_independence_day, colors(0xFFFF8A1F, 0xFFFFFFFF, 0xFF149A3C),
        fixed = MonthDay.of(8, 13)..MonthDay.of(8, 15),
    ),
    HALLOWEEN(
        Res.drawable.festive_halloween, colors(0xFFF57C14, 0xFF8B3DF0),
        fixed = MonthDay.of(10, 29)..MonthDay.of(10, 31),
    ),
    CHRISTMAS(
        Res.drawable.festive_christmas, confetti = emptyList(),
        fixed = MonthDay.of(12, 1)..MonthDay.of(12, 30),
    ),
    ;

    fun isOn(date: LocalDate): Boolean {
        if (fixed != null) {
            val day = MonthDay.from(date)
            // A range that wraps round the year's end is the two ends of the year.
            return if (fixed.start <= fixed.endInclusive) {
                day in fixed
            } else {
                day >= fixed.start || day <= fixed.endInclusive
            }
        }
        return lunar.any {
            val festival = LocalDate.parse(it)
            date in festival.minusDays(daysBefore)..festival.plusDays(daysAfter)
        }
    }

    companion object {
        /** What the mark wears on [date], if anything. */
        fun on(date: LocalDate): Occasion? = entries.firstOrNull { it.isOn(date) }
    }
}

private fun colors(vararg argb: Long): List<Color> = argb.map { Color(it) }

/** Today's occasion, worked out again when a recomposition finds the day has changed. */
@Composable
fun rememberOccasion(): Occasion? {
    val today = LocalDate.now()
    return remember(today) { if (previewPlain) null else Occasion.on(today) }
}

/** ic_logo's viewport, 730 x 484, which the art is drawn around. */
private const val MARK_H = 484f
private const val ART_LEFT = -110f
private const val ART_TOP = -240f
private const val ART_W = 950f
private const val ART_H = 780f

/** How far the art rises above the mark, as a fraction of the mark's height. */
const val FESTIVE_RISE = -ART_TOP / MARK_H

/**
 * What the mark wears for [occasion]. Goes in a box of exactly the mark's own
 * size, after the mark, and overflows it without moving anything around it.
 */
@Composable
fun FestiveArt(
    occasion: Occasion,
    markHeight: Dp,
    modifier: Modifier = Modifier,
    /** Degrees of wobble, read in the layer so a frame recomposes nothing. */
    wobble: () -> Float = { 0f },
) {
    val unit = markHeight / MARK_H
    Image(
        painter = painterResource(occasion.art),
        contentDescription = null,
        contentScale = ContentScale.FillBounds,
        modifier = modifier
            .wrapContentSize(Alignment.TopStart, unbounded = true)
            .offset(unit * ART_LEFT, unit * ART_TOP)
            .size(unit * ART_W, unit * ART_H)
            .graphicsLayer {
                rotationZ = wobble()
                // About the mark's peak, where hats sit.
                transformOrigin = TransformOrigin((365f - ART_LEFT) / ART_W, -ART_TOP / ART_H)
            },
    )
}

/** The art's scale on a tile: the mark height it would go with, per side of the tile. */
private const val TILE_MARK = 0.933f

/** How far [FestiveTileArt] rises above its tile, as a fraction of the tile's side. */
const val FESTIVE_TILE_RISE = 0.43f

/**
 * The same for the app's tile, the mark on its gradient: the tile itself is
 * dressed, along its top edge, as the art's colours would be lost inside it.
 * Goes over the tile, in a box of its size that does not clip.
 */
@Composable
fun FestiveTileArt(occasion: Occasion, tile: Dp, modifier: Modifier = Modifier) {
    val unit = tile * (TILE_MARK / MARK_H)
    FestiveArt(
        occasion = occasion,
        markHeight = tile * TILE_MARK,
        modifier = modifier.offset(tile / 2 - unit * 365f, tile * 0.057f - unit * 10f),
    )
}

var previewPlain = false
