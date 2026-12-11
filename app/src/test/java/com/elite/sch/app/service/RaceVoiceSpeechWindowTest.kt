package com.elite.sch.app.service

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RaceVoiceSpeechWindowTest {
    @Test fun speechKeepsMusicDuckedBrieflyAfterSilence() {
        val window = RaceVoiceSpeechWindow()
        assertFalse(window.speaking(100))
        window.update(0.019, 100)
        assertFalse(window.speaking(100))
        window.update(0.02, 200)
        assertTrue(window.speaking(1400))
        assertFalse(window.speaking(1401))
    }
}
