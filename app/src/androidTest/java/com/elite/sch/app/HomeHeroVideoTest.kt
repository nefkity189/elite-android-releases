package com.elite.sch.app

import android.media.MediaMetadataRetriever
import androidx.test.platform.app.InstrumentationRegistry
import com.elite.sch.app.ui.screens.HOME_HERO_DURATION_MS
import org.junit.Assert.assertTrue
import org.junit.Test
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.*
import androidx.compose.foundation.layout.height
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.elite.sch.app.ui.screens.HomeHero
import org.junit.Rule

class HomeHeroVideoTest {
    @get:Rule val compose = createComposeRule()

    @Test fun presentationCanExpandAndCloseWithoutSelectingAPlan() {
        compose.setContent { HomeHero(Modifier.height(220.dp)) }
        compose.onNodeWithText("Ver apresentação").performClick()
        compose.onNodeWithTag("home_hero_fullscreen").assertIsDisplayed()
        InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot().let { bitmap ->
            val file = java.io.File(InstrumentationRegistry.getInstrumentation().targetContext.externalCacheDir, "home-hero-fullscreen.png")
            file.outputStream().use { bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
            bitmap.recycle()
        }
        compose.onNode(hasContentDescription("Pausar vídeo") and hasAnyAncestor(hasTestTag("home_hero_fullscreen"))).performClick()
        compose.onNode(hasContentDescription("Reproduzir vídeo") and hasAnyAncestor(hasTestTag("home_hero_fullscreen"))).assertIsDisplayed()
        compose.onNodeWithContentDescription("Fechar apresentação").performClick()
        compose.onNodeWithTag("home_hero_fullscreen").assertDoesNotExist()
        compose.onNodeWithText("Ver apresentação").assertIsDisplayed()
    }
    @Test fun packagedVideoDurationMatchesChapterTimeline() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val retriever = MediaMetadataRetriever()
        try {
            context.resources.openRawResourceFd(R.raw.home_hero).use { fd ->
                retriever.setDataSource(fd.fileDescriptor, fd.startOffset, fd.length)
            }
            val duration = requireNotNull(retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)).toLong()
            assertTrue("Duração inesperada: $duration ms", kotlin.math.abs(duration - HOME_HERO_DURATION_MS) <= 250)
        } finally { retriever.release() }
    }
}
