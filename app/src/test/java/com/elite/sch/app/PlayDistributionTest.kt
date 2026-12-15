package com.elite.sch.app

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayDistributionTest {
    @Test fun `atualizacao nao baixa apk do github`() {
        assertFalse(classExists("com.elite.sch.app.update.GitHubReleaseRepository"))
    }

    @Test fun `canal de atualizacao e o prompt da play store`() {
        assertTrue(classExists("com.elite.sch.app.update.AppUpdatePromptKt"))
    }

    private fun classExists(name: String): Boolean = runCatching { Class.forName(name) }.isSuccess
}
