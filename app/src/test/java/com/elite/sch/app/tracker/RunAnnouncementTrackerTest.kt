package com.elite.sch.app.tracker

import org.junit.Assert.*
import org.junit.Test

class RunAnnouncementTrackerTest {
    private val profile = RunAnnouncementTracker.Settings(false, true, 1000)
    @Test fun legacyProfileAnnouncesOncePerKilometer() {
        val tracker = RunAnnouncementTracker()
        assertEquals(RunAnnouncementTracker.Cue.Distance(1000), tracker.update(1000.0, 400, profile))
        assertNull(tracker.update(1000.0, 401, profile))
        assertEquals(RunAnnouncementTracker.Cue.Distance(2000), tracker.update(2000.0, 800, profile))
        assertNull(tracker.update(2500.0, 1000, profile))
    }
    @Test fun coachAnnouncesEveryFiveHundredMeters() {
        val tracker = RunAnnouncementTracker()
        val coach = profile.copy(coach = true, intervalMeters = 500)
        val cues = (0..3000 step 100).mapNotNull { tracker.update(it.toDouble(), it.toLong(), coach) }
        assertEquals((500..3000 step 500).map { RunAnnouncementTracker.Cue.Distance(it) }, cues)
    }
    @Test fun coachUsesTimeWithoutDistanceOrDivisionByZero() {
        val tracker = RunAnnouncementTracker()
        val coach = profile.copy(coach = true, intervalMeters = 0)
        val cues = (0L..600L).mapNotNull { tracker.update(1000.0, it, coach) }
        assertEquals(listOf(RunAnnouncementTracker.Cue.Time(5), RunAnnouncementTracker.Cue.Time(10)), cues)
    }
    @Test fun disabledDistanceAndCompetitionRemainSilent() {
        listOf(profile.copy(coach = true, enabled = false), profile.copy(competition = true)).forEach { config ->
            val tracker = RunAnnouncementTracker()
            assertNull(tracker.update(1000.0, 300, config))
            assertNull(tracker.update(2000.0, 600, config))
        }
    }
    @Test fun toggleAndRestoreDoNotRepeatMilestones() {
        val tracker = RunAnnouncementTracker()
        tracker.update(1000.0, 300, profile)
        tracker.rebase(1250.0, 400)
        val coach = profile.copy(coach = true, intervalMeters = 500)
        assertNull(tracker.update(1250.0, 400, coach))
        assertEquals(RunAnnouncementTracker.Cue.Distance(1500), tracker.update(1500.0, 450, coach))
        val restored = RunAnnouncementTracker()
        restored.rebase(1750.0, 500)
        assertNull(restored.update(1750.0, 500, coach))
        assertEquals(RunAnnouncementTracker.Cue.Distance(2000), restored.update(2000.0, 600, coach))
    }
    @Test fun pausedElapsedTimeDoesNotAdvanceAnnouncements() {
        val tracker = RunAnnouncementTracker()
        val coach = profile.copy(coach = true, intervalMeters = 0)
        assertNull(tracker.update(0.0, 299, coach))
        repeat(600) { assertNull(tracker.update(0.0, 299, coach)) }
        assertEquals(RunAnnouncementTracker.Cue.Time(5), tracker.update(0.0, 300, coach))
    }
    @Test fun profileIntervalsAndCoachKilometersAreIndependent() {
        for (config in listOf(profile.copy(intervalMeters = 500), profile.copy(intervalMeters = 2000), profile.copy(coach = true))) {
            val tracker = RunAnnouncementTracker()
            val cues = (0..3000 step 100).mapNotNull { tracker.update(it.toDouble(), it.toLong(), config) }
            assertEquals((config.intervalMeters..3000 step config.intervalMeters).map { RunAnnouncementTracker.Cue.Distance(it) }, cues)
        }
    }
    @Test fun restoreTimeAndSwitchBackToProfileWithoutRepetition() {
        val tracker = RunAnnouncementTracker()
        val timed = profile.copy(coach = true, intervalMeters = 0)
        tracker.rebase(1500.0, 450)
        assertNull(tracker.update(1500.0, 450, timed))
        assertEquals(RunAnnouncementTracker.Cue.Time(10), tracker.update(1900.0, 600, timed))
        tracker.rebase(1900.0, 600)
        assertNull(tracker.update(1900.0, 600, profile))
        assertEquals(RunAnnouncementTracker.Cue.Distance(2000), tracker.update(2000.0, 620, profile))
    }
}
