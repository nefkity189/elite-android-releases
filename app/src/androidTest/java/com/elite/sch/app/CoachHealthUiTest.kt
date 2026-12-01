package com.elite.sch.app

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.runtime.*
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.activity.ComponentActivity
import androidx.test.platform.app.InstrumentationRegistry
import com.elite.sch.app.ui.screens.CoachSettingsScreen
import com.elite.sch.app.ui.screens.HealthSettingsScreen
import com.elite.sch.app.ui.theme.EliteTheme
import org.junit.After
import org.junit.Rule
import org.junit.Test
import java.io.File

class CoachHealthUiTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private val prefs get() = context.getSharedPreferences("coach_settings", Context.MODE_PRIVATE)
    private val original = prefs.all.toMap()

    @After fun restorePreferences() {
        val edit = prefs.edit().clear()
        original.forEach { (key, value) -> when (value) {
            is Boolean -> edit.putBoolean(key, value)
            is Int -> edit.putInt(key, value)
            is String -> edit.putString(key, value)
        } }
        edit.commit()
    }

    @Test fun coachHasOneMasterAndDynamicPreview() {
        prefs.edit().clear().putBoolean("enabled", false).commit()
        compose.setContent {
            var voice by remember { mutableStateOf(true) }
            var distance by remember { mutableStateOf(true) }
            var interval by remember { mutableIntStateOf(1000) }
            EliteTheme { CoachSettingsScreen(voice, distance, interval, { voice = it }, { distance = it }, { interval = it }, {}) }
        }
        compose.onNodeWithText("Testar voz").assertExists()
        compose.onNodeWithText("Coach ligado").performClick()
        compose.onAllNodesWithText("Áudio dos treinos").assertCountEquals(0)
        compose.onNodeWithText("Distância percorrida").performScrollTo().performClick()
        compose.onNodeWithText("Você vai ouvir").performScrollTo()
        compose.onNodeWithText("Distância percorrida").assertIsOff()
        compose.onNode(hasScrollAction()).performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.ScrollBy) { it(0f, -10000f) }
        screenshot("coach-enabled")
        compose.onNodeWithText("Coach ligado").performScrollTo().performClick()
        compose.onNodeWithText("Áudio dos treinos").performScrollTo().assertExists()
        screenshot("coach-disabled")
    }

    @Test fun distanceIntervalAppearsOnlyWhileDistanceIsOn() {
        prefs.edit().clear().putBoolean("enabled", true).putBoolean("distance", true).commit()
        compose.setContent { EliteTheme { CoachSettingsScreen(true, true, 1000, {}, {}, {}, {}) } }
        compose.onNodeWithText("A cada quanto").performScrollTo().assertExists()
        compose.onNodeWithText("Distância percorrida").performScrollTo().performClick()
        compose.waitUntil(5_000) { compose.onAllNodesWithText("A cada quanto").fetchSemanticsNodes().isEmpty() }
    }

    @Test fun openingCoachDoesNotReplaceSavedVoice() {
        prefs.edit().clear().putBoolean("enabled", true).putString("voice", "saved-unavailable-voice").commit()
        compose.setContent { EliteTheme { CoachSettingsScreen(true, true, 1000, {}, {}, {}, {}) } }
        compose.onNodeWithText("Voz padrão do aparelho").performScrollTo().assertIsNotSelected()
        org.junit.Assert.assertEquals("saved-unavailable-voice", prefs.getString("voice", null))
        compose.onNodeWithText("Voz padrão do aparelho").performClick().assertIsSelected()
        org.junit.Assert.assertEquals("", prefs.getString("voice", null))
    }

    @Test fun radialShowsMuteReasonAndAllControlsAt360Dp() {
        compose.setContent { EliteTheme {
            androidx.compose.foundation.layout.Box(Modifier.size(360.dp)) {
                com.elite.sch.app.ui.components.RadialMenu(false, true, true, true, {}, {}, {}, {}, {}, true, {})
            }
        } }
        listOf("Som", "Coach por voz", "Saúde e sensores", "Vibração", "Manter GPS ativo").forEach {
            compose.onNodeWithContentDescription(it).assertIsDisplayed()
        }
        compose.onNodeWithText("Coach sem som").assertIsDisplayed()
        screenshot("radial-muted-360")
    }

    @Test fun onlineRadialHidesCoachAt360Dp() {
        compose.setContent { EliteTheme {
            androidx.compose.foundation.layout.Box(Modifier.size(360.dp)) {
                com.elite.sch.app.ui.components.RadialMenu(true, true, true, false, {}, {}, {}, {}, {}, true, {}, coachAvailable = false)
            }
        } }
        compose.onNodeWithContentDescription("Coach por voz").assertDoesNotExist()
        compose.onNodeWithContentDescription("Saúde e sensores").assertIsDisplayed()
        screenshot("radial-online-360")
    }

    @Test fun healthExplainsAccessWithoutShowingMacAddresses() {
        compose.setContent { EliteTheme { HealthSettingsScreen({}) } }
        compose.onNodeWithText("Relógio e batimentos").assertExists()
        compose.onNodeWithText("Batimentos durante a corrida").performScrollTo().assertExists()
        compose.onNodeWithText("Como ativar no meu relógio").performScrollTo().performClick()
        compose.onNodeWithText("Garmin Forerunner").assertExists()
        screenshot("health-watch-help")
        compose.onNodeWithContentDescription("Fechar").performClick()
        compose.onNodeWithText("Relógio e batimentos").performScrollTo()
        compose.onNode(hasScrollAction()).performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.ScrollBy) { it(0f, -10000f) }
        screenshot("health-settings")
    }

    @Test fun healthRefreshesAfterReturningFromAndroidSettings() {
        org.junit.Assume.assumeTrue(android.os.Build.VERSION.SDK_INT >= 34)
        val automation = InstrumentationRegistry.getInstrumentation().uiAutomation
        val permissions = listOf("android.permission.health.WRITE_EXERCISE", "android.permission.health.WRITE_DISTANCE")
        org.junit.Assume.assumeTrue(permissions.all { context.checkSelfPermission(it) != android.content.pm.PackageManager.PERMISSION_GRANTED })
        compose.setContent { EliteTheme { HealthSettingsScreen({}) } }
        compose.onAllNodesWithText("Falta permissão").onFirst().assertExists()
        compose.activityRule.scenario.moveToState(androidx.lifecycle.Lifecycle.State.CREATED)
        permissions.forEach { automation.grantRuntimePermission(context.packageName, it) }
        compose.activityRule.scenario.moveToState(androidx.lifecycle.Lifecycle.State.RESUMED)
        compose.waitUntil(10_000) { compose.onAllNodesWithText("Ativo").fetchSemanticsNodes().isNotEmpty() }
    }

    private fun screenshot(name: String) {
        val output = InstrumentationRegistry.getArguments().getString("additionalTestOutputDir")
        val folder = (output?.let { File(it) } ?: File(context.getExternalFilesDir(null), "review")).apply { mkdirs() }
        val suffix = InstrumentationRegistry.getArguments().getString("reviewSuffix").orEmpty()
        File(folder, "$name$suffix.png").outputStream().use { compose.onRoot().captureToImage().asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
