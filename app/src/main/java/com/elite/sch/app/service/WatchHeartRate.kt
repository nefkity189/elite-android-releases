package com.elite.sch.app.service

import android.content.Context
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import kotlinx.coroutines.CancellationException
import java.time.Instant

/** Resumo dos batimentos de uma corrida, lidos do Health Connect (gravados pelo relógio). */
data class WatchHeartSummary(
    val avg: Int,
    val min: Int,
    val max: Int,
    val samples: Int,
    /** Parte das medições em cada zona (5 valores, soma ~1). */
    val zoneShare: List<Float>,
    /** Nome amigável do app que gravou os dados (ex.: Garmin Connect), se conhecido. */
    val source: String?
)

sealed interface WatchHeartState {
    object Loading : WatchHeartState
    /** Aparelho sem suporte ao Health Connect: o cartão não aparece. */
    object Hidden : WatchHeartState
    object UpdateRequired : WatchHeartState
    object NeedsPermission : WatchHeartState
    object NoData : WatchHeartState
    object Error : WatchHeartState
    data class Ready(val summary: WatchHeartSummary) : WatchHeartState
}

object WatchHeartRate {
    val readPermission: String by lazy { HealthPermission.getReadPermission(HeartRateRecord::class) }

    private const val MAX_PAGES = 20

    fun sourceLabel(packageName: String?): String? = when {
        packageName == null -> null
        packageName.startsWith("com.garmin") -> "Garmin Connect"
        packageName == "com.sec.android.app.shealth" -> "Samsung Health"
        packageName.startsWith("com.huami") || packageName.startsWith("com.xiaomi.hm") -> "Zepp"
        packageName.startsWith("com.google.android.apps.fitness") -> "Google Fit"
        packageName.startsWith("com.fitbit") -> "Fitbit"
        packageName.startsWith("com.polar") -> "Polar"
        packageName.startsWith("com.suunto") || packageName.startsWith("fi.suunto") -> "Suunto"
        else -> null
    }

    /** Mesma regra de zonas usada na tela de Saúde e sensores. */
    fun zoneOf(bpm: Int, maxHeartRate: Int): Int =
        ((bpm * 100 / maxHeartRate - 50) / 10 + 1).coerceIn(1, 5)

    suspend fun load(context: Context, startMillis: Long, endMillis: Long, maxHeartRate: Int): WatchHeartState {
        when (HealthConnectClient.getSdkStatus(context)) {
            HealthConnectClient.SDK_AVAILABLE -> Unit
            HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED -> return WatchHeartState.UpdateRequired
            else -> return WatchHeartState.Hidden
        }
        if (endMillis <= startMillis) return WatchHeartState.NoData
        return try {
            val client = HealthConnectClient.getOrCreate(context)
            if (readPermission !in client.permissionController.getGrantedPermissions()) return WatchHeartState.NeedsPermission
            val start = Instant.ofEpochMilli(startMillis)
            val end = Instant.ofEpochMilli(endMillis)
            val values = ArrayList<Int>()
            val perOrigin = HashMap<String, Int>()
            var token: String? = null
            var pages = 0
            do {
                val response = client.readRecords(
                    ReadRecordsRequest(
                        recordType = HeartRateRecord::class,
                        timeRangeFilter = TimeRangeFilter.between(start, end),
                        pageSize = 5000,
                        pageToken = token
                    )
                )
                response.records.forEach { record ->
                    val origin = record.metadata.dataOrigin.packageName
                    record.samples.forEach { sample ->
                        val bpm = sample.beatsPerMinute.toInt()
                        if (!sample.time.isBefore(start) && !sample.time.isAfter(end) && bpm in 30..250) {
                            values.add(bpm)
                            perOrigin[origin] = (perOrigin[origin] ?: 0) + 1
                        }
                    }
                }
                token = response.pageToken?.takeIf { it.isNotEmpty() }
                pages++
            } while (token != null && pages < MAX_PAGES)
            if (values.isEmpty()) return WatchHeartState.NoData
            val counts = IntArray(5)
            values.forEach { counts[zoneOf(it, maxHeartRate) - 1]++ }
            val topOrigin = perOrigin.maxByOrNull { it.value }?.key
            WatchHeartState.Ready(
                WatchHeartSummary(
                    avg = values.average().toInt(),
                    min = values.minOrNull() ?: 0,
                    max = values.maxOrNull() ?: 0,
                    samples = values.size,
                    zoneShare = counts.map { it.toFloat() / values.size },
                    source = sourceLabel(topOrigin)
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (_: SecurityException) {
            WatchHeartState.NeedsPermission
        } catch (e: Exception) {
            android.util.Log.w("WatchHeartRate", "Falha ao ler batimentos do Health Connect", e)
            WatchHeartState.Error
        }
    }
}
