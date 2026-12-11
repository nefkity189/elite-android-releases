package com.elite.sch.app

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.elite.sch.app.update.GitHubReleaseRepository
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertNull
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class)
class PlayDistributionTest {
    @Test fun playBuildNeverReturnsGithubApkUpdate() = runBlocking {
        assumeTrue(BuildConfig.PLAY_DISTRIBUTION)
        assertNull(GitHubReleaseRepository.checkForUpdate(ApplicationProvider.getApplicationContext()))
    }
}
