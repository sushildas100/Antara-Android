package com.sushil.antara

import com.sushil.antara.ui.components.joint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class JoinedCardTest {
    private fun at(open: Float, width: Float = 340f, height: Float = 380f) =
        joint(open, width, height, tab = 28f, corner = 26f, fillet = 20f)

    @Test
    fun shutItIsTheRoundTabAlone() {
        val shut = at(0f)
        assertEquals(340f - 56f, shut.left, 0.01f)
        assertEquals(0f, shut.drop, 0.01f)
        assertEquals(28f, shut.nearFoot, 0.01f)
        assertEquals(28f, shut.farFoot, 0.01f)
        assertEquals(0f, shut.fillet, 0.01f)
    }

    @Test
    fun openItIsTheWholeCard() {
        val open = at(1f)
        assertEquals(0f, open.left, 0.01f)
        assertEquals(380f, open.drop, 0.01f)
        for (corner in listOf(open.shoulder, open.nearFoot, open.farFoot)) assertEquals(26f, corner, 0.01f)
        assertEquals(20f, open.fillet, 0.01f)
    }

    @Test
    fun itsTopCurvesAlwaysHaveRoom() {
        for (step in 0..100) {
            val part = at(step / 100f)
            val shelf = 340f - 56f - part.left
            assertTrue(part.shoulder >= 0f && part.fillet >= 0f)
            assertTrue(part.shoulder + part.fillet <= shelf + 0.01f)
        }
    }

    @Test
    fun itOnlyEverGrows() {
        val steps = (0..50).map { at(it / 50f) }
        steps.zipWithNext { one, next ->
            assertTrue(next.left <= one.left)
            assertTrue(next.drop >= one.drop)
        }
    }
}
