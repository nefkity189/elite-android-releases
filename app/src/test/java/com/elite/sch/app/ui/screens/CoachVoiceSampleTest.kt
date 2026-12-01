package com.elite.sch.app.ui.screens

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.elite.sch.app.R
import com.elite.sch.app.tracker.CoachPhrases
import com.elite.sch.app.backup.validHealthBackupSetting
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class CoachVoiceSampleTest {
    private val context get() = ApplicationProvider.getApplicationContext<Context>()
    @Test fun previewUsesTheSamePhrasesAsTheService() {
        assertEquals(CoachPhrases.distance(context, "500 metros", 5, 40, 5, 40) + CoachPhrases.heartRate(142), CoachPhrases.sample(context, true, 500, false, false, false, false, false))
        assertEquals(CoachPhrases.time(5L, "800 metros") + CoachPhrases.heartRate(142), CoachPhrases.sample(context, true, 0, false, false, false, false, false))
        assertEquals(context.getString(R.string.voice_step_run) + ".", CoachPhrases.sample(context, false, 500, true, false, false, false, false))
        assertEquals(CoachPhrases.slower, CoachPhrases.sample(context, false, 500, false, true, false, false, false))
    }
    @Test fun legacyPreviewUsesCommonDistancePhrase() {
        assertEquals(CoachPhrases.distance(context, "1 quilômetro", 5, 40, 5, 40), CoachPhrases.sample(context, true, 1000, false, false, false, false, false, legacy = true))
    }
    @Test fun silenceWhenNoTopicEnabled() {
        assertEquals(CoachPhrases.silence, CoachPhrases.sample(context, false, 1000, false, false, false, false, false))
    }
    @Test fun healthBackupNeverImportsPermissionsOrBluetoothAddresses() {
        assertTrue(validHealthBackupSetting("saveWorkouts", false))
        assertTrue(validHealthBackupSetting("maxHeartRate", 190))
        assertFalse(validHealthBackupSetting("synced-livre-12-123456", true))
        assertFalse(validHealthBackupSetting("granted", true))
        assertFalse(validHealthBackupSetting("address", "AA:BB:CC:DD:EE:FF"))
        assertFalse(validHealthBackupSetting("maxHeartRate", 999))
    }
}
