package com.elite.sch.app

import android.media.MediaMetadataRetriever
import androidx.test.platform.app.InstrumentationRegistry
import com.elite.sch.app.ui.screens.HOME_HERO_DURATION_MS
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeHeroVideoTest {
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
