package com.elite.sch.app.weather

import com.google.android.gms.tasks.Task
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/** Provider key stays in Firebase Secret Manager, never in this client. */
class WeatherApiProvider : WeatherProvider {
    override suspend fun fetch(latitude: Double, longitude: Double, lastModified: String?): WeatherResponse = withTimeout(5_000) {
        val (lat, lon) = weatherGrid(latitude, longitude)
        val user = FirebaseAuth.getInstance().currentUser ?: throw IOException("Weather requires sign-in")
        val token = user.getIdToken(false).weatherAwait().token ?: throw IOException("Weather authentication unavailable")
        val appCheck = FirebaseAppCheck.getInstance().getAppCheckToken(false).weatherAwait().token
        val connection = URL("https://southamerica-east1-aisler-runner.cloudfunctions.net/eliteWeather").openConnection() as HttpURLConnection
        connection.requestMethod = "POST"
        connection.connectTimeout = 4_500
        connection.readTimeout = 4_500
        connection.instanceFollowRedirects = false
        connection.doOutput = true
        connection.setRequestProperty("Content-Type", "application/json")
        connection.setRequestProperty("Authorization", "Bearer $token")
        connection.setRequestProperty("X-Firebase-AppCheck", appCheck)
        val payload = JSONObject().put("data", JSONObject().put("latitude", lat).put("longitude", lon)).toString()
        coroutineScope {
            val call = async(Dispatchers.IO) {
                connection.outputStream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }
                if (connection.responseCode != 200) throw IOException("Weather unavailable")
                connection.inputStream.use { parseWeatherApiResponse(readWeatherBody(it), System.currentTimeMillis()) }
            }
            try { call.await() } finally { connection.disconnect() }
        }
    }
}

internal fun parseWeatherApiResponse(body: String, now: Long): WeatherResponse {
    val data = JSONObject(body).getJSONObject("result")
    require(data.getString("source") == "WeatherAPI.com")
    val time = data.getLong("timeMillis")
    val expires = data.getLong("validUntil")
    require(time <= now + 300_000 && now - time <= 3 * 3_600_000 && expires > now && expires <= now + 25 * 60_000)
    val reading = WeatherReading(time, data.getDouble("temperatureC"), data.getDouble("humidityPercent"),
        data.getDouble("windMetersPerSecond"), data.getDouble("rainMillimeters"), data.optString("symbol"))
    return WeatherResponse(null, expires, null, listOf(reading))
}

internal suspend fun <T> Task<T>.weatherAwait(): T = suspendCancellableCoroutine { continuation ->
    addOnSuccessListener { if (continuation.isActive) continuation.resume(it) }
    addOnFailureListener { if (continuation.isActive) continuation.resumeWithException(it) }
    addOnCanceledListener { continuation.cancel() }
}
