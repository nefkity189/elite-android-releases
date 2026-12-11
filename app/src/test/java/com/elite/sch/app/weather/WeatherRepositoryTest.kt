package com.elite.sch.app.weather

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class WeatherRepositoryTest {
    @Test fun coolerHourUsesFutureForecastAndExcludesThunder() = runBlocking {
        val start = now
        val repo = WeatherRepository(object : WeatherProvider {
            override suspend fun fetch(latitude: Double, longitude: Double, lastModified: String?) = WeatherResponse(
                null, start + 3 * 3_600_000, null, listOf(
                    WeatherReading(start, 32.0, 60.0, 1.0),
                    WeatherReading(start + 3_600_000, 18.0, 60.0, 1.0, symbol = "thunder"),
                    WeatherReading(start + 2 * 3_600_000, 24.0, 60.0, 1.0)), "MET Norway", true)
        }) { now }
        assertEquals(24.0, repo.current("a", 0.0, 0.0)!!.coolerHour!!.temperatureC, 0.0)
    }
    @Test fun metForecastMovesToTheCurrentHourWithoutNewProviderCallsForThreeHours() = runBlocking {
        val start = now
        val repo = WeatherRepository(object : WeatherProvider {
            override suspend fun fetch(latitude: Double, longitude: Double, lastModified: String?): WeatherResponse {
                calls++
                return WeatherResponse(null, start + 3 * 3_600_000, null,
                    (0..4).map { WeatherReading(start + it * 3_600_000, 28.0 + it, 80.0, 2.0) }, "MET Norway", true)
            }
        }) { now }
        assertEquals(28.0, repo.current("a", 0.0, 0.0)!!.reading.temperatureC, 0.0)
        now += 70 * 60_000
        val next = repo.current("a", 0.0, 0.0)!!
        assertEquals(29.0, next.reading.temperatureC, 0.0)
        assertFalse(next.stale)
        assertTrue(next.forecast)
        assertEquals("MET Norway", next.source)
        assertEquals(1, calls)
    }
    private var now = 1_800_000_000_000L
    private var calls = 0
    private var fail = false
    private val provider = object : WeatherProvider {
        override suspend fun fetch(latitude: Double, longitude: Double, lastModified: String?): WeatherResponse {
            calls++
            if (fail) error("offline")
            return WeatherResponse(null, now + 25 * 60_000, null,
                listOf(WeatherReading(now, 28.0, 90.0, 2.0)))
        }
    }

    @Test fun cachesSameGridFor25MinutesAndDoesNotRetryFailuresEveryScreenVisit() = runBlocking {
        val repo = WeatherRepository(provider) { now }
        assertNotNull(repo.current("a", -15.61, -56.11))
        now += 24 * 60_000
        assertFalse(repo.current("a", -15.62, -56.12)!!.stale)
        assertEquals(1, calls)
        now += 60_000; fail = true
        assertTrue(repo.current("a", -15.61, -56.11)!!.stale)
        assertTrue(repo.current("a", -15.61, -56.11)!!.stale)
        assertEquals(2, calls)
    }

    @Test fun neverShowsAnotherAccountOrGridAndDropsReadingsOlderThan3Hours() = runBlocking {
        val repo = WeatherRepository(provider) { now }
        repo.current("a", 0.0, 0.0)
        fail = true
        assertNull(repo.current("a", 1.0, 1.0))
        assertNull(repo.current("b", 0.0, 0.0))
        fail = false; repo.current("c", 0.0, 0.0)
        now += 3 * 3_600_000 + 1; fail = true
        assertNull(repo.current("c", 0.0, 0.0))
    }

    @Test fun propagatesLifecycleCancellation() = runBlocking {
        val repo = WeatherRepository(object : WeatherProvider {
            override suspend fun fetch(latitude: Double, longitude: Double, lastModified: String?): WeatherResponse = throw CancellationException()
        }) { now }
        try { repo.current("a", 0.0, 0.0); org.junit.Assert.fail("Expected cancellation") }
        catch (_: CancellationException) { }
    }

    @Test fun providerReturningOldConditionsDoesNotTurnThemIntoAFreshReading() = runBlocking {
        val repo = WeatherRepository(object : WeatherProvider {
            override suspend fun fetch(latitude: Double, longitude: Double, lastModified: String?) =
                WeatherResponse(null, now + 600_000, null, listOf(WeatherReading(now - 30 * 60_000, 28.0, 90.0, 2.0)))
        }) { now }
        assertTrue(repo.current("a", 0.0, 0.0)!!.stale)
    }
}
