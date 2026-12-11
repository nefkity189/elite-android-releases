package com.elite.sch.app.account

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStoreFile
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/** Dados do perfil que ficam neste aparelho: cache da foto remota e data de nascimento (dd/MM/aaaa). */
data class ProfileExtras(
    val photoPath: String? = null,
    val photoOwnerUid: String? = null,
    val birthDate: String? = null
)

class ProfileExtrasStore private constructor(private val context: Context, private val store: DataStore<Preferences>) {
    companion object {
        private val photo = stringPreferencesKey("photo_path")
        private val photoOwner = stringPreferencesKey("photo_owner_uid")
        private val birth = stringPreferencesKey("birth_date")
        private const val PHOTO_SIDE = 512
        private const val MAX_PHOTO_BYTES = 1024 * 1024
        private const val MAX_SOURCE_PHOTO_BYTES = 25 * 1024 * 1024
        private const val FUNCTIONS_BASE = "https://southamerica-east1-aisler-runner.cloudfunctions.net/"
        @Volatile private var instance: ProfileExtrasStore? = null

        fun get(context: Context): ProfileExtrasStore = instance ?: synchronized(this) {
            instance ?: ProfileExtrasStore(context.applicationContext, PreferenceDataStoreFactory.create(
                scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
            ) { context.applicationContext.preferencesDataStoreFile("profile_extras") }).also { instance = it }
        }
    }

    private val photoMutex = Mutex()

    val extras: Flow<ProfileExtras> = store.data.map { prefs ->
        val path = prefs[photo]
        ProfileExtras(
            photoPath = path?.takeIf { File(it).exists() },
            photoOwnerUid = prefs[photoOwner],
            birthDate = prefs[birth]
        )
    }

    suspend fun setBirthDate(value: String?, syncCloud: Boolean = true) {
        store.edit { prefs -> if (value.isNullOrBlank()) prefs.remove(birth) else prefs[birth] = value }
        if (syncCloud) FirebaseAuth.getInstance().currentUser?.uid?.let { com.elite.sch.app.data.cloud.ProfileSettingsCloudSync.schedule(context, it) }
    }

    /** Uploads one JPEG at a stable per-user key; the prior cloud object is overwritten by R2. */
    suspend fun savePhoto(context: Context, uid: String, uri: Uri): Boolean = photoMutex.withLock {
        val app = context.applicationContext
        val photoBytes = withContext(Dispatchers.IO) { compressPhoto(app, uri) } ?: return@withLock false
        if (photoBytes.size > MAX_PHOTO_BYTES) throw IOException("A foto ficou grande demais. Escolha outra imagem.")
        check(FirebaseAuth.getInstance().currentUser?.uid == uid) { "A conta mudou. Tente salvar novamente." }

        val target = photoFile(app, uid)
        val temp = File(target.parentFile, "${target.name}.tmp")
        withContext(Dispatchers.IO) { temp.writeBytes(photoBytes) }
        try {
            callPhotoFunction("eliteProfilePhotoUpload", JSONObject().put(
                "photoBase64", Base64.encodeToString(photoBytes, Base64.NO_WRAP)
            ))
            check(FirebaseAuth.getInstance().currentUser?.uid == uid) { "A conta mudou. Tente salvar novamente." }
            withContext(Dispatchers.IO) { replaceFile(temp, target) }
            store.edit { prefs -> prefs[photo] = target.absolutePath; prefs[photoOwner] = uid }
            true
        } finally {
            temp.delete()
        }
    }

    /** Refreshes this account's local display cache after login; a missing cloud photo clears only its cache. */
    suspend fun syncPhotoFromCloud(context: Context, uid: String): Boolean = photoMutex.withLock {
        if (FirebaseAuth.getInstance().currentUser?.uid != uid) return@withLock false
        val result = callPhotoFunction("eliteProfilePhotoGet", JSONObject())
        if (FirebaseAuth.getInstance().currentUser?.uid != uid) return@withLock false
        val old = store.data.first()
        val oldPath = old[photo]?.takeIf { old[photoOwner] == uid }
        val photoBase64 = result.optString("photoBase64").takeIf { it.isNotBlank() && it != "null" }
        if (photoBase64 == null) {
            oldPath?.let { File(it).delete() }
            if (oldPath != null) store.edit { it.remove(photo); it.remove(photoOwner) }
            return@withLock true
        }
        val bytes = try { Base64.decode(photoBase64, Base64.DEFAULT) }
        catch (_: IllegalArgumentException) { throw IOException("A foto salva na nuvem é inválida.") }
        if (!isJpeg(bytes) || bytes.size > MAX_PHOTO_BYTES) throw IOException("A foto salva na nuvem é inválida.")
        val target = photoFile(context.applicationContext, uid)
        val temp = File(target.parentFile, "${target.name}.tmp")
        try {
            withContext(Dispatchers.IO) { temp.writeBytes(bytes); replaceFile(temp, target) }
            if (FirebaseAuth.getInstance().currentUser?.uid != uid) return@withLock false
            store.edit { it[photo] = target.absolutePath; it[photoOwner] = uid }
            if (oldPath != null && oldPath != target.absolutePath) File(oldPath).delete()
            true
        } finally {
            temp.delete()
        }
    }

    private suspend fun callPhotoFunction(name: String, data: JSONObject): JSONObject = withContext(Dispatchers.IO) {
        val user = FirebaseAuth.getInstance().currentUser ?: throw IOException("Entre na sua conta ELITE.")
        val token = user.getIdToken(false).awaitToken()
        val connection = URL(FUNCTIONS_BASE + name).openConnection() as HttpURLConnection
        try {
            connection.requestMethod = "POST"
            connection.connectTimeout = 15_000
            connection.readTimeout = 30_000
            connection.instanceFollowRedirects = false
            connection.doOutput = true
            connection.setRequestProperty("Content-Type", "application/json")
            connection.setRequestProperty("Authorization", "Bearer $token")
            connection.outputStream.use { it.write(JSONObject().put("data", data).toString().toByteArray(Charsets.UTF_8)) }
            val status = connection.responseCode
            val body = (if (status in 200..299) connection.inputStream else connection.errorStream)
                ?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            if (status !in 200..299) throw IOException("Não foi possível sincronizar a foto.")
            JSONObject(body).optJSONObject("result") ?: throw IOException("Resposta inválida ao sincronizar a foto.")
        } finally {
            connection.disconnect()
        }
    }

    private suspend fun com.google.android.gms.tasks.Task<com.google.firebase.auth.GetTokenResult>.awaitToken(): String =
        kotlinx.coroutines.suspendCancellableCoroutine { continuation ->
            addOnSuccessListener { result -> if (continuation.isActive) continuation.resume(result.token ?: "") }
            addOnFailureListener { error -> if (continuation.isActive) continuation.resumeWithException(error) }
            addOnCanceledListener { continuation.cancel() }
        }.takeIf { it.isNotBlank() } ?: throw IOException("Não foi possível autenticar o envio da foto.")

    private fun photoFile(context: Context, uid: String): File {
        val safeUid = Base64.encodeToString(uid.toByteArray(Charsets.UTF_8), Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP)
        return File(context.filesDir, "profile_photo_$safeUid.jpg")
    }

    private fun compressPhoto(context: Context, uri: Uri): ByteArray? {
        val source = File.createTempFile("profile-photo-", ".source", context.cacheDir)
        try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                source.outputStream().use { output ->
                    val buffer = ByteArray(8192)
                    var total = 0
                    while (true) {
                        val count = input.read(buffer)
                        if (count < 0) break
                        total += count
                        if (total > MAX_SOURCE_PHOTO_BYTES) throw IOException("Imagem original muito grande; escolha uma foto menor.")
                        output.write(buffer, 0, count)
                    }
                }
            } ?: return null
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(source.absolutePath, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
            var sample = 1
            while (bounds.outWidth / (sample * 2) >= PHOTO_SIDE && bounds.outHeight / (sample * 2) >= PHOTO_SIDE) sample *= 2
            val decoded = BitmapFactory.decodeFile(source.absolutePath, BitmapFactory.Options().apply { inSampleSize = sample }) ?: return null
            val side = minOf(decoded.width, decoded.height)
            val square = Bitmap.createBitmap(decoded, (decoded.width - side) / 2, (decoded.height - side) / 2, side, side)
            val scaled = if (side > PHOTO_SIDE) Bitmap.createScaledBitmap(square, PHOTO_SIDE, PHOTO_SIDE, true) else square
            return java.io.ByteArrayOutputStream().use { output ->
                check(scaled.compress(Bitmap.CompressFormat.JPEG, 88, output)) { "N??o foi poss??vel preparar a foto." }
                output.toByteArray()
            }
        } finally {
            source.delete()
        }
    }

    private fun isJpeg(bytes: ByteArray) = bytes.size >= 5 && bytes[0] == 0xff.toByte() &&
        bytes[1] == 0xd8.toByte() && bytes[2] == 0xff.toByte() && bytes[bytes.lastIndex - 1] == 0xff.toByte() && bytes.last() == 0xd9.toByte()

    private fun replaceFile(temp: File, target: File) {
        try { Files.move(temp.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE) }
        catch (_: java.nio.file.AtomicMoveNotSupportedException) { Files.move(temp.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING) }
    }
}
