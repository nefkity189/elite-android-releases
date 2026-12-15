package com.elite.sch.app.service

import android.net.Uri
import com.elite.sch.app.weather.weatherAwait
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

internal object PolarConnect {
    fun isReturnUri(uri: Uri?): Boolean = uri?.scheme == "elitesch" && uri.host == "polar" && uri.path == "/callback"

    suspend fun call(action: String): JSONObject {
        require(action in setOf("Connect", "Status", "Disconnect"))
        val auth = FirebaseAuth.getInstance()
        val user = auth.currentUser ?: throw IOException("Entre na sua conta ELITE.")
        val token = user.getIdToken(false).weatherAwait().token ?: throw IOException("Entre novamente na sua conta.")
        return withContext(Dispatchers.IO) {
            val connection = URL("https://southamerica-east1-aisler-runner.cloudfunctions.net/elitePolar$action").openConnection() as HttpURLConnection
            try {
                connection.requestMethod = "POST"; connection.connectTimeout = 15000; connection.readTimeout = 30000
                connection.doOutput = true; connection.setRequestProperty("Content-Type", "application/json")
                connection.setRequestProperty("Authorization", "Bearer $token")
                connection.outputStream.use { it.write("{\"data\":{}}".toByteArray()) }
                if (connection.responseCode != 200) throw IOException("Polar indisponível. Confira sua conexão e tente novamente.")
                JSONObject(connection.inputStream.bufferedReader().use { it.readText() }).getJSONObject("result")
            } finally { connection.disconnect() }
        }
    }
}
