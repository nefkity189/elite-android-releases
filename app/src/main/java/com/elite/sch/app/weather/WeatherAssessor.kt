package com.elite.sch.app.weather

import kotlin.math.exp
import kotlin.math.ln

data class WeatherReading(
    val timeMillis: Long,
    val temperatureC: Double,
    val humidityPercent: Double,
    val windMetersPerSecond: Double,
    val rainMillimeters: Double? = null,
    val symbol: String = ""
) {
    init {
        require(temperatureC.isFinite() && temperatureC in -90.0..65.0)
        require(humidityPercent.isFinite() && humidityPercent in 0.0..100.0)
        require(windMetersPerSecond.isFinite() && windMetersPerSecond in 0.0..120.0)
        require(rainMillimeters == null || rainMillimeters.isFinite() && rainMillimeters >= 0)
    }
    // BOM shade approximation; not WBGT and not an exercise clearance.
    val feelsLikeC: Double get() = temperatureC + 0.33 *
        (humidityPercent / 100 * 6.105 * exp(17.27 * temperatureC / (237.7 + temperatureC))) -
        0.7 * windMetersPerSecond - 4
    // Magnus approximation; zero humidity has no finite dew point.
    val dewPointC: Double? get() {
        if (humidityPercent <= 0 || temperatureC <= -45 || temperatureC > 60) return null
        val gamma = ln(humidityPercent / 100.0) + 17.625 * temperatureC / (243.04 + temperatureC)
        return (243.04 * gamma / (17.625 - gamma)).takeIf { it.isFinite() }
    }
}

enum class WeatherLevel { MILD, CAUTION, HIGH }
internal fun weatherRunReductionPercent(feelsLikeC: Double): Int = when {
    feelsLikeC >= 34 -> 25
    feelsLikeC >= 32 -> 15
    else -> 10
}
data class WeatherAssessment(val level: WeatherLevel, val label: String, val advice: String, val thunder: Boolean = false)

object WeatherAssessor {
    /** Product guidance only: never increases effort or automatically changes a workout. */
    fun assess(reading: WeatherReading): WeatherAssessment = when {
        "thunder" in reading.symbol -> WeatherAssessment(WeatherLevel.HIGH, "Possível trovoada",
            "Evite correr ao ar livre com trovoadas. Procure um local fechado e acompanhe os alertas locais.", true)
        reading.feelsLikeC >= 30 -> WeatherAssessment(WeatherLevel.HIGH, "Calor forte",
            "Prefira um horário mais fresco. Reduza o esforço e faça pausas para se hidratar.")
        reading.temperatureC >= 26.7 && reading.humidityPercent >= 75 -> WeatherAssessment(WeatherLevel.HIGH, "Calor e umidade altos",
            "A umidade dificulta a evaporação do suor. Prefira um horário mais fresco, reduza o esforço e faça pausas.")
        (reading.dewPointC ?: Double.NEGATIVE_INFINITY) >= 24 -> WeatherAssessment(WeatherLevel.HIGH, "Ar muito úmido",
            "O ar está muito úmido. Prefira adiar o treino forte e escolha um horário mais fresco.")
        (reading.dewPointC ?: Double.NEGATIVE_INFINITY) >= 21 -> WeatherAssessment(WeatherLevel.CAUTION, "Ar úmido",
            "A umidade dificulta a evaporação do suor. Corra por esforço confortável e mantenha água por perto.")
        reading.feelsLikeC >= 25 -> WeatherAssessment(WeatherLevel.CAUTION, "Atenção ao calor",
            "Comece leve, procure sombra e mantenha água por perto.")
        reading.temperatureC <= 5 -> WeatherAssessment(WeatherLevel.CAUTION, "Frio",
            "Aqueça aos poucos e escolha roupas adequadas antes de sair.")
        (reading.rainMillimeters ?: 0.0) >= 5 || reading.windMetersPerSecond >= 10 ->
            WeatherAssessment(WeatherLevel.CAUTION, "Atenção ao tempo",
                "Chuva ou vento podem dificultar a corrida. Escolha um percurso protegido e seguro.")
        else -> WeatherAssessment(WeatherLevel.MILD, "Tempo ameno",
            "Mantenha o esforço confortável e observe como você se sente.")
    }
}

/** Session-owned: evaluate only fresh readings, outside competition. */
class WeatherAlertGate(initialHighest: Int = -1, initialThunder: Boolean = false, initialLastAt: Long = -600L) {
    var highest = initialHighest.coerceIn(-1, WeatherLevel.HIGH.ordinal)
        private set
    var thunderAnnounced = initialThunder
        private set
    var lastAt = initialLastAt
        private set
    fun shouldAnnounce(assessment: WeatherAssessment, elapsedSeconds: Long): Boolean {
        if (elapsedSeconds < 20 || elapsedSeconds - lastAt < 600) return false
        val raised = assessment.level.ordinal > highest && assessment.level != WeatherLevel.MILD
        if (!raised && !(assessment.thunder && !thunderAnnounced)) return false
        highest = maxOf(highest, assessment.level.ordinal)
        thunderAnnounced = thunderAnnounced || assessment.thunder
        lastAt = elapsedSeconds
        return true
    }
}

internal fun hydrationReminderDue(assessment: WeatherAssessment, reading: WeatherReading, elapsedSeconds: Long, lastAt: Long): Boolean =
    !assessment.thunder && (reading.feelsLikeC >= 25 || (reading.dewPointC ?: Double.NEGATIVE_INFINITY) >= 21 || (reading.temperatureC >= 26.7 && reading.humidityPercent >= 75)) &&
        elapsedSeconds >= 1200 && elapsedSeconds - lastAt >= 1200

internal fun weatherRunAdvice(assessment: WeatherAssessment, reading: WeatherReading): String = when {
    assessment.thunder -> "Possível trovoada. Evite correr ao ar livre. Procure um local fechado."
    assessment.label == "Calor e umidade altos" -> "Calor e umidade altos. Reduza o esforço, busque um lugar fresco e lembre da hidratação."
    reading.feelsLikeC >= 25 -> "${assessment.label}: sensação de ${kotlin.math.round(reading.feelsLikeC).toInt()} graus. Reduza o esforço e lembre da hidratação."
    else -> "${assessment.label}. ${assessment.advice}"
}
