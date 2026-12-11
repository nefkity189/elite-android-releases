package com.elite.sch.app.weather

import android.content.Context
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

data class UpgradeFeatureState(val weatherChip: Boolean = false, val weatherAlerts: Boolean = false, val coachTones: Boolean = false, val easeButton: Boolean = false, val longModes: Boolean = false)

/** Public rollout switches only. Provider secrets never belong in this document. */
object UpgradeFeatures {
    val previewEnabled: Boolean get() = com.elite.sch.app.BuildConfig.DEBUG && com.elite.sch.app.BuildConfig.UPGRADE_PREVIEW
    private val mutable = MutableStateFlow(UpgradeFeatureState())
    val state = mutable.asStateFlow()
    private var started = false
    private var listener: ListenerRegistration? = null

    @Synchronized fun start(context: Context) {
        if (started) return
        started = true
        if (previewEnabled) {
            mutable.value = UpgradeFeatureState(true, true, true, true, true)
            return
        }
        val prefs = context.getSharedPreferences("upgrade_features", Context.MODE_PRIVATE)
        FirebaseAuth.getInstance().addAuthStateListener { auth ->
            listener?.remove()
            listener = null
            if (auth.currentUser == null) mutable.value = UpgradeFeatureState()
            else {
                val user = auth.currentUser?.uid
                mutable.value = UpgradeFeatureState(prefs.getBoolean("weather_chip", false),
                    prefs.getBoolean("weather_alerts", false), prefs.getBoolean("coach_tones", false), prefs.getBoolean("ease_button", false), prefs.getBoolean("long_modes", false))
                listener = FirebaseFirestore.getInstance().document("config/upgrade").addSnapshotListener { snapshot, error ->
                    if (error == null && snapshot != null && auth.currentUser?.uid == user) {
                        val value = UpgradeFeatureState(snapshot.getBoolean("weather_chip") == true,
                            snapshot.getBoolean("weather_alerts") == true, snapshot.getBoolean("coach_tones") == true, snapshot.getBoolean("ease_button") == true, snapshot.getBoolean("long_modes") == true)
                        mutable.value = value
                        prefs.edit().putBoolean("weather_chip", value.weatherChip)
                            .putBoolean("weather_alerts", value.weatherAlerts).putBoolean("coach_tones", value.coachTones)
                            .putBoolean("ease_button", value.easeButton).putBoolean("long_modes", value.longModes).apply()
                    }
                }
            }
        }
    }
}
