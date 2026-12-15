package com.elite.sch.app.service

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.firestore.FirebaseFirestoreException
import com.elite.sch.app.weather.weatherAwait
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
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
                val responseCode = connection.responseCode
                if (responseCode != 200) throw RaceVoiceHttpException(responseCode)
                val result = connection.inputStream.bufferedReader().use { JSONObject(it.readText()).getJSONObject("result") }
                check(FirebaseAuth.getInstance().currentUser?.uid == uid) { "A conta mudou." }
                result
            } finally { connection.disconnect() }
        }
    }
}

internal class RaceVoiceHttpException(val responseCode: Int) : IOException("Canal de voz indisponível.") {
    val retryable = responseCode == 408 || responseCode == 429 || responseCode >= 500
}

internal fun Throwable.isTransientRaceVoiceFailure(): Boolean {
    var cause: Throwable? = this
    while (cause != null) {
        if (cause is RaceVoiceHttpException) return cause.retryable
        if (cause is FirebaseNetworkException || cause is IOException) return true
        if (cause is FirebaseFirestoreException && cause.code in setOf(
                FirebaseFirestoreException.Code.UNAVAILABLE,
                FirebaseFirestoreException.Code.DEADLINE_EXCEEDED,
                FirebaseFirestoreException.Code.ABORTED
            )) return true
        cause = cause.cause
    }
    return false
}
