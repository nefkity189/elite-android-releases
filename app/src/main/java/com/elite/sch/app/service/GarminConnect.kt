package com.elite.sch.app.service

import com.elite.sch.app.weather.weatherAwait
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/** OAuth tokens and the client secret never leave the Firebase backend. */
internal object GarminConnect {
    private val operations = Mutex()
    fun isReturnUri(uri: android.net.Uri?): Boolean =
        uri?.scheme == "elitesch" && uri.host == "garmin" && uri.path == "/callback"

    suspend fun call(action: String, data: JSONObject = JSONObject(), expectedUid: String? = null): JSONObject = operations.withLock {
        require(action in setOf("Connect", "Status", "Disconnect", "ListActivities", "Route", "SendWorkout", "Backfill", "ListExports", "LinkActivity"))
        val auth = FirebaseAuth.getInstance()
        val user = auth.currentUser ?: throw IOException("Entre na sua conta ELITE.")
        if (expectedUid != null && expectedUid != user.uid) throw IOException("A conta ELITE foi alterada.")
        val token = user.getIdToken(false).weatherAwait().token ?: throw IOException("Entre novamente na sua conta.")
        withContext(Dispatchers.IO) {
            val connection = URL("https://southamerica-east1-aisler-runner.cloudfunctions.net/eliteGarmin$action").openConnection() as HttpURLConnection
            try {
                connection.requestMethod = "POST"
                connection.connectTimeout = 15000
                connection.readTimeout = 60000
                connection.instanceFollowRedirects = false
                connection.doOutput = true
                connection.setRequestProperty("Content-Type", "application/json")
                connection.setRequestProperty("Authorization", "Bearer $token")
                connection.outputStream.use { it.write(JSONObject().put("data", data).toString().toByteArray(Charsets.UTF_8)) }
                if (connection.responseCode != 200) {
                    val error = connection.errorStream?.bufferedReader()?.use { it.readText().take(4096) }
                    val message = runCatching { JSONObject(error.orEmpty()).getJSONObject("error").getString("message") }.getOrNull()
                    throw IOException(message?.takeIf { it.length in 1..500 } ?: "Garmin indisponível. Confira sua conexão e tente novamente.")
                }
                val body = connection.inputStream.bufferedReader().use { it.readText() }
                if (auth.currentUser?.uid != user.uid) throw IOException("A conta ELITE foi alterada.")
                JSONObject(body).getJSONObject("result")
            } finally { connection.disconnect() }
        }
    }
}
