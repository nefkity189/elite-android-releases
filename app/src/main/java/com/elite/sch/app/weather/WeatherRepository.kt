package com.elite.sch.app.weather

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

data class CachedWeather(val reading: WeatherReading, val expiresAt: Long, val stale: Boolean = false,
    val source: String = "WeatherAPI.com", val forecast: Boolean = false, val coolerHour: WeatherReading? = null)

internal class WeatherRepository(
    private val provider: WeatherProvider,
    private val clock: () -> Long = System::currentTimeMillis
) {
    private val mutex = Mutex()
    private var owner: String? = null
    private var nextAttempt = 0L
    private val cache = linkedMapOf<Pair<Double, Double>, WeatherResponse>()
    private fun WeatherResponse.at(now: Long): CachedWeather? {
        val reading = readings.orEmpty().filter { now - it.timeMillis in 0..3 * 3_600_000L }.maxByOrNull { it.timeMillis } ?: return null
        val staleAfter = if (forecast) 3_600_000 else 25 * 60_000
        val stale = now - reading.timeMillis > staleAfter || expiresAt <= now
        val cooler = if (forecast && !stale) readings.orEmpty().filter {
            it.timeMillis in (now + 3_600_000)..(now + 12 * 3_600_000) &&
                !WeatherAssessor.assess(it).thunder && it.feelsLikeC <= reading.feelsLikeC - 2
        }.minByOrNull { it.feelsLikeC } else null
        return CachedWeather(reading, minOf(expiresAt, reading.timeMillis + 3 * 3_600_000),
            stale, source, forecast, cooler)
    }

    suspend fun current(uid: String, latitude: Double, longitude: Double): CachedWeather? = mutex.withLock {
        require(uid.isNotBlank())
        val cell = weatherGrid(latitude, longitude)
        if (owner != uid) { cache.clear(); nextAttempt = 0; owner = uid }
        val now = clock()
        val previous = cache[cell]?.at(now)
        if (previous != null && previous.expiresAt > now) return@withLock previous
        if (now < nextAttempt) return@withLock previous?.copy(stale = true)
        nextAttempt = now + 600_000
        try {
            val response = provider.fetch(cell.first, cell.second, null)
            val readings = response.readings ?: response.body?.let(::parseWeather).orEmpty()
            val receivedAt = clock()
            val expires = minOf(response.expiresAt, receivedAt + if (response.forecast) 3 * 3_600_000 else 25 * 60_000)
            val entry = response.copy(body = null, expiresAt = expires, readings = readings)
            val current = entry.at(receivedAt) ?: return@withLock previous?.copy(stale = true)
            if (current.expiresAt <= receivedAt) return@withLock previous?.copy(stale = true)
            if (cache.size == 8 && cell !in cache) cache.remove(cache.keys.first())
            cache[cell] = entry
            current
        } catch (_: TimeoutCancellationException) {
            previous?.takeIf { clock() - it.reading.timeMillis <= 3 * 3_600_000 }?.copy(stale = true)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            previous?.takeIf { clock() - it.reading.timeMillis <= 3 * 3_600_000 }?.copy(stale = true)
        }
    }
}

internal val appWeatherRepository by lazy { WeatherRepository(MetNorwayProvider()) }
