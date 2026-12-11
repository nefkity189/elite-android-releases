package com.elite.sch.app

import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.elite.sch.app.ui.screens.TrainingInterviewScreen
import com.elite.sch.app.ui.theme.EliteTheme
import java.time.DayOfWeek.*
import java.time.LocalDate
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LongDistanceInterviewUiTest {
    @get:Rule val compose = createComposeRule()

    @Test fun marathonAllowsFiveDaysAndRequiresRestAfterLongRun() {
        interview("plano_42k")
        repeat(4) { next() }
        compose.onNodeWithText("Mínimo para este modo: 16 semanas.", substring = true).assertExists()
        next()
        compose.onNodeWithText("4 de 4").assertExists()
        compose.onNodeWithTag("days_minus").assertIsNotEnabled()
        compose.onNodeWithTag("days_plus").performScrollTo().performClick()
        compose.onNodeWithText("5 de 5").assertExists()
        compose.onNodeWithTag("days_plus").assertIsNotEnabled()
        // Tuesday is initially the long day, followed by a selected Wednesday.
        compose.onNodeWithText("Revisar meu plano").performScrollTo().performClick()
        compose.onNodeWithText("Gerar meu plano").performScrollTo().assertIsNotEnabled()
        compose.onNodeWithText("domingo").performScrollTo().performClick()
        compose.onNodeWithText("Gerar meu plano").performScrollTo().assertIsEnabled()
    }

    @Test fun halfMarathonCanReselectAnAdjacentDay() {
        interview("plano_21k")
        repeat(5) { next() }
        compose.onNodeWithTag("days_plus").performScrollTo().performClick()
        compose.onNodeWithText("4 de 4").assertExists()
        compose.onNodeWithTag("day_toggle_SUNDAY").performScrollTo().performClick()
        compose.onNodeWithText("3 de 4").assertExists()
        compose.onNodeWithTag("day_toggle_SUNDAY").performClick()
        compose.onNodeWithText("4 de 4").assertExists()
        compose.onNodeWithTag("days_plus").assertIsNotEnabled()
    }

    @Test fun ultraClampsInitialCountToFourAndUsesTwentyWeekMinimum() {
        interview("plano_50k")
        repeat(4) { next() }
        compose.onNodeWithText("Mínimo para este modo: 20 semanas.", substring = true).assertExists()
        next()
        compose.onNodeWithText("4 de 4").assertExists()
        compose.onNodeWithTag("days_minus").assertIsNotEnabled()
    }

    private fun next() = compose.onNodeWithText("Continuar").performScrollTo().performClick()

    private fun interview(mode: String) {
        compose.setContent {
            var count by remember { mutableIntStateOf(3) }
            var days by remember { mutableStateOf(listOf(TUESDAY, THURSDAY, SUNDAY)) }
            EliteTheme {
                Surface {
                    TrainingInterviewScreen(mode, days, LocalDate.now(), count,
                        onDaysCount = {
                            count = it
                            days = when (it) {
                                5 -> listOf(TUESDAY, WEDNESDAY, THURSDAY, SATURDAY, SUNDAY)
                                4 -> listOf(TUESDAY, THURSDAY, SATURDAY, SUNDAY)
                                else -> listOf(TUESDAY, THURSDAY, SUNDAY)
                            }
                        },
                        onDayToggle = { days = if (it in days) days - it else days + it },
                        onStart = {}, onGenerate = {}, onBack = {}, error = null,
                        initial = com.elite.sch.app.generator.TrainingInterview(longDay = TUESDAY))
                }
            }
        }
        compose.onNodeWithText("Continuar").performScrollTo().assertIsNotEnabled()
        compose.onNodeWithText("Dor atual, sintomas ou restrição médica").performScrollTo().performClick()
        compose.onNodeWithText("Continuar").performScrollTo().assertIsNotEnabled()
        compose.onNodeWithText("Sem dor atual ou restrição").performScrollTo().performClick()
    }
}
