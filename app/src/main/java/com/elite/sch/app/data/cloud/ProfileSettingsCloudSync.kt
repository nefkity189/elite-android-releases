package com.elite.sch.app.data.cloud

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import androidx.work.*
import com.elite.sch.app.account.AccountLocalData
import com.elite.sch.app.account.ProfileExtrasStore
import com.elite.sch.app.backup.validHealthBackupSetting
import com.elite.sch.app.data.local.DatabaseProvider
import com.elite.sch.app.ui.theme.AppearanceStore
import com.elite.sch.app.ui.theme.ElitePalettes
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.TimeUnit

/** Keeps only small, portable profile preferences in one replaceable R2 JSON object. */
internal object ProfileSettingsCloudSync {
    private const val TAG = "ProfileSettingsSync"
    private const val BASE = "https://southamerica-east1-aisler-runner.cloudfunctions.net/"
    private val coachKeys = setOf("enabled", "tone", "distance", "interval", "steps", "progress", "pace", "targetPace",
        "gps", "cheer", "speechRate", "cheerInterval", "fuel", "heartRate")
    private val mutex = Mutex()
    private val listeners = mutableListOf<Pair<SharedPreferences, SharedPreferences.OnSharedPreferenceChangeListener>>()
    @Volatile private var restoringRemote = false
    private var started = false
    private fun state(context: Context) = context.getSharedPreferences("profile_settings_sync", Context.MODE_PRIVATE)
    private fun initializedKey(uid: String) = "initialized.$uid"
    private const val activeUidKey = "active_uid"

    @Synchronized fun start(context: Context) {
        if (started || FirebaseApp.getApps(context).isEmpty()) return
        started = true
        val app = context.applicationContext
        listOf("coach_settings", "health_settings").forEach { name ->
            val prefs = app.getSharedPreferences(name, Context.MODE_PRIVATE)
            val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
                if (!restoringRemote) FirebaseAuth.getInstance().currentUser?.uid?.let { schedule(app, it) }
            }
            prefs.registerOnSharedPreferenceChangeListener(listener)
            listeners += prefs to listener
        }
        FirebaseAuth.getInstance().addAuthStateListener { auth ->
            val uid = auth.currentUser?.uid
            if (uid == null) state(app).edit().remove(activeUidKey).apply()
            uid?.let { schedule(app, it) }
        }
    }

    fun schedule(context: Context, uid: String) {
        if (FirebaseAuth.getInstance().currentUser?.uid != uid) return
        val work = OneTimeWorkRequestBuilder<ProfileSettingsSyncWorker>()
            .setInputData(workDataOf("uid" to uid))
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .setInitialDelay(2, TimeUnit.SECONDS)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork("profile-settings-$uid", ExistingWorkPolicy.REPLACE, work)
    }

    internal suspend fun sync(context: Context, uid: String, currentUid: () -> String? = { FirebaseAuth.getInstance().currentUser?.uid }) = withContext(Dispatchers.IO) {
        CloudPlanSync.mutex.withLock cloudLock@ {
            mutex.withLock profileLock@ {
                fun valid() = currentUid() == uid && AccountLocalData.ready(context, uid)
                if (currentUid() != uid) return@profileLock
                check(AccountLocalData.ready(context, uid)) { "A troca de conta ainda não terminou." }
                val initialized = state(context).getBoolean(initializedKey(uid), false)
                val accountChanged = state(context).getString(activeUidKey, null) != uid
                if (!initialized || accountChanged) {
                    val remote = call("eliteProfileSettingsGet", JSONObject()).optJSONObject("profileSettings")
                    if (!valid()) return@profileLock
                    if (remote == null) {
                        if (accountChanged) resetUnownedSettings(context)
                        upload(context, uid)
                    } else restore(context, remote)
                    if (!valid()) return@profileLock
                    check(state(context).edit().putBoolean(initializedKey(uid), true).putString(activeUidKey, uid).commit())
                } else {
                    upload(context, uid)
                    check(state(context).edit().putString(activeUidKey, uid).commit())
                }
            }
        }
    }

    private suspend fun upload(context: Context, uid: String) {
        val photoExtras = ProfileExtrasStore.get(context).extras.first()
        val appearance = AppearanceStore.get(context).snapshot()
        val coach = scalarSettings(context.getSharedPreferences("coach_settings", Context.MODE_PRIVATE).all)
            .filterKeys { it in coachKeys }
        val health = context.getSharedPreferences("health_settings", Context.MODE_PRIVATE).all
            .filter { (key, value) -> validHealthBackupSetting(key, value) }
        val cameraModes = JSONObject()
        DatabaseProvider.allModalities.forEach { modality ->
            DatabaseProvider.getDatabase(modality, context).runnerProfileDao().getProfileSync()?.defaultCameraMode?.let {
                cameraModes.put(modality, it)
            }
        }
        val settings = JSONObject().put("version", 1)
            .put("birthDate", photoExtras.birthDate ?: JSONObject.NULL)
            .put("coachSettings", JSONObject(coach))
            .put("healthSettings", JSONObject(health))
            .put("appearance", JSONObject().put("accent", appearance.first).put("pureBlack", appearance.second))
            .put("cameraModes", cameraModes)
        check(FirebaseAuth.getInstance().currentUser?.uid == uid) { "A conta mudou durante a sincronização." }
        call("eliteProfileSettingsUpload", JSONObject().put("profileSettings", settings))
    }

    private suspend fun restore(context: Context, settings: JSONObject) {
        restoringRemote = true
        try {
            val coach = settings.optJSONObject("coachSettings") ?: JSONObject()
            val coachPrefs = context.getSharedPreferences("coach_settings", Context.MODE_PRIVATE)
            val coachEdit = coachPrefs.edit()
            coachKeys.forEach(coachEdit::remove)
            coach.keys().asSequence().filter { it in coachKeys }.forEach { key -> put(coachEdit, key, coach.opt(key)) }
            check(coachEdit.commit())

            val health = settings.optJSONObject("healthSettings") ?: JSONObject()
            val healthPrefs = context.getSharedPreferences("health_settings", Context.MODE_PRIVATE)
            val healthEdit = healthPrefs.edit()
            listOf("maxHeartRate", "saveWorkouts", "autoHealthHistory").forEach(healthEdit::remove)
            health.keys().forEach { key ->
                val value = health.opt(key)
                if (validHealthBackupSetting(key, value)) put(healthEdit, key, value)
            }
            check(healthEdit.commit())

            val appearance = settings.optJSONObject("appearance")
            val accent = appearance?.optString("accent")?.takeIf { key -> ElitePalettes.any { it.key == key } }
            if (accent != null) AppearanceStore.get(context).save(accent, appearance.optBoolean("pureBlack", false), syncCloud = false)
            val birthDate = settings.opt("birthDate")?.takeUnless { it == JSONObject.NULL } as? String
            ProfileExtrasStore.get(context).setBirthDate(birthDate, syncCloud = false)
            val cameraModes = settings.optJSONObject("cameraModes") ?: JSONObject()
            DatabaseProvider.allModalities.forEach { modality ->
                val mode = cameraModes.optString(modality).takeIf {
                    it in setOf("follow_user", "follow_user_with_bearing", "show_full_route")
                }
                if (mode != null) DatabaseProvider.getDatabase(modality, context).runnerProfileDao().getProfileSync()?.let { profile ->
                    DatabaseProvider.getDatabase(modality, context).runnerProfileDao().insertProfileSync(profile.copy(defaultCameraMode = mode))
                }
            }
        } finally { restoringRemote = false }
    }

    private suspend fun resetUnownedSettings(context: Context) {
        ProfileExtrasStore.get(context).setBirthDate(null, syncCloud = false)
        AppearanceStore.get(context).save(ElitePalettes.first().key, false, syncCloud = false)
    }

    private fun scalarSettings(values: Map<String, *>): Map<String, Any> = values.filter { (_, value) ->
        value is Boolean || value is Int || value is Long || value is Float || value is String
    }.mapValues { it.value!! }

    private fun put(edit: SharedPreferences.Editor, key: String, value: Any?) {
        when (value) {
            is Boolean -> edit.putBoolean(key, value)
            is Int -> edit.putInt(key, value)
            is Long -> edit.putLong(key, value)
            is Float -> edit.putFloat(key, value)
            is Double -> if (value % 1.0 == 0.0) edit.putLong(key, value.toLong()) else edit.putFloat(key, value.toFloat())
            is String -> if (key.length <= 40 && key != "voice" && key != "mutedUntil" && value.length <= 80) edit.putString(key, value)
        }
    }

    private suspend fun call(name: String, data: JSONObject): JSONObject = withContext(Dispatchers.IO) {
        val user = FirebaseAuth.getInstance().currentUser ?: throw IOException("Entre na sua conta ELITE.")
        val token = user.getIdToken(false).awaitToken()
        val connection = URL(BASE + name).openConnection() as HttpURLConnection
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
            if (status !in 200..299) throw IOException("Não foi possível sincronizar as configurações do perfil.")
            JSONObject(body).optJSONObject("result") ?: throw IOException("Resposta inválida da sincronização do perfil.")
        } finally { connection.disconnect() }
    }

    private suspend fun com.google.android.gms.tasks.Task<com.google.firebase.auth.GetTokenResult>.awaitToken(): String =
        suspendCancellableCoroutine { continuation ->
            addOnSuccessListener { result -> if (continuation.isActive) continuation.resume(result.token ?: "") }
            addOnFailureListener { error -> if (continuation.isActive) continuation.resumeWithException(error) }
            addOnCanceledListener { continuation.cancel() }
        }.takeIf { it.isNotBlank() } ?: throw IOException("Não foi possível autenticar a sincronização do perfil.")
}

class ProfileSettingsSyncWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val uid = inputData.getString("uid") ?: return Result.failure()
        if (FirebaseAuth.getInstance().currentUser?.uid != uid) return Result.success()
        return try {
            withTimeout(30_000) { ProfileSettingsCloudSync.sync(applicationContext, uid) }
            Result.success()
        } catch (cancelled: CancellationException) { throw cancelled }
        catch (error: Exception) {
            Log.w("ProfileSettingsSync", "Falha ao sincronizar preferências; dados locais preservados", error)
            Result.retry()
        }
    }
}
