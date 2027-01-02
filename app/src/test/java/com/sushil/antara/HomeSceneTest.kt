package com.sushil.antara

import com.sushil.antara.ui.components.DayPart
import org.junit.Assert.assertEquals
import org.junit.Test

class HomeSceneTest {
    @Test
    fun everyHourHasItsSky() {
        val day = (0..23).groupBy { DayPart.at(it) }
        assertEquals((5..11).toList(), day[DayPart.MORNING])
        assertEquals((12..16).toList(), day[DayPart.AFTERNOON])
        assertEquals((17..19).toList(), day[DayPart.EVENING])
        assertEquals((0..4) + (20..23), day[DayPart.NIGHT])
    }
}
