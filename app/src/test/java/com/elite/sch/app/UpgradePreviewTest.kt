package com.elite.sch.app

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.elite.sch.app.weather.UpgradeFeatures
import com.elite.sch.app.weather.UpgradeFeatureState
import com.elite.sch.app.progression.ModeUnlockStore
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class UpgradePreviewTest {
    @Test fun previewEnablesFeaturesWithoutFirebaseOrPersistingEarnedUnlocks() {
        if (!BuildConfig.UPGRADE_PREVIEW) {
            assertFalse(UpgradeFeatures.previewEnabled)
            return
        }
        assertTrue(BuildConfig.DEBUG)
        val app = ApplicationProvider.getApplicationContext<Application>()
        val flags = app.getSharedPreferences("upgrade_features", 0).all.toMap()
        val earned = ModeUnlockStore.read(app)
        UpgradeFeatures.start(app)
        assertTrue(UpgradeFeatures.previewEnabled)
        assertEquals(UpgradeFeatureState(true, true, true, true, true), UpgradeFeatures.state.value)
        assertEquals(flags, app.getSharedPreferences("upgrade_features", 0).all)
        assertEquals(earned, ModeUnlockStore.read(app))
    }
}
