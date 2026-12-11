package com.elite.sch.app.weather

import android.app.Application
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class)
class WeatherApiResponseTest {
    private val now = 1_800_000_000_000L
    private fun response(humidity: Int = 90, time: Long = now, expiry: Long = now + 600_000) = """{"result":{
        "timeMillis":$time,"validUntil":$expiry,"temperatureC":28,"humidityPercent":$humidity,
        "windMetersPerSecond":2,"rainMillimeters":0,"symbol":"thunder","source":"WeatherAPI.com"}}"""

    @Test fun validResponsePreservesHumidityTimeAndThunderWithoutRequiringProviderKey() {
        val parsed = parseWeatherApiResponse(response(), now)
        assertEquals(90.0, parsed.readings!!.single().humidityPercent, 0.0)
        assertEquals("thunder", parsed.readings!!.single().symbol)
        assertEquals(now + 600_000, parsed.expiresAt)
        assertNull(parsed.body)
    }

    @Test fun expiredFutureStaleOrInvalidValuesAreRejected() {
        for (body in listOf(response(101), response(time = now + 600_000),
            response(time = now - 4 * 3_600_000), response(expiry = now),
            response().replace("WeatherAPI.com", "unknown"))) {
            assertThrows(IllegalArgumentException::class.java) { parseWeatherApiResponse(body, now) }
        }
    }
}
