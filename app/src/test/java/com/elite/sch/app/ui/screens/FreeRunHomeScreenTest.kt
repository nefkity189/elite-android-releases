package com.elite.sch.app.ui.screens

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.elite.sch.app.data.local.entities.WorkoutLogEntity
import com.elite.sch.app.ui.screens.plan.DateChangeDialogSection
import com.elite.sch.app.ui.screens.plan.VacationDialogSection
import com.elite.sch.app.ui.theme.EliteTheme
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w320dp-h640dp-xhdpi")
class FreeRunHomeScreenTest {
    @get:Rule val compose = createComposeRule()

    @Test fun openingFreeModeDoesNotStartRun() {
        var started = false
        compose.setContent { EliteTheme {
            FreeRunHomeScreen(emptyList(), false, { started = true }, {}, {}, {})
        } }
        compose.onNodeWithTag("free_run_home").assertExists()
        compose.onNodeWithTag("free_run_empty").assertExists()
        compose.onNodeWithText("Começar treino livre").assertIsDisplayed()
        assertFalse(started)
    }

    @Test fun historyOpensTheActualSavedActivity() {
        val log = WorkoutLogEntity(id = 7, workoutId = 11, duracaoSegundos = 600,
            distanciaMetros = 1500.0, ritmoMedioSegundos = 400.0, esforcoPercebido = 3)
        var selected: WorkoutLogEntity? = null
        compose.setContent { EliteTheme {
            FreeRunHomeScreen(listOf(log), false, {}, {}, { selected = it }, {})
        } }
        compose.onNodeWithTag("free_run_home").performScrollToNode(hasTestTag("free_run_history_7"))
        compose.onNodeWithTag("free_run_history_7").performClick()
        assertEquals(log, selected)
    }

    @Test fun deletingHistoryRequiresLongPressAndFortyPercentDrag() {
        val log = WorkoutLogEntity(id = 9, workoutId = 12, duracaoSegundos = 600,
            distanciaMetros = 1500.0, ritmoMedioSegundos = 400.0, esforcoPercebido = 3)
        var deletes = 0
        compose.setContent { EliteTheme {
            FreeRunHomeScreen(listOf(log), false, {}, {}, {}, {}, onDeleteHistory = { deletes++ })
        } }
        compose.onNodeWithTag("free_run_home").performScrollToNode(hasTestTag("free_run_history_9"))
        compose.onNodeWithTag("free_run_history_9").performTouchInput {
            down(center)
            moveBy(percentOffset(0.7f, 0f))
            up()
        }
        compose.mainClock.advanceTimeBy(300)
        assertEquals(0, deletes)
        compose.onNodeWithTag("free_run_history_9").performTouchInput {
            down(center)
            advanceEventTime(500)
            moveBy(percentOffset(0.7f, 0f))
            up()
        }
        compose.mainClock.advanceTimeBy(300)
        assertEquals(1, deletes)
    }

    @Test fun existingRunOffersResumeInsteadOfAnotherRun() {
        var resumed = false
        compose.setContent { EliteTheme {
            FreeRunHomeScreen(emptyList(), true, { fail("must resume") }, { resumed = true }, {}, {})
        } }
        compose.onNodeWithText("Retomar corrida").performClick()
        assertTrue(resumed)
    }

    @Test fun largeTextKeepsStartAndBackupReachable() {
        compose.setContent { EliteTheme {
            androidx.compose.runtime.CompositionLocalProvider(
                androidx.compose.ui.platform.LocalDensity provides androidx.compose.ui.unit.Density(1f, 1.6f)
            ) {
                FreeRunHomeScreen(emptyList(), false, {}, {}, {}, {})
            }
        } }
        compose.onNodeWithTag("free_run_home").performScrollToNode(hasTestTag("free_run_start"))
        compose.onNodeWithTag("free_run_start").assertIsDisplayed()
        compose.onNodeWithTag("free_run_home").performScrollToNode(hasText("Abrir perfil e backup"))
        compose.onNodeWithText("Abrir perfil e backup").assertIsDisplayed()
    }

    @Test fun invalidNewEndDateCannotBeConfirmed() {
        val today = LocalDate.of(2026, 11, 27)
        compose.setContent { EliteTheme {
            DateChangeDialogSection(today, today.plusWeeks(4), null, "Outros",
                { Result.failure(IllegalArgumentException("Data inválida")) }, { fail("invalid date applied") }, {})
        } }
        compose.onNodeWithTag("btn_confirm_regeneration").assertIsNotEnabled()
    }

    @Test fun vacationWithNoPreviewIsDisabledAndDoesNotCrashOnSmallScreen() {
        compose.setContent { EliteTheme {
            VacationDialogSection(LocalDate.of(2026, 11, 27), emptyList(), null,
                { _, _, _, _ -> Result.failure(IllegalArgumentException("Sem plano")) },
                { _, _, _, _, _, _ -> fail("invalid vacation applied") }, {})
        } }
        compose.onNodeWithTag("btn_confirmar_ferias").assertIsNotEnabled()
    }
}
