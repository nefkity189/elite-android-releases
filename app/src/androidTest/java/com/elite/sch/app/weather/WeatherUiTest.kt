package com.elite.sch.app.weather

import android.graphics.Bitmap
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.elite.sch.app.ui.theme.EliteTheme
import com.elite.sch.app.ui.screens.WeatherWorkoutNotice
import androidx.compose.runtime.*
import org.junit.Assert.assertEquals
import java.io.File
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class WeatherUiTest {
    @get:Rule val composeRule = createComposeRule()

    @Test fun easingIsAnExplicitActionAndNoticeCanBeDismissed() {
        var requests = 0
        val now = System.currentTimeMillis()
        composeRule.setContent {
            var dismissed by remember { mutableStateOf(false) }
            EliteTheme {
                if (!dismissed) Box(Modifier.padding(16.dp)) {
                    WeatherWorkoutNotice(CachedWeather(WeatherReading(now, 28.0, 90.0, 2.0), now + 600_000),
                        onEase = { requests++ }, onDismiss = { dismissed = true })
                }
            }
        }
        composeRule.mainClock.advanceTimeBy(300)
        composeRule.runOnIdle { assertEquals(0, requests) }
        composeRule.onNodeWithTag("btn_aliviar_treino").assertHeightIsAtLeast(48.dp).performClick()
        composeRule.runOnIdle { assertEquals(1, requests) }
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        File(context.externalCacheDir, "upgrade-weather-notice.png").outputStream().use {
            composeRule.onNodeWithTag("card_clima_hoje").captureToImage().asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it)
        }
        composeRule.onNodeWithTag("btn_dispensar_clima").performClick()
        composeRule.mainClock.advanceTimeBy(300)
        composeRule.onNodeWithTag("card_clima_hoje").assertDoesNotExist()
        composeRule.runOnIdle { assertEquals(1, requests) }
    }

    @Test fun weatherShowsHumidityAndExplainsItsLimitsWithAccessibleTouchTarget() {
        val now = System.currentTimeMillis()
        composeRule.setContent {
            EliteTheme {
                Box(Modifier.padding(16.dp)) {
                    WeatherChip(CachedWeather(WeatherReading(now, 28.0, 90.0, 2.0), now + 600_000))
                }
            }
        }
        composeRule.mainClock.advanceTimeBy(300)
        composeRule.onNodeWithTag("weather_chip").assertIsDisplayed().assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithText("90%", substring = true).assertIsDisplayed()
        composeRule.onNodeWithTag("weather_chip").performClick()
        composeRule.mainClock.advanceTimeBy(300)
        composeRule.onNodeWithText("WeatherAPI.com", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("nem garante segurança", substring = true).assertIsDisplayed()
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        File(context.externalCacheDir, "upgrade-weather-details.png").outputStream().use {
            composeRule.onNode(isDialog()).captureToImage().asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it)
        }
        composeRule.onNodeWithText("Entendi").performClick()
        composeRule.mainClock.advanceTimeBy(300)
        composeRule.onNodeWithText("Clima para sua corrida").assertDoesNotExist()
    }
}
