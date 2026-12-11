package com.elite.sch.app.weather

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.time.Instant
import kotlin.coroutines.coroutineContext
import kotlin.math.round

data class WeatherResponse(val body: String?, val expiresAt: Long, val lastModified: String?, val readings: List<WeatherReading>? = null,
    val source: String = "WeatherAPI.com", val forecast: Boolean = false)
interface WeatherProvider {
    suspend fun fetch(latitude: Double, longitude: Double, lastModified: String?): WeatherResponse
}

internal fun weatherGrid(latitude: Double, longitude: Double): Pair<Double, Double> {
    require(latitude.isFinite() && latitude in -90.0..90.0 && longitude.isFinite() && longitude in -180.0..180.0)
    return round(latitude * 10) / 10 to round(longitude * 10) / 10
}

class MetNorwayProvider : WeatherProvider {
    override suspend fun fetch(latitude: Double, longitude: Double, lastModified: String?): WeatherResponse = withContext(Dispatchers.IO) {
        val (lat, lon) = weatherGrid(latitude, longitude)
        val user = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser ?: throw IOException("Weather requires sign-in")
        val token = user.getIdToken(false).weatherAwait().token ?: throw IOException("Weather authentication unavailable")
        val connection = URL("https://southamerica-east1-aisler-runner.cloudfunctions.net/eliteWeatherMet").openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = 10_000
            connection.readTimeout = 10_000
            connection.requestMethod = "POST"
            connection.doOutput = true
            connection.instanceFollowRedirects = false
            connection.setRequestProperty("Authorization", "Bearer $token")
            connection.setRequestProperty("Content-Type", "application/json")
            val payload = JSONObject().put("data", JSONObject().put("latitude", lat).put("longitude", lon)).toString()
            connection.outputStream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }
            val code = connection.responseCode
            coroutineContext.ensureActive()
            if (code != 200) throw IOException("Forecast unavailable")
            val result = connection.inputStream.use { JSONObject(readWeatherBody(it)).getJSONObject("result") }
            require(result.getString("source") == "MET Norway")
            val expires = result.getLong("validUntil")
            require(expires > System.currentTimeMillis())
            WeatherResponse(result.getString("body"), expires, null, source = "MET Norway", forecast = true)
        } finally { connection.disconnect() }
    }
}

internal fun readWeatherBody(stream: InputStream): String {
    val bytes = ByteArray(512_001)
    var size = 0
    while (size < bytes.size) {
        val count = stream.read(bytes, size, bytes.size - size)
        if (count < 0) break
        size += count
    }
    require(size <= 512_000) { "Weather payload too large" }
    return String(bytes, 0, size, Charsets.UTF_8)
}

internal fun parseWeather(body: String): List<WeatherReading> {
    val series = JSONObject(body).getJSONObject("properties").getJSONArray("timeseries")
    return (0 until minOf(series.length(), 72)).map { index ->
        val row = series.getJSONObject(index)
        val data = row.getJSONObject("data")
        val details = data.getJSONObject("instant").getJSONObject("details")
        val hour = data.optJSONObject("next_1_hours")
        WeatherReading(Instant.parse(row.getString("time")).toEpochMilli(), details.getDouble("air_temperature"),
            details.getDouble("relative_humidity"), details.getDouble("wind_speed"),
            hour?.optJSONObject("details")?.takeIf { it.has("precipitation_amount") }?.getDouble("precipitation_amount"),
            hour?.optJSONObject("summary")?.optString("symbol_code").orEmpty())
    }.also { require(it.isNotEmpty()) }
}
