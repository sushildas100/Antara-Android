package com.sushil.antara

import com.sushil.antara.ui.components.DayPart
import com.sushil.antara.ui.components.HOME_RIDGES
import com.sushil.antara.ui.components.homeRidgeLine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeSceneTest {
    /** A small phone, a usual one, a tablet on its side and a TV. */
    private val widths = listOf(640f, 720f, 2560f, 1920f)

    @Test
    fun everyHourHasItsSky() {
        val day = (0..23).groupBy { DayPart.at(it) }
        assertEquals((5..11).toList(), day[DayPart.MORNING])
        assertEquals((12..16).toList(), day[DayPart.AFTERNOON])
        assertEquals((17..19).toList(), day[DayPart.EVENING])
        assertEquals((0..4) + (20..23), day[DayPart.NIGHT])
    }

    @Test
    fun theHillsStayOnTheBoard() {
        for (width in widths) for (ridge in 0 until HOME_RIDGES) for (x in -48..(width + 48).toInt()) {
            assertTrue(homeRidgeLine(ridge, x.toFloat(), width) in 90f..245f)
        }
    }

    /** Each line is only drawn down to the next one's foot, so none may dip lower than the next can. */
    @Test
    fun nearerHillsStandLower() {
        for (width in widths) for (ridge in 1 until HOME_RIDGES) {
            val (far, near) = listOf(ridge - 1, ridge).map { line ->
                (0..width.toInt() step 4).map { homeRidgeLine(line, it.toFloat(), width) }.average()
            }
            assertTrue(near > far)
        }
    }

    @Test
    fun theHillsAreTheSameEachTime() {
        assertEquals(homeRidgeLine(2, 311f, 720f), homeRidgeLine(2, 311f, 720f), 0f)
    }
}
