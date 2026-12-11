package com.elite.sch.app.weather

import java.io.ByteArrayInputStream
import org.junit.Assert.assertEquals
import org.junit.Test

class WeatherBodyTest {
    @Test fun acceptsBodyAtLimit() {
        assertEquals(512_000, readWeatherBody(ByteArrayInputStream(ByteArray(512_000))).length)
        assertEquals("previsão", readWeatherBody(ByteArrayInputStream("previsão".toByteArray())))
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsOversizedBody() {
        readWeatherBody(ByteArrayInputStream(ByteArray(512_001)))
    }
}
