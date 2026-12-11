package com.elite.sch.app

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.elite.sch.app.generator.GeneratedPlan
import com.elite.sch.app.generator.PersonalizedPlanGenerator
import com.elite.sch.app.ui.screens.PlanPreviewScreen
import com.elite.sch.app.ui.screens.TrainingInterviewScreen
import com.elite.sch.app.ui.theme.EliteTheme
import java.io.File
import java.time.DayOfWeek.*
import java.time.LocalDate
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TrainingInterviewUiTest {
    @get:Rule val compose = createComposeRule()

    @Test fun interview25k() = completeInterview("plano_2_5k", "2,5 km")
    @Test fun interview5k() = completeInterview("plano_5k", "5 km")
    @Test fun interview10k() = completeInterview("plano_10k", "10 km")

    @Test fun tenKMinimumAndAnnualMaximumAreLocked() {
        compose.setContent {
            EliteTheme {
                Surface {
                    TrainingInterviewScreen("plano_10k", listOf(MONDAY, WEDNESDAY, FRIDAY), LocalDate.now(), 3,
                        {}, {}, {}, {}, {}, null)
                }
            }
        }
        repeat(4) { compose.onNodeWithText("Continuar").performScrollTo().performClick() }
        compose.onNodeWithText("Diminuir").assertIsNotEnabled()
        compose.onNodeWithText("Escolher 1 ano (52 semanas)").performScrollTo().performClick()
        compose.onNodeWithText("52 semanas").assertExists()
        compose.onNodeWithText("Aumentar").assertIsNotEnabled()
    }

    private fun completeInterview(modality: String, distance: String) {
        compose.setContent {
            var plan by remember { mutableStateOf<GeneratedPlan?>(null) }
            var days by remember { mutableStateOf(listOf(MONDAY, WEDNESDAY, FRIDAY)) }
            var count by remember { mutableIntStateOf(3) }
            var start by remember { mutableStateOf(LocalDate.now()) }
            EliteTheme {
                Surface {
                    if (plan != null) PlanPreviewScreen(generatedPlan = plan, onStartPlanClick = {}, onBackClick = {})
                    else TrainingInterviewScreen(modality, days, start, count,
                        onDaysCount = { count = it }, onDayToggle = { day -> days = if (day in days) days - day else days + day },
                        onStart = { start = it }, onGenerate = { plan = PersonalizedPlanGenerator.generate(it, modality, start, days) },
                        onBack = {}, error = null)
                }
            }
        }
        repeat(5) { compose.onNodeWithText("Continuar").performScrollTo().performClick() }
        compose.onNodeWithText("Revisar meu plano").performClick()
        compose.onNodeWithText("Gerar meu plano").performScrollTo().performClick()
        compose.onNodeWithText("Prévia do seu plano").assertIsDisplayed()
        compose.onNodeWithText("Meta $distance:", substring = true).assertExists()
        val context = ApplicationProvider.getApplicationContext<Context>()
        File(context.cacheDir, "interview-$modality.png").outputStream().use { output ->
            requireNotNull(InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot())
                .compress(Bitmap.CompressFormat.PNG, 100, output)
        }
    }
}
