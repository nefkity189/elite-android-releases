package com.elite.sch.app

import android.net.Uri
import com.elite.sch.app.service.GarminConnect
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.elite.sch.app.data.local.DatabaseProvider
import com.elite.sch.app.data.local.entities.RunnerProfileEntity
import com.elite.sch.app.workspace.AppScreen
import com.elite.sch.app.workspace.GlobalSession
import com.elite.sch.app.workspace.WorkspaceManager
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.test.resetMain
import org.junit.Assert.assertEquals
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class)
class GarminReturnTest {
    @OptIn(ExperimentalCoroutinesApi::class)
    @Test fun hydrationDoesNotReplaceTheOAuthReturnScreen() = runBlocking {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val app = ApplicationProvider.getApplicationContext<Application>()
            val manager = WorkspaceManager(app, MutableStateFlow(GlobalSession()), scope)
            val db = DatabaseProvider.getDatabase(DatabaseProvider.MODALIDADE_5K, app)
            db.runnerProfileDao().insertProfile(RunnerProfileEntity(
                nome = "Garmin return", tempoSemCorrer = "Nunca", frequenciaExercicio = "Nada",
                tipoExercicio = "Nenhum", diasPorSemana = 3, diasSelecionadosJson = "MONDAY",
                dataInicio = "2026-12-10", totalSemanas = 8
            ))
            manager.navigateTo(AppScreen.HealthSettings)
            manager.hydrateWorkspace(DatabaseProvider.MODALIDADE_5K)
            val restored = withTimeout(10000) { manager.currentWorkspace.first { it.userName == "Garmin return" } }
            assertEquals(AppScreen.HealthSettings, restored.currentScreen)
        } finally { scope.cancel(); Dispatchers.resetMain() }
    }
    @Test fun onlyTheGarminReturnRouteIsAccepted() {
        assertTrue(GarminConnect.isReturnUri(Uri.parse("elitesch://garmin/callback")))
        assertFalse(GarminConnect.isReturnUri(null))
        assertFalse(GarminConnect.isReturnUri(Uri.parse("https://garmin/callback")))
        assertFalse(GarminConnect.isReturnUri(Uri.parse("elitesch://other/callback")))
        assertFalse(GarminConnect.isReturnUri(Uri.parse("elitesch://garmin/other")))
    }
}
