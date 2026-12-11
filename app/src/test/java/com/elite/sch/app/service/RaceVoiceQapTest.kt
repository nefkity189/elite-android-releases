package com.elite.sch.app.service

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RaceVoiceQapTest {
    @Test fun matchesCallSignAndSpelledOutSpeech() {
        assertTrue(containsQap("QAP, QAP, QAP"))
        assertTrue(containsQap("quê a pê"))
        assertTrue(containsQap("Q A P"))
    }

    @Test fun ignoresFragmentsAndSimilarWords() {
        assertFalse(containsQap("capacidade"))
        assertFalse(containsQap("a pé"))
        assertFalse(containsQap(""))
    }
}
