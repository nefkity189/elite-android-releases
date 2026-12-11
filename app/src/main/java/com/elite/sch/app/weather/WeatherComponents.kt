package com.elite.sch.app.weather

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.annotation.DrawableRes
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.elite.sch.app.R
import com.elite.sch.app.ui.state.MapPoint
import com.elite.sch.app.ui.theme.*
import com.elite.sch.app.ui.theme.Text as TextColor
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

private fun hasLocationPermission(context: Context) = listOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION)
        .any { ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED }

private fun cachedLocation(context: Context): MapPoint? {
    if (!hasLocationPermission(context)) return null
    val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
    return runCatching {
        manager.getProviders(true).mapNotNull { provider ->
            try { manager.getLastKnownLocation(provider) } catch (_: SecurityException) { null }
        }
            .filter { System.currentTimeMillis() - it.time in 0..3 * 3_600_000L }
            .maxByOrNull { it.time }?.let { MapPoint(it.latitude, it.longitude, it.accuracy, it.time) }
    }.getOrNull()
}

@Composable
internal fun rememberWeather(point: MapPoint? = null): CachedWeather? {
    val features by UpgradeFeatures.state.collectAsState()
    if (!features.weatherChip) return null
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val latestPoint by rememberUpdatedState(point)
    var uid by remember { mutableStateOf<String?>(null) }
    var weather by remember { mutableStateOf<CachedWeather?>(null) }
    DisposableEffect(Unit) {
        val auth = runCatching { FirebaseAuth.getInstance() }.getOrNull()
        val listener = FirebaseAuth.AuthStateListener { uid = it.currentUser?.uid }
        auth?.addAuthStateListener(listener)
        onDispose { auth?.removeAuthStateListener(listener) }
    }
    val pointCell = point?.let { runCatching { weatherGrid(it.latitude, it.longitude) }.getOrNull() }
    LaunchedEffect(uid, lifecycle, pointCell) {
        weather = null
        val user = uid ?: return@LaunchedEffect
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (isActive) {
                val now = System.currentTimeMillis()
                val position = if (!hasLocationPermission(context)) null else
                    latestPoint?.takeIf { now - it.timestampMillis in 0..3 * 3_600_000L } ?: cachedLocation(context)
                weather = try {
                    position?.let { appWeatherRepository.current(user, it.latitude, it.longitude) }
                } catch (cancelled: CancellationException) { throw cancelled }
                catch (_: Exception) { null }
                delay(if (weather == null) 15_000 else 600_000)
            }
        }
    }
    return weather.takeIf { uid != null }
}

/**
 * Chip de clima.
 *
 * compact = false: visual original (ponto de nível + texto "23° sensação 25° · 84%"), usado na tela Hoje.
 * compact = true : versão da corrida ativa, que mora dentro do cabeçalho ao lado do chip de GPS:
 *   área de toque de 48dp, pílula visual de 32dp e três pares ícone + número
 *   (temperatura, sensação térmica e umidade). Ver HANDOFF v3.
 */
@Composable
internal fun WeatherChip(weather: CachedWeather, modifier: Modifier = Modifier, compact: Boolean = false) {
    var details by remember { mutableStateOf(false) }
    val reading = weather.reading
    val assessment = WeatherAssessor.assess(reading)
    val accent = when {
        weather.stale -> TextMuted
        assessment.level == WeatherLevel.HIGH -> RedText
        assessment.level == WeatherLevel.CAUTION || reading.humidityPercent <= 30 -> Amber
        else -> Olive
    }
    if (compact) {
        val temp = reading.temperatureC.roundToInt()
        val feels = reading.feelsLikeC.roundToInt()
        val humidity = reading.humidityPercent.roundToInt()
        val valueColor = if (weather.stale) TextMuted else TextColor
        val description = "Temperatura $temp graus, sensação térmica $feels graus, umidade $humidity por cento" +
            if (weather.stale) ", leitura anterior" else ""
        val pillShape = RoundedCornerShape(16.dp)
        // Caixa externa = área de toque de 48dp (alinhada ao cabeçalho); a pílula visual tem 32dp.
        Box(
            modifier = modifier
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(24.dp))
                .clickable(role = Role.Button) { details = true }
                .testTag("weather_chip")
                .semantics(mergeDescendants = true) { contentDescription = description },
            contentAlignment = Alignment.CenterStart
        ) {
            // O relógio de "leitura anterior" só aparece se couber ao lado do chip de GPS.
            BoxWithConstraints {
                val showStaleClock = weather.stale && maxWidth >= 181.dp
                Row(
                    modifier = Modifier
                        .height(32.dp)
                        .background(Glass, pillShape)
                        .border(1.dp, Line, pillShape)
                        .clip(pillShape)
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    WeatherStat(R.drawable.ic_weather_temp, "$temp°", accent, valueColor)
                    WeatherStat(R.drawable.ic_weather_feels, "$feels°", TextMuted, valueColor)
                    WeatherStat(R.drawable.ic_weather_humidity, "$humidity%", TextMuted, valueColor)
                    if (showStaleClock) {
                        Icon(painterResource(R.drawable.ic_weather_stale), contentDescription = null,
                            tint = TextMuted, modifier = Modifier.size(14.dp))
                    }
                }
            }
        }
    } else {
        Surface(onClick = { details = true }, color = Background, shape = CircleShape,
            border = BorderStroke(1.dp, LineStrong), modifier = modifier.heightIn(min = 48.dp).testTag("weather_chip")) {
            Row(Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(Modifier.size(7.dp).background(accent, CircleShape))
                Text("${reading.temperatureC.roundToInt()}° sensação ${reading.feelsLikeC.roundToInt()}° · ${reading.humidityPercent.roundToInt()}%${if (weather.stale) " · anterior" else ""}",
                    fontFamily = EliteBodyFont, fontSize = 12.sp, color = TextColor)
            }
        }
    }
    if (details) {
        val time = Instant.ofEpochMilli(reading.timeMillis).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("HH:mm"))
        AlertDialog(onDismissRequest = { details = false }, title = { Text("Clima para sua corrida") },
            text = { Text(buildString {
                append("${if (weather.forecast) "Previsão" else "Dados"}: ${weather.source} · $time${if (weather.stale) " · leitura anterior" else ""}.\n")
                if (weather.source == "MET Norway") append("MET Norway · CC BY 4.0 · https://creativecommons.org/licenses/by/4.0/\nSensação térmica calculada pelo ELITE a partir da previsão.\n")
                append("Umidade: ${reading.humidityPercent.roundToInt()}%. Sensação estimada à sombra; não mede a temperatura do corpo nem garante segurança ao correr.\n\n")
                if (!weather.stale) append(assessment.advice + "\n")
                if (!weather.stale) weather.coolerHour?.let { future ->
                    val hour = Instant.ofEpochMilli(future.timeMillis).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("dd/MM HH:mm"))
                    append("Previsão mais fresca: $hour, sensação estimada ${future.feelsLikeC.roundToInt()}°. Confira as condições novamente antes de sair.\n")
                }
                if (reading.humidityPercent >= 80 && reading.temperatureC >= 25)
                    append("Com calor e ar muito úmido, o suor evapora menos. Reduza o esforço e procure um horário mais fresco.\n")
                if (reading.humidityPercent <= 30) append("Ar seco: evite esforço ao ar livre nos horários mais quentes e acompanhe os avisos locais.\n")
                append("Se sentir tontura, fraqueza ou mal-estar, interrompa o exercício e procure um local fresco.")
            }) }, confirmButton = { TextButton(onClick = { details = false }) { Text("Entendi") } })
    }
}

/** Par ícone (14dp) + valor (Inter 12 Medium, algarismos tabulares) do chip compacto. */
@Composable
private fun WeatherStat(@DrawableRes icon: Int, value: String, iconTint: Color, valueColor: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        Icon(painterResource(icon), contentDescription = null, tint = iconTint, modifier = Modifier.size(14.dp))
        Text(value, style = EliteTextStyles.BodySmall.copy(fontWeight = FontWeight.Medium, fontFeatureSettings = "tnum"),
            color = valueColor, maxLines = 1, softWrap = false)
    }
}

/**
 * Só o alerta de clima de 8 s. O chip de clima agora vive no cabeçalho da ActiveRunScreen
 * (WeatherChip(compact = true)); o clima é lido uma única vez lá (rememberWeather) e passado para cá.
 */
@Composable
fun RunWeatherOverlay(weather: CachedWeather?, sessionKey: Long, elapsedSeconds: Long, active: Boolean, modifier: Modifier = Modifier) {
    val features by UpgradeFeatures.state.collectAsState()
    val gate = remember(sessionKey) { WeatherAlertGate() }
    var alert by remember(sessionKey) { mutableStateOf<String?>(null) }
    val assessment = weather?.takeUnless { it.stale }?.let { WeatherAssessor.assess(it.reading) }
    LaunchedEffect(assessment, elapsedSeconds >= 20, active) {
        if (features.weatherAlerts && active && assessment != null && gate.shouldAnnounce(assessment, elapsedSeconds)) {
            alert = weatherRunAdvice(assessment, weather!!.reading)
        }
    }
    LaunchedEffect(alert) { if (alert != null) { delay(8_000); alert = null } }
    Box(modifier.fillMaxSize()) {
        if (features.weatherAlerts && alert != null && active) Surface(shape = RoundedCornerShape(16.dp), color = Background,
            border = BorderStroke(1.dp, Amber), modifier = Modifier.align(Alignment.BottomCenter)
                .padding(start = 17.dp, end = 17.dp, bottom = 166.dp).testTag("weather_run_alert")) {
            Row(Modifier.padding(start = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(alert!!, color = TextColor, fontFamily = EliteBodyFont, fontSize = 13.sp, modifier = Modifier.weight(1f))
                TextButton(onClick = { alert = null }, modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)) { Text("Fechar", color = TextMuted) }
            }
        }
    }
}
