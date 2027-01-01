package com.sushil.antara

import com.sushil.antara.ui.components.Occasion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class OccasionTest {
    private fun on(date: String) = Occasion.on(LocalDate.parse(date))

    @Test
    fun theNewYearRunsAcrossTheYearsEnd() {
        assertEquals(Occasion.CHRISTMAS, on("2026-12-30"))
        assertEquals(Occasion.NEW_YEAR, on("2026-12-31"))
        assertEquals(Occasion.NEW_YEAR, on("2027-01-01"))
        assertEquals(Occasion.NEW_YEAR, on("2027-01-07"))
        assertNull(on("2027-01-08"))
    }

    @Test
    fun fixedDaysAreWornUpToTheDay() {
        assertEquals(Occasion.HARVEST, on("2027-01-14"))
        assertEquals(Occasion.REPUBLIC_DAY, on("2027-01-26"))
        assertNull(on("2027-01-27"))
        assertEquals(Occasion.VALENTINE, on("2027-02-14"))
        assertEquals(Occasion.INDEPENDENCE_DAY, on("2027-08-15"))
        assertEquals(Occasion.CHRISTMAS, on("2027-12-25"))
    }

    @Test
    fun lunarDaysFollowTheirYear() {
        assertEquals(Occasion.EID, on("2027-03-10"))
        assertEquals(Occasion.HOLI, on("2027-03-22"))
        assertEquals(Occasion.HOLI, on("2028-03-11"))
        assertNull(on("2028-03-22"))
        assertEquals(Occasion.NAVRATRI, on("2027-10-01"))
        assertEquals(Occasion.NAVRATRI, on("2027-10-09"))
        assertNull(on("2027-10-10"))
        assertEquals(Occasion.DIWALI, on("2027-10-25"))
    }

    @Test
    fun aFestivalComesBeforeTheFixedDayItOverlaps() {
        assertEquals(Occasion.DIWALI, on("2027-10-31"))
        assertEquals(Occasion.HALLOWEEN, on("2028-10-31"))
        assertEquals(Occasion.EID, on("2031-01-25"))
        assertEquals(Occasion.RAKSHA_BANDHAN, on("2030-08-13"))
    }

    @Test
    fun ordinaryDaysAreUndecorated() {
        for (day in listOf("2027-04-20", "2027-06-15", "2027-07-01", "2027-11-15")) assertNull(on(day))
    }

    @Test
    fun everyOccasionIsWornEveryYearToTheEndOfTheList() {
        // The two a lunar festival falls right across, and takes the place of.
        val covered = mapOf(2027 to Occasion.HALLOWEEN, 2031 to Occasion.REPUBLIC_DAY)
        for (year in 2027..2031) {
            val first = LocalDate.of(year, 1, 1)
            val worn = (0L until first.lengthOfYear()).mapNotNull { Occasion.on(first.plusDays(it)) }.toSet()
            assertEquals("year $year", Occasion.entries.toSet() - setOfNotNull(covered[year]), worn)
        }
    }

    @Test
    fun onlyChristmasSnows() {
        assertTrue(Occasion.entries.all { it.confetti.isEmpty() == (it == Occasion.CHRISTMAS) })
    }
}
