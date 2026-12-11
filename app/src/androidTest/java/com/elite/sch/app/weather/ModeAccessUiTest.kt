package com.elite.sch.app.weather

import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.elite.sch.app.ui.components.EliteQuickLauncherBottomSheet
import com.elite.sch.app.ui.components.LongPlanAccess
import com.elite.sch.app.ui.theme.EliteTheme
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import androidx.compose.runtime.mutableStateOf
import com.elite.sch.app.ui.components.LongPlanRequirement

@RunWith(AndroidJUnit4::class)
class ModeAccessUiTest {
    @get:Rule val compose = createComposeRule()
    @Test fun longModeChecklistRefreshesAndCannotStartInterviewUntilUnlocked() {
        var selected = ""
        var dismissals = 0
        val access = mutableStateOf(LongPlanAccess(false, "", .5f, listOf(
            LongPlanRequirement("Seis corridas: 6 de 6", true),
            LongPlanRequirement("Distância contínua: 0 de 1", false))))
        compose.setContent { EliteTheme {
            EliteQuickLauncherBottomSheet(true, onDismiss = { dismissals++ }, onStartFreeRun = {},
                onStartTodayWorkout = {}, onSelectModality = { selected = it },
                longModeAccess = mapOf("plano_21k" to access.value))
        } }
        compose.onNodeWithTag("btn_menu_plano_21k").performScrollTo().performClick()
        compose.onNodeWithText("Meia maratona bloqueado").assertIsDisplayed()
        compose.onNodeWithContentDescription("Cumprido").assertIsDisplayed()
        compose.onNodeWithContentDescription("Pendente").assertIsDisplayed()
        compose.runOnIdle { assertEquals("", selected); assertEquals(0, dismissals) }
        compose.runOnIdle { access.value = LongPlanAccess(true, "") }
        compose.onNodeWithText("Meia maratona bloqueado").assertDoesNotExist()
        compose.onNodeWithTag("btn_menu_plano_21k").performScrollTo().performClick()
        compose.runOnIdle { assertEquals("plano_21k", selected); assertEquals(1, dismissals) }
    }
    @Test fun wrongUidCannotReadOrChangeProgress() = kotlinx.coroutines.runBlocking {
        val context = androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().targetContext
        val wrongUid = "not-current-" + java.util.UUID.randomUUID()
        assertNotEquals(wrongUid, com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid)
        val before = com.elite.sch.app.progression.ModeUnlockStore.read(context)
        val failure = runCatching {
            com.elite.sch.app.progression.ProgressHistoryReader.read(context, wrongUid, System.currentTimeMillis())
        }.exceptionOrNull()
        assertTrue(failure is IllegalStateException)
        assertEquals(before, com.elite.sch.app.progression.ModeUnlockStore.read(context))
    }
    @Test fun lockedTenKExplainsProgressWithoutClosingMenuOrStartingAPlan() {
        var selected = ""
        var dismissals = 0
        compose.setContent {
            EliteTheme {
                EliteQuickLauncherBottomSheet(true, onDismiss = { dismissals++ }, onStartFreeRun = {},
                    onStartTodayWorkout = {}, onSelectModality = { selected = it },
                    longModeAccess = mapOf("plano_10k" to LongPlanAccess(false, "Corridas: 3 de 6.", 0.5f)))
            }
        }
        compose.onNode(SemanticsMatcher.expectValue(SemanticsProperties.ProgressBarRangeInfo,
            ProgressBarRangeInfo(0.5f, 0f..1f))).assertExists()
        val card = compose.onNodeWithTag("btn_menu_treino_10k").performScrollTo().captureToImage().asAndroidBitmap()
        val density = androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().targetContext.resources.displayMetrics.density
        val expectedThickness = kotlin.math.round(4 * density).toInt()
        val whiteRows = (card.height - expectedThickness * 3 until card.height).count { y ->
            val pixel = card.getPixel(card.width / 4, y)
            android.graphics.Color.red(pixel) >= 250 && android.graphics.Color.green(pixel) >= 250 && android.graphics.Color.blue(pixel) >= 250
        }
        assertEquals("Espessura visual de 4dp, não os limites ampliados de acessibilidade", expectedThickness, whiteRows)
        compose.onNodeWithTag("btn_menu_treino_10k").performScrollTo().performClick()
        compose.onNodeWithText("Corridas: 3 de 6.", substring = true).assertExists()
        compose.onNodeWithText("Entendi").performClick()
        compose.onNodeWithTag("quick_launcher_bottom_sheet").assertExists()
        compose.runOnIdle { assertEquals("", selected); assertEquals(0, dismissals) }
    }
}
