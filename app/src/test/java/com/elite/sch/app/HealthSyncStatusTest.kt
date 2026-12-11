package com.elite.sch.app

import com.elite.sch.app.ui.screens.healthSyncStatusLabel
import org.junit.Assert.*
import org.junit.Test

class HealthSyncStatusTest {
    @Test fun queuedWorkIsNotReportedAsConfirmedDelivery() {
        assertTrue(healthSyncStatusLabel(5, 2, false, false).contains("3 pendentes"))
        assertTrue(healthSyncStatusLabel(5, 2, true, false).contains("Enviando"))
        assertTrue(healthSyncStatusLabel(5, 2, false, true).contains("Nova tentativa"))
        assertEquals("5 de 5 corridas com envio confirmado", healthSyncStatusLabel(5, 5, false, false))
        assertTrue(healthSyncStatusLabel(0, 0, false, false).contains("Nenhuma corrida"))
    }
}
