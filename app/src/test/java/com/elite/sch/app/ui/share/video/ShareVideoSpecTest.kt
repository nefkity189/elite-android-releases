package com.elite.sch.app.ui.share.video

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ShareVideoSpecTest {
    @Test fun frameCountMatchesDurationAndFps() {
        assertEquals(ShareVideoSpec.FRAME_COUNT, (ShareVideoSpec.DURATION * ShareVideoSpec.FPS).toInt())
    }
    @Test fun introIsFullBleedAndCardIsInsetAfterMorph() {
        val a = FrameParams.at(1.0f, 8)
        assertEquals(0f, a.boxX, 0f); assertEquals(360f, a.boxW, 0f); assertEquals(640f, a.boxH, 0f)
        val b = FrameParams.at(5.5f, 8)
        assertEquals(ShareVideoSpec.CARD_X, b.boxX, 0.01f); assertEquals(ShareVideoSpec.CARD_Y, b.boxY, 0.01f)
        assertEquals(ShareVideoSpec.CARD_W, b.boxW, 0.01f); assertEquals(ShareVideoSpec.CARD_H, b.boxH, 0.01f)
    }
    @Test fun playbackIsLinearBetweenPlay0AndPlay1() {
        assertEquals(0f, FrameParams.at(5.3f, 8).playFraction, 1e-4f)
        assertEquals(0.5f, FrameParams.at((5.3f + 24.0f) / 2, 8).playFraction, 1e-3f)
        assertEquals(1f, FrameParams.at(24.0f, 8).playFraction, 1e-4f)
    }
    @Test fun kmBubbleShowsAfterEachKmEndsAndHidesAfterCardOut() {
        val tEnd1 = 5.3f + (24.0f - 5.3f) * 1 / 8
        assertEquals(0, FrameParams.at(tEnd1 + .5f, 8).bubbleKm)
        assertTrue(FrameParams.at(tEnd1 + .5f, 8).bubbleAlpha > .9f)
        assertEquals(0f, FrameParams.at(tEnd1 + 1.95f, 8).bubbleAlpha.let { if (FrameParams.at(tEnd1 + 1.95f, 8).bubbleKm == 0) it else 0f }, 1e-4f)
        assertEquals(0f, FrameParams.at(26.5f, 8).bubbleAlpha, 0f)
    }
    @Test fun outroBarsRiseInOrderAndFinishBeforeHold() {
        val mid = FrameParams.at(27.7f, 8).barProgress
        assertTrue(mid[0] > mid[7])
        assertTrue(FrameParams.at(28.5f, 8).barProgress.all { it >= .999f })
    }
    @Test fun distanceCountEndsAtTotalBeforeStatsFinish() {
        assertEquals(1f, FrameParams.at(27.7f, 8).countProgress, 1e-4f)
        assertFalse(FrameParams.at(26.9f, 8).distAlpha > 0f)
    }
    @Test fun routeSamplingIsMonotonicAndHitsEnds() {
        val r = ShareVideoRoute(doubleArrayOf(0.0, 0.0, 0.0), doubleArrayOf(0.0, 0.001, 0.002))
        assertEquals(0.0, r.sample(0f).second, 1e-9); assertEquals(0.002, r.sample(1f).second, 1e-9)
        assertTrue(r.sample(.25f).second < r.sample(.75f).second)
    }
}
