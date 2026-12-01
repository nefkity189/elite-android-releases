package com.elite.sch.app

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Rule
import org.junit.Test

class HealthPrivacyUiTest {
    @get:Rule val compose = createAndroidComposeRule<HealthPrivacyActivity>()
    @Test fun rationaleIsReadableWithoutOpeningABrowser() {
        compose.onNodeWithText("Seus dados no Health Connect").assertExists()
        compose.onNodeWithText("Ler política completa").performScrollTo().assertExists()
        compose.onNodeWithText("Voltar").assertExists()
    }
}
