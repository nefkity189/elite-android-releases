package com.elite.sch.app.ui.share

import android.content.Context
import com.elite.sch.app.data.local.entities.RoutePointEntity
import com.elite.sch.app.tracker.ElevationTracker
import com.elite.sch.app.ui.components.ShareCardGenerator

/**
 * Ganho de elevação para os modelos de compartilhamento, calculado com a altitude do GPS do aparelho
 * gravada em cada ponto da rota (RoutePointEntity.altitude, banco v14).
 *
 * É gratuito, funciona offline e não envia nenhuma coordenada para fora do aparelho.
 * Corridas gravadas antes da v14 não têm altitude: devolve null e os modelos simplesmente não mostram "Elevação".
 * Se menos de [MIN_COVERAGE] dos pontos tiver altitude (GPS sem altitude por muito tempo), também devolve null,
 * para não mostrar um ganho calculado em cima de pedaços da rota.
 *
 * A altitude do GPS oscila mais que a do mapa de terreno; por isso o cálculo usa média móvel e histerese
 * (ver [ElevationTracker]).
 */
object ShareElevation {
    private const val MIN_COVERAGE = 0.7
    private const val MIN_SAMPLES = 5

    @Suppress("UNUSED_PARAMETER")
    suspend fun gainMeters(context: Context, points: List<RoutePointEntity>, hideEnds: Boolean): Int? =
        gainMeters(points, hideEnds)

    /** Versão pura (sem Android), testável na JVM. */
    fun gainMeters(points: List<RoutePointEntity>, hideEnds: Boolean): Int? {
        val filtered = ShareCardGenerator.filterRoutePoints(points)
        val used = if (hideEnds) ShareRouteMath.trimEnds(filtered) else filtered
        if (used.size < 2) return null

        val altitudes = used.map { it.altitude?.takeIf { ElevationTracker.isValid(it) } }
        val withAltitude = altitudes.count { it != null }
        if (withAltitude < MIN_SAMPLES || withAltitude < used.size * MIN_COVERAGE) return null
        return ElevationTracker.gainOf(altitudes)
    }
}
