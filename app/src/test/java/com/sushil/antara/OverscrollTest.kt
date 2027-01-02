package com.sushil.antara

import com.sushil.antara.ui.utils.heldPull
import com.sushil.antara.ui.utils.rubberBand
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OverscrollTest {
    private val screen = 2000f

    @Test
    fun howeverFarItIsPulledThePageStaysNearItsEnd() {
        for (pull in listOf(100f, 1_000f, 10_000f, 1_000_000f)) {
            assertTrue(rubberBand(pull, screen) <= screen * 0.14f)
            assertTrue(rubberBand(-pull, screen) >= -screen * 0.14f)
        }
    }

    @Test
    fun itGivesLessTheFurtherItIsPulled() {
        val moved = (0..10).map { rubberBand(it * 200f, screen) }
        val steps = moved.zipWithNext { one, next -> next - one }
        assertTrue(steps.all { it > 0f })
        steps.zipWithNext { one, next -> assertTrue(next < one) }
    }

    @Test
    fun aStillPageIsNotMoved() {
        assertEquals(0f, rubberBand(0f, screen), 0f)
    }

    @Test
    fun pullingAgainAndAgainDoesNotAddUp() {
        var pull = 0f
        repeat(50) { pull = heldPull(pull - 800f, screen) }
        assertEquals(heldPull(-1_000_000f, screen), pull, 0.01f)
        assertTrue(pull > -screen)
    }
}
