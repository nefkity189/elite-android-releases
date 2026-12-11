package com.elite.sch.app

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import com.elite.sch.app.ui.components.CloudRouteConsentDialog
import com.elite.sch.app.ui.theme.EliteTheme
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class CloudRouteConsentUiTest {
    @get:Rule val compose = createComposeRule()
    @Test fun consentIsExplicitAndLocalTrainingRemainsAvailable() {
        var authorizations = 0
        var local = 0
        compose.setContent { EliteTheme { CloudRouteConsentDialog({ authorizations++ }, { local++ }, {}) } }
        compose.onNodeWithText("Salvar seus trajetos na nuvem?").assertIsDisplayed()
        compose.onNodeWithText("meia maratona", substring = true).assertExists()
        compose.runOnIdle { assertEquals(0, authorizations); assertEquals(0, local) }
        compose.onNodeWithText("Apenas no aparelho").performClick()
        compose.runOnIdle { assertEquals(0, authorizations); assertEquals(1, local) }
        compose.onNodeWithText("Autorizar e continuar").performClick()
        compose.runOnIdle { assertEquals(1, authorizations) }
    }
}
