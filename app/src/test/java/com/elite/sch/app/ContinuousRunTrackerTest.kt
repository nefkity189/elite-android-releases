package com.elite.sch.app

import com.elite.sch.app.tracker.ContinuousRunTracker
import org.junit.Assert.*
import org.junit.Test

class ContinuousRunTrackerTest {
    @Test fun onlyAcceptedRunSegmentsCountAndFirstDeltaReanchors() {
        val tracker = ContinuousRunTracker()
        tracker.acceptedFix(1000, 100.0)
        assertNull(tracker.maximumMeters)
        tracker.setRunning(true, 2000)
        tracker.acceptedFix(3000, 100.0)
        tracker.acceptedFix(4000, 4.0)
        tracker.acceptedFix(5000, 6.0)
        assertEquals(10.0, tracker.maximumMeters!!, 0.0)
    }

    @Test fun pauseAndWalkDoNotJoinSeparateSegments() {
        val tracker = ContinuousRunTracker()
        tracker.setRunning(true, 1)
        tracker.acceptedFix(1000, 0.0); tracker.acceptedFix(2000, 5.0)
        tracker.setRunning(false, 2500)
        tracker.acceptedFix(3000, 100.0)
        tracker.setRunning(true, 3500)
        tracker.acceptedFix(4000, 100.0); tracker.acceptedFix(5000, 4.0)
        assertEquals(5.0, tracker.maximumMeters!!, 0.0)
    }

    @Test fun delayedBatchBeforeTransitionAndOutOfOrderFixAreIgnored() {
        val tracker = ContinuousRunTracker()
        tracker.setRunning(true, 3000)
        tracker.acceptedFix(2000, 100.0)
        tracker.acceptedFix(4000, 100.0); tracker.acceptedFix(5000, 4.0)
        tracker.acceptedFix(4500, 100.0); tracker.acceptedFix(6000, 6.0)
        assertEquals(10.0, tracker.maximumMeters!!, 0.0)
    }

    @Test fun longSignalGapRestartsSegmentButKeepsMaximum() {
        val tracker = ContinuousRunTracker()
        tracker.setRunning(true, 1)
        tracker.acceptedFix(1000, 0.0); tracker.acceptedFix(2000, 5.0)
        tracker.acceptedFix(32001, 100.0); tracker.acceptedFix(33000, 3.0)
        assertEquals(5.0, tracker.maximumMeters!!, 0.0)
    }

    @Test fun checkpointRestoresMaximumButNeverJoinsAcrossProcessDeath() {
        val tracker = ContinuousRunTracker(5000.0)
        tracker.setRunning(true, 10000)
        tracker.acceptedFix(11000, 9000.0); tracker.acceptedFix(12000, 3.0)
        assertEquals(5000.0, tracker.maximumMeters!!, 0.0)
        val fresh = ContinuousRunTracker()
        assertNull(fresh.maximumMeters)
    }

    @Test fun invalidDistanceCannotPoisonOrGrowEvidence() {
        val tracker = ContinuousRunTracker(5.0)
        tracker.setRunning(true, 1)
        tracker.acceptedFix(1000, 0.0); tracker.acceptedFix(2000, Double.NaN)
        tracker.acceptedFix(3000, 1000.0); tracker.acceptedFix(4000, 2.0)
        assertEquals(5.0, tracker.maximumMeters!!, 0.0)
        assertNull(ContinuousRunTracker(Double.POSITIVE_INFINITY).maximumMeters)
    }
}
