package com.elite.sch.app

import com.elite.sch.app.progression.ModeProgress
import com.elite.sch.app.progression.ProgressRequirement
import com.elite.sch.app.ui.toPlanAccess
import org.junit.Assert.*
import org.junit.Test

class ModeProgressPresentationTest {
    @Test fun checklistMarksOnlyCompletedRequirementsAndUnlocksWhenAllAreMet() {
        val access = ModeProgress(false, false, listOf(ProgressRequirement("Corridas", 6.0, 6.0),
            ProgressRequirement("Quilômetros", 10.0, 20.0))).toPlanAccess()
        assertEquals(listOf(true, false), access.requirements.map { it.met })
        assertFalse(access.unlocked)
        val complete = ModeProgress(true, false, emptyList()).toPlanAccess()
        assertTrue(complete.unlocked)
        assertTrue(complete.requirements.isEmpty())
    }
    @Test fun incompleteDistanceNeverRoundsUpToTheRequiredTarget() {
        val access = ModeProgress(false, false, listOf(ProgressRequirement("Quilômetros", 19.999, 20.0))).toPlanAccess()
        assertFalse(access.unlocked)
        assertTrue(access.reason.contains("19,99 de 20"))
        assertTrue(access.progress!! < 1f)
    }
    @Test fun missingContinuousEvidenceIsExplainedWithoutClaimingTotalDistanceIsProof() {
        val access = ModeProgress(false, false, listOf(ProgressRequirement("Corridas", 1.5, 6.0, 2))).toPlanAccess()
        assertFalse(access.unlocked)
        assertTrue(access.reason.contains("1,5 de 6"))
        assertTrue(access.reason.contains("sem medida de trecho contínuo"))
        assertEquals(0.25f, access.progress!!, 0f)
    }
    @Test fun retainedAccessDoesNotShowAFailedRequirementAsABlock() {
        val access = ModeProgress(true, true, listOf(ProgressRequirement("Corridas", 0.0, 6.0))).toPlanAccess()
        assertTrue(access.unlocked)
        assertEquals("", access.reason)
    }
}
