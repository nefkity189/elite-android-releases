package com.elite.sch.app.data.competition

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CompetitionLocalSessionTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Test fun pruneKeepsRecentAndRemovesOld() {
        val prefs = context.getSharedPreferences("competition_archived_sessions", Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        prefs.edit().clear().putString("old", "{\"archivedAt\":${now - 31L * 86400000}}")
            .putString("recent", "{\"archivedAt\":$now}").commit()
        CompetitionSync.pruneArchivedSessions(context)
        assertFalse(prefs.contains("old"))
        assertTrue(prefs.contains("recent"))
    }

    @Test fun newRaceClearsRejectedFlag() {
        val prefs = context.getSharedPreferences("competition_sync", Context.MODE_PRIVATE)
        prefs.edit().clear().putString("mission", "old").putBoolean("finishRejected", true).commit()
        CompetitionSync.resetForNewRace(prefs, "new", "runner", 7L, 2500, 0f, 0L, 1L, 2L)
        assertEquals("new", prefs.getString("mission", null))
        assertFalse(prefs.contains("finishRejected"))
    }
}
