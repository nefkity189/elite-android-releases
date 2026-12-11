package com.elite.sch.app

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Surface
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.elite.sch.app.data.local.entities.*
import com.elite.sch.app.generator.*
import com.elite.sch.app.ui.components.MissedWorkoutsNotice
import com.elite.sch.app.ui.theme.EliteTheme
import java.time.DayOfWeek.*
import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MissedWorkoutsUiTest {
    @get:Rule val compose = createComposeRule()
    private var applied: RecoveryChoice? = null

    private fun openNotice() {
        val today = LocalDate.now()
        val plan = PlanEntity(id = 1, status = PlanEntity.STATUS_ATIVO, acceptedAt = 1,
            dataInicio = today.minusWeeks(1).toString(), dataFim = today.plusWeeks(8).toString(),
            totalSemanas = 9, diasPorSemana = 3, etapaInicial = 1)
        val workouts = listOf(WorkoutEntity(id = 1, planId = 1, semanaIndex = 1, treinoIndexNaSemana = 1,
            etapaIndex = 1, data = today.minusDays(2).toString(), titulo = "Corrida leve", resumoEtapa = "Leve",
            passosJson = "[]", duracaoMinutos = 30, duracaoCorridaMinutos = 20))
        compose.setContent {
            EliteTheme { Surface { Box(Modifier.fillMaxSize()) {
                MissedWorkoutsNotice(plan, workouts, today, false,
                    { choice -> runCatching { MissedWorkoutRecovery.preview(plan, workouts, listOf(MONDAY, WEDNESDAY, FRIDAY), today, choice) } },
                    { preview, callback -> applied = preview.choice; callback(null) }, Modifier.align(Alignment.BottomCenter))
            } } }
        }
        compose.onNodeWithText("Revisar treinos").performClick()
    }

    @Test fun skipRequiresExplicitConfirmation() {
        openNotice()
        assertNull(applied)
        compose.onNodeWithText("Pular treinos pendentes").performScrollTo().performClick()
        compose.onNodeWithText("Confirmar ajuste").performScrollTo().performClick()
        compose.runOnIdle { assertEquals(RecoveryChoice.SKIP, applied) }
    }

    @Test fun reorganizeShowsPreviewAndCanBeCancelledWithoutChanges() {
        openNotice()
        compose.onNodeWithText("Próximos treinos").assertExists()
        compose.onNodeWithText("Agora não").performScrollTo().performClick()
        compose.runOnIdle { assertNull(applied) }
    }
}
