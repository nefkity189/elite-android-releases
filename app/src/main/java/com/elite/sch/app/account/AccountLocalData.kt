package com.elite.sch.app.account

import android.content.Context
import android.util.AtomicFile
import android.util.Base64
import androidx.work.await
import com.elite.sch.app.backup.BackupManager
import com.elite.sch.app.data.cloud.CloudPlanSync
import com.elite.sch.app.data.cloud.CloudPlanCodec
import com.elite.sch.app.data.local.GlobalSessionStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest

/** Cópias privadas por UID; nunca são compartilhadas nem enviadas ao Firebase. */
internal object AccountLocalData {
    private fun state(c: Context) = c.getSharedPreferences("local_account", Context.MODE_PRIVATE)
    private val settings = listOf("coach_settings", "health_settings", "competition_sync", "cloud_plans", "mode_progression")
    private fun file(c: Context, uid: String): AtomicFile {
        val key = MessageDigest.getInstance("SHA-256").digest(uid.toByteArray()).joinToString("") { "%02x".format(it) }
        return AtomicFile(File(c.noBackupFilesDir, "account-$key.json"))
    }
    fun ready(c: Context, uid: String): Boolean = !state(c).getBoolean("switching", false) &&
        (!state(c).contains("owner") || state(c).getString("owner", null) == uid)

    fun claimLegacy(c: Context, uid: String) {
        if (!state(c).contains("owner")) {
            val cloud = c.getSharedPreferences("cloud_plans", Context.MODE_PRIVATE)
            val owner = CloudPlanCodec.modalities.firstNotNullOfOrNull { cloud.getString("$it.owner", null) } ?: uid
            check(state(c).edit().putString("owner", owner).commit())
        }
    }

    suspend fun switchTo(c: Context, uid: String?) = withContext(Dispatchers.IO) {
        CloudPlanSync.mutex.withLock {
            val p = state(c)
            val target = uid.orEmpty()
            val owner = p.getString("owner", "").orEmpty()
            if (owner == target && !p.getBoolean("switching", false)) return@withLock
            val run = com.elite.sch.app.service.RunTrackingService.runState.value
            check(!run.isRunning && !run.isPaused) { "Finalize a corrida antes de sair ou trocar de conta." }
            val backup = BackupManager(c)
            // Valida o destino antes de tocar nos bancos; uma falha mantém a cópia de origem.
            val destination = if (target.isNotEmpty()) file(c, target).let {
                if (it.baseFile.exists() || File(it.baseFile.path + ".bak").exists()) JSONObject(String(it.readFully(), Charsets.UTF_8)) else null
            } else null
            backup.validateAccountData(destination?.getJSONObject("backup"))
            if (!p.getBoolean("switching", false) && owner.isNotEmpty()) {
                val data = JSONObject().put("backup", backup.captureAccountData())
                    .put("session", JSONObject(GlobalSessionStore.getInstance(c).snapshot()))
                settings.forEach { name ->
                    val values = c.getSharedPreferences(name, Context.MODE_PRIVATE).all.filterKeys {
                        name != "cloud_plans" || CloudPlanCodec.modalities.any { m -> it.startsWith("$m.") }
                    }
                    data.put(name, JSONObject().apply { values.forEach { (key, value) ->
                        put(key, JSONObject().put("type", when(value) { is Long -> "long"; is Float -> "float"; is Int -> "int"; is Boolean -> "boolean"; is Set<*> -> "set"; else -> "string" }).put("value", if(value is Set<*>) org.json.JSONArray(value.toList()) else value))
                    } })
                }
                CloudPlanCodec.modalities.forEach { m ->
                    val baseline = File(c.noBackupFilesDir, "cloud-plan-$m.gz")
                    if (baseline.exists()) data.put("base-$m", Base64.encodeToString(baseline.readBytes(), Base64.NO_WRAP))
                }
                val atomic = file(c, owner); val out = atomic.startWrite()
                try { out.write(data.toString().toByteArray(Charsets.UTF_8)); atomic.finishWrite(out) }
                catch (e: Exception) { atomic.failWrite(out); throw e }
            }
            check(p.edit().putBoolean("switching", true).commit())
            com.elite.sch.app.service.HeartRateSensor.disconnect(c)
            com.elite.sch.app.data.competition.CompetitionSync.detach()
            val work = androidx.work.WorkManager.getInstance(c)
            work.cancelAllWorkByTag(com.elite.sch.app.worker.HealthHistoryWorker::class.java.name).await()
            work.cancelAllWorkByTag(com.elite.sch.app.worker.HealthSyncWorker::class.java.name).await()
            settings.forEach { name ->
                val prefs = c.getSharedPreferences(name, Context.MODE_PRIVATE)
                val edit = prefs.edit()
                if (name == "cloud_plans") prefs.all.keys.filter { key -> CloudPlanCodec.modalities.any { key.startsWith("$it.") } }.forEach(edit::remove)
                else edit.clear()
                destination?.optJSONObject(name)?.let { json -> json.keys().forEach { key ->
                    val item = json.getJSONObject(key)
                    when(item.getString("type")) {
                        "long" -> edit.putLong(key,item.getLong("value")); "float" -> edit.putFloat(key,item.getDouble("value").toFloat())
                        "int" -> edit.putInt(key,item.getInt("value")); "boolean" -> edit.putBoolean(key,item.getBoolean("value"))
                        "set" -> edit.putStringSet(key,item.getJSONArray("value").let { a -> (0 until a.length()).map { a.getString(it) }.toSet() })
                        else -> edit.putString(key,item.getString("value"))
                    }
                } }
                check(edit.commit())
            }
            CloudPlanCodec.modalities.forEach { m ->
                val base = AtomicFile(File(c.noBackupFilesDir,"cloud-plan-$m.gz")); base.delete()
                destination?.optString("base-$m")?.takeIf { it.isNotEmpty() }?.let { encoded ->
                    val out = base.startWrite()
                    try { out.write(Base64.decode(encoded,Base64.NO_WRAP)); base.finishWrite(out) }
                    catch(e: Exception) { base.failWrite(out); throw e }
                }
            }
            backup.restoreAccountData(destination?.getJSONObject("backup"))
            val session = destination?.optJSONObject("session")
            GlobalSessionStore.getInstance(c).restore(session?.keys()?.asSequence()?.associateWith { session.getString(it) } ?: emptyMap())
            backup.deleteBackupFile()
            check(p.edit().putString("owner",target).putBoolean("switching",false).commit())
            if (target.isNotEmpty()) file(c,target).delete()
        }
        if (uid != null) com.elite.sch.app.worker.scheduleAutomaticHealthHistory(c)
    }
    fun forget(c: Context, uid: String) = file(c, uid).delete()
    fun forgetCurrent(c: Context) { state(c).getString("owner",null)?.takeIf { it.isNotEmpty() }?.let { forget(c,it) } }
}
