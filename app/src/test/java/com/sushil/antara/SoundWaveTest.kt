package com.sushil.antara

import com.sushil.antara.ui.components.soundWaveBars
import com.sushil.antara.ui.components.soundWaveLevel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SoundWaveTest {
    @Test
    fun everyBarStaysWithinItsHeight() {
        for (count in listOf(2, 9, 27, 130)) for (i in 0 until count) for (tick in 0..600) {
            assertTrue(soundWaveLevel(i, count, tick / 10f) in 0f..1f)
        }
    }

    @Test
    fun theWaveTapersToBothEnds() {
        for (tick in 0..100) {
            assertEquals(0f, soundWaveLevel(0, 27, tick / 5f), 0.001f)
            assertEquals(0f, soundWaveLevel(26, 27, tick / 5f), 0.001f)
        }
    }

    @Test
    fun noRoomMeansNoBars() {
        assertEquals(0, soundWaveBars(-5f, 8f))
        assertEquals(0, soundWaveBars(100f, 0f))
        assertEquals(11, soundWaveBars(80f, 8f))
        assertEquals(0f, soundWaveLevel(0, 1, 1f), 0f)
    }
}
