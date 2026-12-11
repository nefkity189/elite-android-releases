package com.elite.sch.app

import android.app.Application
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.assertIsNotEnabled
import com.elite.sch.app.account.*
import com.elite.sch.app.ui.screens.AccountDataScreen
import com.elite.sch.app.ui.theme.EliteTheme
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class)
class AccountDeletionRequestTest {
    @get:Rule val compose = createComposeRule()

    @Test fun nativeDeletionRequiresAcknowledgementAndNeverOpensBrowser() {
        var opened: String? = null
        var signedOut = false
        var requested: String? = null
        var requests = 0
        compose.setContent {
            CompositionLocalProvider(LocalUriHandler provides object : UriHandler {
                override fun openUri(uri: String) { opened = uri }
            }) {
                EliteTheme {
                    AccountDataScreen(
                        account = UserAccount("runner", "Atleta", "runner@example.com"),
                        userName = "Atleta", photoPath = null, birthDate = null, dialog = AccountDialog.None,
                        onBack = {}, onSave = { _, _, _ -> }, onPickUf = {}, onRequestSignOut = {},
                        onSignOut = { signedOut = true }, onDismissDialog = {}, onUfConfirm = {},
                        onDeleteAccount = { requested = it; requests++ })
                }
            }
        }
        compose.onNodeWithTag("acct.in.delete.request").performClick()
        compose.onNodeWithTag("acct.delete.password").assertDoesNotExist()
        compose.onNodeWithText("Confirmar identidade com Google").assertDoesNotExist()
        compose.onNodeWithText("Confirmar identidade com senha").assertDoesNotExist()
        compose.onNodeWithTag("acct.delete.confirm").assertIsNotEnabled()
        compose.runOnIdle { assertNull(requested) }
        compose.onNodeWithTag("acct.delete.ack").performScrollTo().performClick()
        compose.onNodeWithTag("acct.delete.confirm").performScrollTo().performClick()
        compose.waitForIdle()
        compose.runOnIdle {
            assertEquals("runner", requested)
            assertEquals(1, requests)
            assertNull(opened)
            assertFalse(signedOut)
        }
    }

    @Test fun failedRequestKeepsConfirmationInAppAndDoesNotSignOut() {
        var signedOut = false
        compose.setContent {
            EliteTheme {
                AccountDataScreen(
                    account = UserAccount("runner", "Atleta", "runner@example.com"),
                    userName = "Atleta", photoPath = null, birthDate = null, dialog = AccountDialog.None,
                    onBack = {}, onSave = { _, _, _ -> }, onPickUf = {}, onRequestSignOut = {},
                    onSignOut = { signedOut = true }, onDismissDialog = {}, onUfConfirm = {},
                    onDeleteAccount = { throw java.io.IOException("private technical detail") })
            }
        }
        compose.onNodeWithTag("acct.in.delete.request").performClick()
        compose.onNodeWithTag("acct.delete.ack").performScrollTo().performClick()
        compose.onNodeWithTag("acct.delete.confirm").performScrollTo().performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("acct.delete.error").assertExists()
        compose.runOnIdle { assertFalse(signedOut) }
    }
}
