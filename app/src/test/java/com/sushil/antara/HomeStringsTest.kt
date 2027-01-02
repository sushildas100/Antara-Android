package com.sushil.antara

import com.sushil.antara.ui.components.StringGaps
import com.sushil.antara.ui.components.stringGaps
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeStringsTest {
    private fun covers(width: Float) = stringGaps(width, gutter = 16f, card = 150f, gap = 14f)

    @Test
    fun eachStringHasAGapOfItsOwnOnAPhone() {
        assertEquals(StringGaps(173f, 337f), covers(360f))
        assertEquals(StringGaps(173f, 337f), covers(412f))
    }

    @Test
    fun theTrailingStringKeepsToTheFarSideOfAWidePage() {
        assertEquals(StringGaps(173f, 665f), covers(800f))
    }

    @Test
    fun aSingleGapGoesToTheStringOnItsSide() {
        assertEquals(StringGaps(173f, null), covers(320f))
        assertEquals(StringGaps(null, 271f), stringGaps(360f, gutter = 16f, card = 248f, gap = 14f))
        assertEquals(StringGaps(null, null), stringGaps(200f, gutter = 16f, card = 248f, gap = 14f))
    }

    @Test
    fun everyGapIsOnThePageAndBetweenTwoCards() {
        for (width in 280..1400 step 7) {
            val (leading, trailing) = covers(width.toFloat())
            for (x in listOfNotNull(leading, trailing)) {
                assertTrue(x + 7 <= width)
                assertEquals(0f, (x - 173f) % 164f, 0.01f)
            }
        }
    }
}
