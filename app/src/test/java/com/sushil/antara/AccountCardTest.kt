package com.sushil.antara

import com.sushil.antara.ui.components.pegLine
import com.sushil.antara.ui.components.photoName
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AccountCardTest {
    private val card = 648f

    @Test
    fun aFewPhotosAreInTheMiddleOfTheCard() {
        for (widths in listOf(listOf(226f), listOf(226f, 146f), listOf(212f, 166f, 134f))) {
            val line = pegLine(widths)
            assertEquals(card, line.length, 0.01f)
            val left = line.photos.first().let { it.middle - it.width / 2 }
            val right = card - line.photos.last().let { it.middle + it.width / 2 }
            assertEquals(left, right, 0.01f)
        }
    }

    @Test
    fun theLineRunsOnForMoreThanFit() {
        val line = pegLine(listOf(212f) + List(6) { 166f } + 134f)
        assertTrue(line.length > card)
        assertTrue(line.photos.last().let { it.middle + it.width / 2 } < line.length)
    }

    @Test
    fun noPhotoCoversTheNext() {
        for (count in 1..9) {
            val line = pegLine(List(count) { 166f })
            line.photos.zipWithNext { one, next ->
                assertTrue(next.middle - next.width / 2 - (one.middle + one.width / 2) >= 24f - 0.01f)
            }
        }
    }

    @Test
    fun aLongNameKeepsItsFirstWords() {
        assertEquals("Sushil Kumar", photoName("Sushil Kumar Das"))
        assertEquals("Antara Music", photoName(" Antara  Music "))
        assertEquals("Ada", photoName("Ada"))
        assertEquals("Wolfeschlegelstein", photoName("Wolfeschlegelstein Band"))
        assertEquals("", photoName(""))
    }
}
