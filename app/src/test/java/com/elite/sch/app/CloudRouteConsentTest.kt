package com.elite.sch.app

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.elite.sch.app.data.cloud.CloudPlanCodec
import com.elite.sch.app.data.cloud.CloudPlanSync
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class CloudRouteConsentTest {
    @Test fun plansAskUntilAuthorizedAndClearingDataRequiresConsentAgain() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val prefs = app.getSharedPreferences("cloud_plans", 0)
        prefs.edit().clear().commit()
        CloudPlanCodec.modalities.forEach { assertTrue(CloudPlanSync.requiresRouteConsent(app, "runner", it)) }
        assertFalse(CloudPlanSync.requiresRouteConsent(app, "runner", "livre"))
        assertFalse(CloudPlanSync.requiresRouteConsent(app, null, "plano_5k"))
        assertFalse(CloudPlanSync.requiresRouteConsent(app, "runner", "plano_5k", localOnlyForSession = true))
        assertFalse(prefs.getBoolean("runner.routes", false))
        assertTrue(CloudPlanSync.requiresRouteConsent(app, "runner", "plano_5k"))
        prefs.edit().putBoolean("runner.routes", true).commit()
        CloudPlanCodec.modalities.forEach { assertFalse(CloudPlanSync.requiresRouteConsent(app, "runner", it)) }
        assertTrue(CloudPlanSync.requiresRouteConsent(app, "another", "plano_5k"))
        CloudPlanSync.afterClear(app, emptyList(), user = "runner")
        assertFalse(prefs.contains("runner.routes"))
        assertFalse(CloudPlanSync.routesEnabled.value)
        CloudPlanCodec.modalities.forEach { assertTrue(CloudPlanSync.requiresRouteConsent(app, "runner", it)) }
    }
}
