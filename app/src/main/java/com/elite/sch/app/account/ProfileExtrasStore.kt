package com.elite.sch.app.account

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStoreFile
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File

/** Dados do perfil que ficam só neste aparelho: foto escolhida e data de nascimento (dd/MM/aaaa). */
data class ProfileExtras(
    val photoPath: String? = null,
    val birthDate: String? = null
)

class ProfileExtrasStore private constructor(private val store: DataStore<Preferences>) {
    companion object {
        private val photo = stringPreferencesKey("photo_path")
        private val birth = stringPreferencesKey("birth_date")
        private const val PHOTO_SIDE = 512
        @Volatile private var instance: ProfileExtrasStore? = null

        fun get(context: Context): ProfileExtrasStore = instance ?: synchronized(this) {
            instance ?: ProfileExtrasStore(PreferenceDataStoreFactory.create(
                scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
            ) { context.applicationContext.preferencesDataStoreFile("profile_extras") }).also { instance = it }
        }
    }

    val extras: Flow<ProfileExtras> = store.data.map { prefs ->
        ProfileExtras(photoPath = prefs[photo]?.takeIf { File(it).exists() }, birthDate = prefs[birth])
    }

    suspend fun setBirthDate(value: String?) {
        store.edit { prefs -> if (value.isNullOrBlank()) prefs.remove(birth) else prefs[birth] = value }
    }

    /**
     * Lê a imagem escolhida, recorta no centro em quadrado, reduz para 512 px e guarda no armazenamento
     * interno do app. Nada sai do aparelho. Devolve false se a imagem não puder ser lida.
     */
    suspend fun savePhoto(context: Context, uri: Uri): Boolean = withContext(Dispatchers.IO) {
        val app = context.applicationContext
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        app.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) } ?: return@withContext false
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@withContext false
        var sample = 1
        while (bounds.outWidth / (sample * 2) >= PHOTO_SIDE && bounds.outHeight / (sample * 2) >= PHOTO_SIDE) sample *= 2
        val decoded = app.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
        } ?: return@withContext false
        val side = minOf(decoded.width, decoded.height)
        val square = Bitmap.createBitmap(decoded, (decoded.width - side) / 2, (decoded.height - side) / 2, side, side)
        val scaled = if (side > PHOTO_SIDE) Bitmap.createScaledBitmap(square, PHOTO_SIDE, PHOTO_SIDE, true) else square
        val target = File(app.filesDir, "profile_photo_${System.currentTimeMillis()}.jpg")
        target.outputStream().use { scaled.compress(Bitmap.CompressFormat.JPEG, 88, it) }
        val previous = store.data.first()[photo]
        store.edit { it[photo] = target.absolutePath }
        previous?.let { File(it).delete() }
        true
    }
}
