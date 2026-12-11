package com.elite.sch.app.ui.theme

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStoreFile
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first

/** Guarda a escolha de aparência neste aparelho (não depende de conta e não é apagada ao sair). */
class AppearanceStore private constructor(private val context: Context, private val store: DataStore<Preferences>) {
    companion object {
        private val accent = stringPreferencesKey("accent")
        private val pureBlack = booleanPreferencesKey("pure_black")
        @Volatile private var instance: AppearanceStore? = null

        fun get(context: Context): AppearanceStore = instance ?: synchronized(this) {
            instance ?: AppearanceStore(context.applicationContext, PreferenceDataStoreFactory.create(
                scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
            ) { context.applicationContext.preferencesDataStoreFile("appearance_store") }).also { instance = it }
        }
    }

    /** Lê o que está salvo e aplica em [EliteAppearance]. Chamar antes de desenhar a primeira tela. */
    suspend fun restore() {
        val prefs = store.data.first()
        EliteAppearance.accentKey = prefs[accent] ?: ElitePalettes.first().key
        EliteAppearance.pureBlack = prefs[pureBlack] ?: false
    }

    suspend fun save(accentKey: String, pureBlackBackground: Boolean, syncCloud: Boolean = true) {
        store.edit { prefs ->
            prefs[accent] = accentKey
            prefs[pureBlack] = pureBlackBackground
        }
        EliteAppearance.accentKey = accentKey
        EliteAppearance.pureBlack = pureBlackBackground
        if (syncCloud) com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid?.let {
            com.elite.sch.app.data.cloud.ProfileSettingsCloudSync.schedule(context, it)
        }
    }

    suspend fun snapshot(): Pair<String, Boolean> {
        val prefs = store.data.first()
        return (prefs[accent] ?: ElitePalettes.first().key) to (prefs[pureBlack] ?: false)
    }
}
