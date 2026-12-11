package com.elite.sch.app

import android.app.Application
import androidx.work.Configuration
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.playintegrity.PlayIntegrityAppCheckProviderFactory
import com.google.firebase.FirebaseApp

class EliteApplication : Application(), Configuration.Provider {
    override fun onCreate() {
        super.onCreate()
        FirebaseApp.initializeApp(this)
        if (BuildConfig.DEBUG) {
            FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                DebugAppCheckProviderFactory.getInstance()
            )
        } else if (BuildConfig.PLAY_DISTRIBUTION) {
            FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                PlayIntegrityAppCheckProviderFactory.getInstance()
            )
        }
        com.elite.sch.app.weather.UpgradeFeatures.start(this)
        com.elite.sch.app.data.cloud.CloudPlanSync.start(this)
        com.elite.sch.app.data.cloud.ProfileSettingsCloudSync.start(this)
        com.google.firebase.auth.FirebaseAuth.getInstance().addAuthStateListener {
            if (it.currentUser != null) com.elite.sch.app.worker.scheduleAutomaticHealthHistory(this)
        }
    }

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setMinimumLoggingLevel(if (BuildConfig.DEBUG) android.util.Log.DEBUG else android.util.Log.WARN)
            .build()
}
