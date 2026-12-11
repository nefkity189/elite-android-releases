package com.elite.sch.app.weather

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.elite.sch.app.ui.components.EliteQuickLauncherBottomSheet
import com.elite.sch.app.ui.components.LongPlanAccess
import com.elite.sch.app.ui.screens.GoalSelectionScreen
import com.elite.sch.app.ui.theme.EliteTheme
import com.elite.sch.app.ui.theme.Background
import com.elite.sch.app.ui.theme.Text as TextColor
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class UpgradeVisualPreviewTest {
    @get:Rule val compose = createComposeRule()
    private val locks = mapOf(
        "plano_21k" to LongPlanAccess(false, "Corrida contínua de 10 km nas últimas 12 semanas: 0 de 1."),
        "plano_42k" to LongPlanAccess(false, "Corrida contínua de 21 km nas últimas 16 semanas: 0 de 1."),
        "plano_50k" to LongPlanAccess(false, "Corrida contínua de 42 km nas últimas 24 semanas: 0 de 1."))

    @Test fun lockedModesExplainRequirementsAndDoNotStartAPlan() {
        var selected = ""
        var freeRuns = 0
        val now = System.currentTimeMillis()
        compose.setContent {
            EliteTheme {
                Column(Modifier.fillMaxSize().background(Background).statusBarsPadding()) {
                    Text("PRÉVIA VISUAL · DADOS DE EXEMPLO", Modifier.padding(12.dp), color = TextColor,
                        style = androidx.compose.material3.MaterialTheme.typography.labelMedium)
                    WeatherChip(CachedWeather(WeatherReading(now, 28.0, 90.0, 2.0), now + 600_000), Modifier.padding(horizontal = 12.dp))
                    Box(Modifier.weight(1f)) {
                        GoalSelectionScreen({ selected = it }, { freeRuns++ }, {}, false, locks)
                    }
                }
            }
        }
        compose.onNodeWithText("Toque para escolher seu treino").performClick()
        compose.onNodeWithTag("btn_goal_plano_50k").performScrollTo().assertHeightIsAtLeast(80.dp)
        screenshot("elite-preview-modes.png")
        compose.onNodeWithTag("btn_goal_plano_21k").performScrollTo().performClick()
        compose.onNodeWithText("Meia maratona bloqueado").assertExists()
        compose.onNodeWithText("0 de 1", substring = true).assertExists()
        compose.runOnIdle { assertEquals("", selected) }
        compose.onNodeWithText("Começar corrida livre").performClick()
        compose.runOnIdle { assertEquals(1, freeRuns) }
    }

    @Test fun eligibleModeClosesMenuAndSelectsTheOriginalDatabaseId() {
        var selected = ""
        var dismissals = 0
        compose.setContent {
            EliteTheme {
                EliteQuickLauncherBottomSheet(true, onDismiss = { dismissals++ }, onStartFreeRun = {},
                    onStartTodayWorkout = {}, onSelectModality = { selected = it },
                    longModeAccess = locks + ("plano_21k" to LongPlanAccess(true, "")))
            }
        }
        compose.onNodeWithTag("btn_menu_plano_50k").performScrollTo().assertHeightIsEqualTo(96.dp)
        screenshot("elite-preview-menu.png")
        compose.onNodeWithTag("btn_menu_plano_21k").performScrollTo().performClick()
        compose.runOnIdle { assertEquals("plano_21k", selected); assertEquals(1, dismissals) }
    }

    @Test fun originalScreenDoesNotShowUnreleasedModesByDefault() {
        compose.setContent { EliteTheme { GoalSelectionScreen({}, {}, {}, false) } }
        compose.onNodeWithTag("btn_goal_treino_10k").assertDoesNotExist()
        compose.onNodeWithTag("home_hero_touch").performClick()
        compose.onNodeWithTag("btn_goal_treino_10k").assertExists()
        compose.onNodeWithTag("btn_goal_plano_21k").assertDoesNotExist()
    }

    private fun screenshot(name: String) {
        compose.waitForIdle()
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        File(instrumentation.targetContext.externalCacheDir, name).outputStream().use {
            requireNotNull(instrumentation.uiAutomation.takeScreenshot()).compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }
}
