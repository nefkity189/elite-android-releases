package com.elite.sch.app.tracker

import org.junit.Assert.*
import org.junit.Test

class CoachEngineTest {
    @Test fun weatherBriefingOnlyAdjustsAnExistingPaceAndDoesNotInventForecast() {
        assertTrue(CoachEngine.weatherBriefing("Leve", 32.0, 360).contains("6 minutos e 23 segundos"))
        assertTrue(CoachEngine.weatherBriefing("Leve", null, null).contains("indisponível"))
        assertTrue(CoachEngine.weatherBriefing("Leve", 32.0, null).contains("Sem ritmo"))
    }
    @Test fun summaryDoesNotInventPaceWithoutDistance() {
        assertTrue(CoachEngine.spokenSummary(300, 0.0).contains("insuficientes"))
        assertTrue(CoachEngine.spokenSummary(318, 1000.0).contains("5 minutos e 18 segundos por quilômetro"))
        assertTrue(CoachEngine.spokenSummary(0, Double.NaN).contains("insuficientes"))
        assertTrue(CoachEngine.spokenSummary(0, 1000.0).contains("insuficientes"))
    }
    @Test fun openingOnlyUsesKnownNameAndValidHistory() {
        assertTrue(CoachEngine.opening("Ana Silva", "Leve", 2300.0).contains("Ana"))
        assertTrue(CoachEngine.opening("Ana", "Leve", 2300.0).contains("2 quilômetros completos"))
        assertFalse(CoachEngine.opening("", "Leve", null).contains("último treino"))
        assertFalse(CoachEngine.opening("Ana", "Leve", Double.NaN).contains("último treino"))
    }
    @Test fun stepAndWeatherAreDeliveredBeforeOtherAnnouncements() {
        val queue=CoachSpeechQueue()
        queue.offer(CoachSpeech("km",CoachPriority.DISTANCE))
        queue.offer(CoachSpeech("weather",CoachPriority.WEATHER))
        queue.offer(CoachSpeech("step",CoachPriority.STEP))
        queue.offer(CoachSpeech("health",CoachPriority.HEALTH))
        assertEquals("step",queue.next()?.text)
        assertEquals("weather",queue.next()?.text)
        assertEquals("health",queue.next()?.text)
        assertEquals("km",queue.next()?.text)
        assertNull(queue.next())
    }
    @Test fun queuedSpeechIsNeverDroppedOrDeduplicated() {
        val queue=CoachSpeechQueue()
        assertTrue(queue.offer(CoachSpeech("km",CoachPriority.DISTANCE)))
        assertTrue(queue.offer(CoachSpeech("km",CoachPriority.DISTANCE)))
        assertTrue(queue.offer(CoachSpeech("stop",CoachPriority.SAFETY)))
        assertEquals("stop",queue.next()?.text)
        assertEquals("km",queue.next()?.text)
        assertEquals("km",queue.next()?.text)
        assertNull(queue.next())
    }
    @Test fun eachToneAvoidsTheThreeMostRecentPhrases() {
        CoachTone.entries.forEach { tone -> CoachEvent.entries.forEach { event ->
            val engine=CoachEngine()
            val phrases=(1..50).map { engine.phrase(event,tone) }
            phrases.windowed(4).forEach { assertEquals(4,it.distinct().size) }
        } }
    }
    @Test fun painAlwaysOverridesEncouragement() {
        assertTrue(CoachEngine.feedback(1,true).contains("Interrompa"))
        assertTrue(CoachEngine.briefing("Treino",pain=true).contains("Pare"))
    }
}
