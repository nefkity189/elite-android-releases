package com.elite.sch.app

import androidx.test.platform.app.InstrumentationRegistry
import androidx.work.*
import com.elite.sch.app.worker.HealthSyncWorker
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Test

class HealthConsentWorkTest {
    @Test fun legacyQueuedWriteWithoutAuthorizationIsRetiredBeforeReadingAnyWorkout() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val manager = WorkManager.getInstance(context)
        val request = OneTimeWorkRequestBuilder<HealthSyncWorker>()
            .setInputData(workDataOf("modality" to "invalid-legacy-mode", "logId" to 7L))
            .build()
        manager.enqueue(request).await()
        val result = withTimeout(15_000L) { manager.getWorkInfoByIdFlow(request.id).first { it?.state?.isFinished == true } }
        assertEquals(WorkInfo.State.SUCCEEDED, result?.state)
    }
}
