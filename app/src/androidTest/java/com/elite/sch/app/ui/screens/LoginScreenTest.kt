package com.elite.sch.app.ui.screens

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import com.elite.sch.app.account.AuthState
import com.elite.sch.app.ui.theme.EliteTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import androidx.test.ext.junit.runners.AndroidJUnit4

@RunWith(AndroidJUnit4::class)
class LoginScreenTest {
    @get:Rule val composeRule = createComposeRule()

    @Test fun emailLoginValidatesAndUsesExistingCallback() {
        var credentials: Pair<String, String>? = null
        composeRule.setContent {
            EliteTheme {
                EmailSignInDialog(AuthState.SignedOut, { email, password -> credentials = email to password }, {})
            }
        }
        composeRule.mainClock.advanceTimeBy(300)
        composeRule.onNodeWithText("Entrar").assertIsNotEnabled()
        composeRule.onNodeWithText("E-mail").performTextInput("review@example.com")
        composeRule.onNodeWithText("Senha").performTextInput("test-only-password")
        composeRule.mainClock.advanceTimeBy(300)
        composeRule.onNodeWithText("Entrar").performClick()
        assertEquals("review@example.com" to "test-only-password", credentials)
        composeRule.mainClock.advanceTimeBy(300)
        composeRule.onNodeWithText("test-only-password").assertDoesNotExist()
    }
}
