package com.elite.sch.app.service

import com.google.firebase.auth.FirebaseAuth
import com.elite.sch.app.weather.weatherAwait
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

internal object RaceVoiceApi {
    suspend fun call(action: String, uid: String, data: JSONObject): JSONObject {
        require(action in setOf("Enter", "Presence", "Fallback"))
        val user = FirebaseAuth.getInstance().currentUser
        check(user?.uid == uid) { "A conta mudou. Entre novamente no canal." }
        val token = user!!.getIdToken(false).weatherAwait().token ?: error("Entre na sua conta ELITE.")
        return withContext(Dispatchers.IO) {
            val connection = URL("https://southamerica-east1-aisler-runner.cloudfunctions.net/eliteRaceVoice$action").openConnection() as HttpURLConnection
            try {
                connection.requestMethod = "POST"
                connection.connectTimeout = 10000; connection.readTimeout = 20000
                connection.instanceFollowRedirects = false; connection.doOutput = true
                connection.setRequestProperty("Content-Type", "application/json")
                connection.setRequestProperty("Authorization", "Bearer $token")
                connection.outputStream.use { it.write(JSONObject().put("data", data).toString().toByteArray(Charsets.UTF_8)) }
                check(connection.responseCode == 200) { "Canal de voz indisponível. Tente novamente." }
                val result = connection.inputStream.bufferedReader().use { JSONObject(it.readText()).getJSONObject("result") }
                check(FirebaseAuth.getInstance().currentUser?.uid == uid) { "A conta mudou." }
                result
            } finally { connection.disconnect() }
        }
    }
}
