package com.elite.sch.app

import android.app.Application
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.elite.sch.app.account.UserAccount
import com.elite.sch.app.ui.components.account.AccountSummaryCard
import com.elite.sch.app.ui.screens.AppearanceScreen
import com.elite.sch.app.ui.theme.EliteAppearance
import com.elite.sch.app.ui.theme.EliteTheme
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class)
class ProfileAppearanceTest {
    @get:Rule val compose = createComposeRule()

    @After fun resetAppearance() {
        EliteAppearance.accentKey = "musgo"
        EliteAppearance.pureBlack = false
    }

    @Test fun summaryCardOpensAccountDataAndHidesStateWarningWhenUfIsSet() {
        var opened = false
        compose.setContent {
            EliteTheme {
                AccountSummaryCard(UserAccount("u", "Rodrigo Schmoeller", "r@example.com", uf = "MS"), null, { opened = true }, {})
            }
        }
        compose.onNodeWithTag("acct.in.open").performClick()
        compose.onNodeWithTag("acct.in.uf").assertDoesNotExist()
        compose.runOnIdle { assertTrue(opened) }
    }

    @Test fun summaryCardWithoutUfStillOffersTheStateChoice() {
        var picked = false
        compose.setContent {
            EliteTheme {
                AccountSummaryCard(UserAccount("u", "Rodrigo Schmoeller", "r@example.com"), null, {}, { picked = true })
            }
        }
        compose.onNodeWithTag("acct.in.uf").performClick()
        compose.runOnIdle { assertTrue(picked) }
    }

    @Test fun choosingAnAccentChangesTheWholeAppAndResetRestoresTheDefault() {
        compose.setContent { EliteTheme { AppearanceScreen(onBack = {}) } }
        compose.onNodeWithTag("accent_azul").performScrollTo().performClick()
        compose.runOnIdle { assertEquals("azul", EliteAppearance.accentKey) }
        compose.onNodeWithTag("appearance_bg_black").performScrollTo().performClick()
        compose.runOnIdle { assertTrue(EliteAppearance.pureBlack) }
        compose.onNodeWithTag("appearance_reset").performClick()
        compose.runOnIdle {
            assertEquals("musgo", EliteAppearance.accentKey)
            assertEquals(false, EliteAppearance.pureBlack)
        }
    }
}
