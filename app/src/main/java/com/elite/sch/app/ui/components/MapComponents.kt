package com.elite.sch.app.ui.components

import android.content.Context
import android.view.View
import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.ZoomOutMap
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import com.elite.sch.app.ui.state.MapBaseStyle
import com.elite.sch.app.R
import com.elite.sch.app.ui.state.CameraMode
import com.elite.sch.app.ui.state.MapPoint
import com.elite.sch.app.ui.state.MapPreferences
import com.elite.sch.app.ui.theme.EliteActionOrange
import com.elite.sch.app.ui.theme.EliteBackground
import com.elite.sch.app.ui.theme.EliteBorder
import com.elite.sch.app.ui.theme.EliteCard
import com.elite.sch.app.ui.theme.EliteSpacing
import com.elite.sch.app.ui.theme.EliteTextPrimary
import com.elite.sch.app.ui.theme.EliteTextSecondary
import com.elite.sch.app.ui.theme.EliteTurquoise
import com.elite.sch.app.ui.theme.BrandGradient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.atomic.AtomicReference
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import org.maplibre.android.MapLibre
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.Style
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.sources.VectorSource
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory

/**
 * Calcula o bearing (ângulo de rotação, em graus, 0 = norte, 90 = leste) entre dois
 * pontos geográficos usando a fórmula do fórum. O resultado é normalizado para [0, 360).
 * Usado para rotacionar a câmera e o marcador do usuário conforme a direção do movimento.
 */
private fun calculateBearing(
    lat1: Double,
    lon1: Double,
    lat2: Double,
    lon2: Double
): Float {
    val lat1Rad = lat1 * PI / 180.0
    val lat2Rad = lat2 * PI / 180.0
    val dLon = (lon2 - lon1) * PI / 180.0

    val y = sin(dLon) * cos(lat2Rad)
    val x = cos(lat1Rad) * sin(lat2Rad) - sin(lat1Rad) * cos(lat2Rad) * cos(dLon)
    val bearingRad = atan2(y, x)
    val bearingDeg = (bearingRad * 180.0 / PI + 360.0) % 360.0
    return bearingDeg.toFloat()
}

/**
 * Converte lista de segmentos (cada segmento = lista de MapPoint) para GeoJSON MultiLineString.
 * Ordem GeoJSON: [longitude, latitude].
 * Pausas entre segmentos aparecem como buracos na linha (sem reta atravessando).
 */
private fun segmentsToGeoJson(segments: List<List<MapPoint>>): String {
    val linesJson = segments
        .filter { it.size >= 2 }
        .joinToString(",") { segment ->
            segment.joinToString(",", "[", "]") { point ->
                "[${point.longitude},${point.latitude}]"
            }
        }
    return """{"type":"Feature","geometry":{"type":"MultiLineString","coordinates":[$linesJson]},"properties":{}}"""
}

/**
 * Componente principal do mapa em tempo real com MapLibre Native.
 *
 * Renderiza:
 * - MultiLineString da rota percorrida (dupla camada: contorno escuro + linha ciano)
 * - Marcador da posição atual do usuário (SymbolLayer com ícone)
 * - Controles de câmera (seguir usuário / ver rota completa / livre)
 *
 * @param points Lista de pontos GPS da corrida atual (ordenados por timestamp)
 * @param currentLocation Localização atual do usuário (pode ser null se GPS não disponível)
 * @param cameraMode Modo de câmera atual
 * @param onCameraModeChange Callback para alterar modo de câmera
 * @param onRecenter Callback para recentralizar no usuário
 * @param mapPreferences Preferências persistidas (mostrar mapa, modo padrão)
 * @param isOfflineMode Se true, usa mapa offline (PMTiles local); se false, usa OpenFreeMap online
 * @param modifier Modifier do Compose
 */
@Composable
fun MapViewComposable(
    points: List<MapPoint>,
    currentLocation: MapPoint?,
    cameraMode: CameraMode,
    onCameraModeChange: (CameraMode) -> Unit,
    onRecenter: () -> Unit,
    mapPreferences: MapPreferences,
    isOfflineMode: Boolean = false,
    darkEnabled: Boolean = false,
    baseStyle: MapBaseStyle = MapBaseStyle.STANDARD,
    showStreetNames: Boolean = true,
    /** Se não for nulo, ancora a bússola pelo topo (TopRight + offset). Nulo = comportamento original (CenterRight + 12dp). */
    compassTopOffset: androidx.compose.ui.unit.Dp? = null,
    /**
     * Altura (dp) do que cobre a base do mapa (barra de ações etc.). Se não for nula, a câmera centraliza o ponto
     * na parte visível acima dessa faixa (padding inferior) em vez do padding superior de 20% usado com o mapa em
     * tela cheia. Nulo = comportamento original.
     */
    cameraBottomInset: androidx.compose.ui.unit.Dp? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val latestCameraMode by rememberUpdatedState(cameraMode)
    val latestCameraModeChange by rememberUpdatedState(onCameraModeChange)
    val mapPaddingPx = with(density) { 48.dp.toPx().toInt() }
    // Thinner route line (3dp main + 1.5x casing = 4.5dp total visual)
    val polylineWidthPx = with(density) { 3.dp.toPx() }

    // Refs para acessar MapLibreMap do lado do View
    val mapViewRef = remember { AtomicReference<MapView?>(null) }
    val mapLibreMapRef = remember { AtomicReference<MapLibreMap?>(null) }
    val compass = rememberDeviceCompass(currentLocation) { reading ->
        reading.heading?.let { heading ->
            mapLibreMapRef.get()?.style?.getLayerAs<SymbolLayer>("user-location-layer")
                ?.setProperties(PropertyFactory.iconRotate(heading))
        }
    }
    val mapReady = remember { mutableStateOf(false) }
    val styleLoaded = remember { mutableStateOf(false) }
    var mapBearing by remember { mutableStateOf(0f) }
    // Versão do estilo - incrementa a cada recarregamento para forçar re-sync dos marcadores
    val styleVersion = remember { mutableStateOf(0) }

    // Segmentos de rota (separados por pausas) - mantemos em estado para detectar mudanças
    val routeSegments = remember { mutableStateOf<List<List<MapPoint>>>(emptyList()) }
    val lastPointsHash = remember { mutableStateOf(0) }

    // Inicialização do MapLibre (necessário antes de usar MapView) - na UI thread
    val mapLibreInitialized = remember { mutableStateOf(false) }
    LaunchedEffect(key1 = context) {
        MapLibre.getInstance(context)
        mapLibreInitialized.value = true
    }

    // Estado para modo offline
    val offlineAssetsReady = remember { mutableStateOf(false) }
    val offlineError = remember { mutableStateOf<String?>(null) }

    // Prepara assets offline (copia PMTiles, glyphs, sprites e estilo para filesDir)
    if (isOfflineMode && !offlineAssetsReady.value && offlineError.value == null) {
        LaunchedEffect(key1 = context) {
            try {
                prepareOfflineAssets(context)
                offlineAssetsReady.value = true
            } catch (e: Exception) {
                offlineError.value = e.message ?: "Erro ao preparar assets offline"
            }
        }
    }

    // Ciclo de vida do MapView vinculado ao LifecycleOwner
    DisposableEffect(key1 = lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            val mapView = mapViewRef.get()
            if (mapView == null) return@LifecycleEventObserver
            when (event) {
                Lifecycle.Event.ON_START -> mapView.onStart()
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                Lifecycle.Event.ON_STOP -> mapView.onStop()
                Lifecycle.Event.ON_DESTROY -> mapViewRef.getAndSet(null)?.onDestroy()
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            // Saiu da tela sem a Activity morrer: libera o MapView (evita vazamento)
            mapViewRef.getAndSet(null)?.let { mv ->
                mv.onPause(); mv.onStop(); mv.onDestroy()
            }
            mapLibreMapRef.set(null)
        }
    }

    // Detecta mudanças nos pontos e reconstrói segmentos (quebra em pausas > 30s)
    DisposableEffect(key1 = points) {
        val hash = points.hashCode()
        if (hash != lastPointsHash.value) {
            lastPointsHash.value = hash
            // Agrupa pontos em segmentos: quebra quando gap > 30 segundos
            val segments = mutableListOf<MutableList<MapPoint>>()
            var currentSegment = mutableListOf<MapPoint>()
            var previousPoint: MapPoint? = null

            points.forEach { point ->
                if (previousPoint != null) {
                    val timeGap = point.timestampMillis - previousPoint.timestampMillis
                    if (timeGap > 30_000L) { // 30 segundos = pausa
                        if (currentSegment.size >= 2) {
                            segments.add(currentSegment)
                        }
                        currentSegment = mutableListOf()
                    }
                }
                currentSegment.add(point)
                previousPoint = point
            }
            if (currentSegment.size >= 2) {
                segments.add(currentSegment)
            }
            routeSegments.value = segments.map { it.toList() }.toList()
        }
        onDispose {}
    }

    // Atualiza a rota no mapa quando segmentos mudam
    DisposableEffect(routeSegments.value, styleLoaded.value, styleVersion.value) {
        if (mapReady.value && styleLoaded.value) {
            val map = mapLibreMapRef.get()
            val style = map?.style
            if (style != null) {
                val geoJson = segmentsToGeoJson(routeSegments.value)
                val source = style.getSourceAs<GeoJsonSource>("route-src")
                source?.setGeoJson(geoJson)
            }
        }
        onDispose {}
    }

    // Atualiza marcador do usuário + marcador de início + ponto atual (vermelho pulsante)
    DisposableEffect(currentLocation, cameraMode, routeSegments.value, styleLoaded.value, styleVersion.value) {
        if (mapReady.value && styleLoaded.value) {
            val map = mapLibreMapRef.get()
            val style = map?.style
            if (style != null) {
                currentLocation?.let { loc ->
                    val latLng = LatLng(loc.latitude, loc.longitude)
                    val geoJson = """{"type":"Feature","geometry":{"type":"Point","coordinates":[${loc.longitude},${loc.latitude}]},"properties":{}}"""

                    // Atualiza localização do usuário (camada de símbolo rotativa)
                    val userSource = style.getSourceAs<GeoJsonSource>("user-location-src")
                    userSource?.setGeoJson(geoJson)

                    // Atualiza ponto atual (círculo vermelho pulsante)
                    val currentSource = style.getSourceAs<GeoJsonSource>("current-point-src")
                    currentSource?.setGeoJson(geoJson)

                    // Bearing dinâmico para FollowUserWithBearing
                    val bearing = compass.get().heading ?: if (cameraMode is CameraMode.FollowUserWithBearing) {
                        val previous = points.lastOrNull { it != currentLocation }
                        if (previous != null) {
                            calculateBearing(
                                previous.latitude, previous.longitude,
                                loc.latitude, loc.longitude
                            )
                        } else {
                            0f
                        }
                    } else {
                        0f
                    }

                    // Atualiza rotação do ícone via property
                    val userLayer = style.getLayerAs<SymbolLayer>("user-location-layer")
                    userLayer?.setProperties(PropertyFactory.iconRotate(bearing))

                    // Move câmera se em modo follow
                    if (cameraMode is CameraMode.FollowUser || cameraMode is CameraMode.FollowUserWithBearing) {
                        if (cameraBottomInset != null) {
                            map?.setPadding(0, 0, 0, with(density) { cameraBottomInset.toPx() }.toInt())
                        } else {
                            map?.setPadding(0, ((mapViewRef.get()?.height ?: 0) * 0.20f).toInt(), 0, 0)
                        }
                        val cameraPosition = CameraPosition.Builder()
                            .target(latLng)
                            .zoom(17.0)
                            .bearing(0.0)
                            .tilt(0.0)
                            .build()
                        if (cameraMode is CameraMode.FollowUserWithBearing) map.moveCamera(CameraUpdateFactory.newCameraPosition(cameraPosition))
                        else map.animateCamera(CameraUpdateFactory.newCameraPosition(cameraPosition), 500, null)
                    }
                } ?: run {
                    // Limpa localização se null
                    val source = style.getSourceAs<GeoJsonSource>("user-location-src")
                    source?.setGeoJson("""{"type":"FeatureCollection","features":[]}""")
                    val currentSource = style.getSourceAs<GeoJsonSource>("current-point-src")
                    currentSource?.setGeoJson("""{"type":"FeatureCollection","features":[]}""")
                }

                // Atualiza marcador de início (primeiro ponto da rota) - ponto verde
                val firstPoint = routeSegments.value.firstOrNull()?.firstOrNull()
                firstPoint?.let { startLoc ->
                    val startGeoJson = """{"type":"Feature","geometry":{"type":"Point","coordinates":[${startLoc.longitude},${startLoc.latitude}]},"properties":{}}"""
                    val startSource = style.getSourceAs<GeoJsonSource>("start-point-src")
                    startSource?.setGeoJson(startGeoJson)
                }
            }
        }
        onDispose {}
    }

    // Ajusta câmera para "ver rota completa" quando modo muda
    DisposableEffect(cameraMode, routeSegments.value, styleLoaded.value, styleVersion.value) {
        if (mapReady.value && styleLoaded.value) {
            val map = mapLibreMapRef.get()
            if (map != null && cameraMode is CameraMode.ShowFullRoute && routeSegments.value.isNotEmpty()) {
                val builder = LatLngBounds.Builder()
                routeSegments.value.forEach { segment ->
                    segment.forEach { p ->
                        builder.include(LatLng(p.latitude, p.longitude))
                    }
                }
                currentLocation?.let { loc ->
                    builder.include(LatLng(loc.latitude, loc.longitude))
                }
                val bounds = builder.build()
                val padding = mapPaddingPx
                if (cameraBottomInset != null) {
                    map.setPadding(0, 0, 0, with(density) { cameraBottomInset.toPx() }.toInt())
                }
                map.animateCamera(CameraUpdateFactory.newLatLngBounds(bounds, padding), 500, null)
            }
        }
        onDispose {}
    }

    // ===== Dynamic style reload when darkEnabled, baseStyle, or showStreetNames change =====
    DisposableEffect(darkEnabled, baseStyle, showStreetNames, styleLoaded.value) {
        if (mapReady.value && styleLoaded.value) {
            val map = mapLibreMapRef.get()
            val style = map?.style
            if (map != null && style != null) {
                // Determine the style URL based on darkEnabled and baseStyle
                val styleUrl = if (darkEnabled) {
                    MapBaseStyle.DARK.url
                } else {
                    baseStyle.url
                }

                // Reload the style
                map.setStyle(styleUrl) { newStyle: Style ->
                    // Hide street labels if showStreetNames is false
                    if (!showStreetNames) {
                        hideAllLabels(newStyle)
                    }
                    // Re-setup our custom layers (route, user location, markers)
                    setupMapLayers(newStyle, polylineWidthPx, darkEnabled)
                    styleLoaded.value = true
                    // Increment style version to trigger re-sync of user location and markers
                    styleVersion.value++
                }
            }
        }
        onDispose {}
    }

    // MapView via AndroidView - aguarda inicialização do MapLibre
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(EliteBackground)
    ) {
        // Mostra placeholder enquanto MapLibre inicializa
        if (!mapLibreInitialized.value) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(EliteBackground),
                contentAlignment = Alignment.Center
            ) {
                androidx.compose.material3.CircularProgressIndicator(
                    modifier = Modifier.size(48.dp),
                    color = EliteTurquoise
                )
            }
        } else {
            androidx.compose.ui.viewinterop.AndroidView(
                factory = { ctx ->
                    MapView(ctx).also { mv ->
                        // O MapView nasce DEPOIS de ON_START/ON_RESUME já terem passado, então
                        // chamamos o ciclo de vida na mão (sem isso o mapa não carrega os tiles).
                        mapViewRef.set(mv)
                        mv.onCreate(null)
                        val st = lifecycleOwner.lifecycle.currentState
                        if (st.isAtLeast(Lifecycle.State.STARTED)) mv.onStart()
                        if (st.isAtLeast(Lifecycle.State.RESUMED)) mv.onResume()

                        mv.getMapAsync { map ->
                            mapLibreMapRef.set(map)
                            mapReady.value = true
                            map.addOnCameraMoveListener { mapBearing = map.cameraPosition.bearing.toFloat() }
                            map.uiSettings.apply {
                                isCompassEnabled = false
                                setCompassFadeFacingNorth(false)
                                setCompassGravity(android.view.Gravity.TOP or android.view.Gravity.LEFT)
                                setCompassMargins(0, 0, mapPaddingPx / 3, mapPaddingPx * 2)
                                isRotateGesturesEnabled = true
                                isTiltGesturesEnabled = true
                                isZoomGesturesEnabled = true
                                isScrollGesturesEnabled = true
                                isQuickZoomGesturesEnabled = true
                            }
                            map.addOnCameraMoveStartedListener { reason ->
                                if (reason == MapLibreMap.OnCameraMoveStartedListener.REASON_API_GESTURE && latestCameraMode !is CameraMode.Free) latestCameraModeChange(CameraMode.Free)
                            }

                            // Carrega estilo baseado no modo (online ou offline)
                            if (isOfflineMode) {
                                // Modo offline: carrega estilo local com PMTiles
                                loadOfflineStyle(map, context, styleLoaded, polylineWidthPx, darkEnabled, baseStyle, showStreetNames)
                            } else {
                                // Modo online: usa estilo baseado em darkEnabled e baseStyle
                                val styleUrl = if (darkEnabled) {
                                    MapBaseStyle.DARK.url
                                } else {
                                    baseStyle.url
                                }
                                map.setStyle(styleUrl) { style: Style ->
                                    if (!showStreetNames) hideAllLabels(style)
                                    setupMapLayers(style, polylineWidthPx, darkEnabled)
                                    styleLoaded.value = true
                                }
                            }
                        }
                    }
                },
                update = { mv ->
                    // Intencionalmente vazio - ciclo de vida gerenciado pelo DisposableEffect acima
                },
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(16.dp))
            )
        }
        if (mapReady.value) {
            Box((if (compassTopOffset != null) Modifier.align(androidx.compose.ui.AbsoluteAlignment.TopRight).offset(y = compassTopOffset) else Modifier.align(androidx.compose.ui.AbsoluteAlignment.CenterRight).offset(y = 12.dp)).padding(end = 16.dp).size(48.dp).semantics { contentDescription = "Bússola: norte do mapa" }, contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    drawCircle(Color(0xEE10110F))
                    val r = size.minDimension / 2
                    for (i in 0 until 16) rotate(i * 22.5f) {
                        drawLine(Color.White.copy(alpha = if (i % 4 == 0) .9f else .4f), Offset(center.x, center.y - r * .82f), Offset(center.x, center.y - r * .70f), strokeWidth = 1.5.dp.toPx())
                    }
                    rotate(-mapBearing) {
                        val tip = Path().apply { moveTo(center.x, center.y - r * .94f); lineTo(center.x - r * .13f, center.y - r * .68f); lineTo(center.x + r * .13f, center.y - r * .68f); close() }
                        drawPath(tip, Color(0xFFD12B2B))
                    }
                }
                Text("N", color = Color.White, fontSize = 18.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
            }
        }
    }
}

/**
 * Mapa compacto para o cartão "Corridas recentes" no TodayScreen.
 * Reutiliza a mesma lógica de normalização do RouteNormalizer (Canvas puro, sem MapLibre).
 */
@Composable
fun MiniRouteMap(
    points: List<MapPoint>,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current

    androidx.compose.foundation.Canvas(
        modifier = modifier
            .fillMaxSize()
            .background(EliteBackground)
            .clip(RoundedCornerShape(12.dp))
    ) {
        if (points.size < 2) return@Canvas

        val coords = points.map { com.elite.sch.app.tracker.RoutePointCoord(it.latitude, it.longitude) }
        val normalized = com.elite.sch.app.tracker.RouteNormalizer.normalize(coords)
        val pixelPoints = com.elite.sch.app.tracker.RouteNormalizer.toCanvasOffsets(
            normalizedPoints = normalized,
            widthPx = size.width,
            heightPx = size.height,
            paddingPx = 4f
        )

        if (pixelPoints.size >= 2) {
            val path = androidx.compose.ui.graphics.Path().apply {
                moveTo(pixelPoints.first().first, pixelPoints.first().second)
                for (i in 1 until pixelPoints.size) {
                    lineTo(pixelPoints[i].first, pixelPoints[i].second)
                }
            }
            drawPath(
                path = path,
                brush = BrandGradient,
                style = androidx.compose.ui.graphics.drawscope.Stroke(
                    width = 3.5f,
                    cap = androidx.compose.ui.graphics.StrokeCap.Round,
                    join = androidx.compose.ui.graphics.StrokeJoin.Round
                )
            )
            drawCircle(
                color = EliteTurquoise,
                radius = 4f,
                center = androidx.compose.ui.geometry.Offset(pixelPoints.first().first, pixelPoints.first().second)
            )
            drawCircle(
                color = EliteActionOrange,
                radius = 4f,
                center = androidx.compose.ui.geometry.Offset(pixelPoints.last().first, pixelPoints.last().second)
            )
        }
    }
}

/**
 * Tela full-screen opcional para ver a rota completa com mais detalhes.
 */
@Composable
fun MapScreen(
    points: List<MapPoint>,
    currentLocation: MapPoint?,
    cameraMode: CameraMode,
    onCameraModeChange: (CameraMode) -> Unit,
    onRecenter: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(EliteBackground)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(EliteSpacing.md),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Mapa da Corrida",
                    style = androidx.compose.material3.MaterialTheme.typography.titleLarge,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                    color = EliteTextPrimary
                )
                androidx.compose.material3.IconButton(
                    onClick = onClose,
                    modifier = Modifier
                        .size(48.dp)
                        .semantics { contentDescription = "Fechar mapa" }
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = null,
                        tint = EliteTextPrimary,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            MapViewComposable(
                points = points,
                currentLocation = currentLocation,
                cameraMode = cameraMode,
                onCameraModeChange = onCameraModeChange,
                onRecenter = onRecenter,
                mapPreferences = MapPreferences(),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = EliteSpacing.md, vertical = EliteSpacing.md)
            )
        }
    }
}

/**
 * Esconde TODO texto/ícone do mapa base (nomes de ruas, bairros, POIs, números).
 * Chamar ANTES de setupMapLayers (que adiciona o nosso SymbolLayer do usuário).
 */
private fun hideAllLabels(style: Style) {
    style.layers.filterIsInstance<SymbolLayer>().forEach { layer ->
        layer.setProperties(PropertyFactory.visibility("none"))
    }
}

/**
 * Configura as camadas do mapa (rota + localização do usuário + marcadores) - comum para online/offline
 */
private fun setupMapLayers(
    style: Style,
    polylineWidthPx: Float,
    darkEnabled: Boolean = false
) {
    // Cria fonte para a rota (GeoJSON MultiLineString)
    val routeSource = GeoJsonSource("route-src", """{"type":"FeatureCollection","features":[]}""")
    style.addSource(routeSource)

    // Cores adaptativas para dark mode
    val casingColor = if (darkEnabled) {
        android.graphics.Color.parseColor("#FFFFFF") // Branco para contorno no dark
    } else {
        android.graphics.Color.parseColor("#0B3D47") // Azul escuro para contorno no light
    }
    val lineColor = if (darkEnabled) {
        android.graphics.Color.parseColor("#00FFFF") // Ciano brilhante para linha no dark
    } else {
        android.graphics.Color.parseColor("#00B4D8") // Azul ciano para linha no light
    }

    // Contorno por baixo (casing) - técnica da lição Maps v2
    val casingLayer = LineLayer("route-casing", "route-src").withProperties(
        PropertyFactory.lineColor(casingColor),
        PropertyFactory.lineWidth(polylineWidthPx * 1.7f),
        PropertyFactory.lineCap("round"),
        PropertyFactory.lineJoin("round")
    )
    style.addLayer(casingLayer)

    // Linha principal, fina e clara, por cima
    val lineLayer = LineLayer("route-line", "route-src").withProperties(
        PropertyFactory.lineColor(lineColor),
        PropertyFactory.lineWidth(polylineWidthPx.toFloat()),
        PropertyFactory.lineCap("round"),
        PropertyFactory.lineJoin("round")
    )
    style.addLayer(lineLayer)

    // Fonte para localização do usuário (Point)
    val userSource = GeoJsonSource("user-location-src", """{"type":"FeatureCollection","features":[]}""")
    style.addSource(userSource)
    val arrow = createDirectionBeam()
    style.addImage("user-location-icon", arrow)

    // Camada de símbolo para o usuário (ícone rotativo)
    val userLayer = SymbolLayer("user-location-layer", "user-location-src").withProperties(
        PropertyFactory.iconImage("user-location-icon"),
        PropertyFactory.iconSize(1f),
        PropertyFactory.iconAllowOverlap(true),
        PropertyFactory.iconIgnorePlacement(true),
        PropertyFactory.iconRotate(0f),
        PropertyFactory.iconRotationAlignment("map"),
        PropertyFactory.iconPitchAlignment("viewport"),
        PropertyFactory.iconAnchor("center")
    )
    style.addLayer(userLayer)

    // === NOVOS MARCADORES: Início (verde) e localização atual (vermelho pulsante) ===

    // Marcador de início (ponto verde) - usa CircleLayer para ponto simples
    val startSource = GeoJsonSource("start-point-src", """{"type":"FeatureCollection","features":[]}""")
    style.addSource(startSource)

    val startLayer = CircleLayer("start-point-layer", "start-point-src").withProperties(
        PropertyFactory.circleColor(android.graphics.Color.parseColor("#00C853")), // Verde vibrante
        PropertyFactory.circleRadius(8f),
        PropertyFactory.circleStrokeWidth(2f),
        PropertyFactory.circleStrokeColor(android.graphics.Color.WHITE),
        PropertyFactory.circleOpacity(1f)
    )
    style.addLayer(startLayer)

    // Marcador de localização atual (ponto vermelho pulsante) - usa CircleLayer com animação
    val currentSource = GeoJsonSource("current-point-src", """{"type":"FeatureCollection","features":[]}""")
    style.addSource(currentSource)

    val currentLayer = CircleLayer("current-point-layer", "current-point-src").withProperties(
        PropertyFactory.circleColor(android.graphics.Color.parseColor("#FF1744")), // Vermelho vibrante
        PropertyFactory.circleRadius(10f),
        PropertyFactory.circleStrokeWidth(3f),
        PropertyFactory.circleStrokeColor(android.graphics.Color.WHITE),
        PropertyFactory.circleOpacity(1f)
    )
    style.addLayer(currentLayer)
}

/**
 * Carrega estilo offline a partir de assets com PMTiles local
 */
private fun loadOfflineStyle(
    map: MapLibreMap,
    context: Context,
    styleLoaded: androidx.compose.runtime.MutableState<Boolean>,
    polylineWidthPx: Float,
    darkEnabled: Boolean = false,
    baseStyle: MapBaseStyle = MapBaseStyle.STANDARD,
    showStreetNames: Boolean = true
) {
    val filesDir = context.filesDir.absolutePath

    try {
        // Lê o estilo JSON dos assets
        val json = context.assets.open("style_offline.json").bufferedReader().readText()
            .replace("__FILES_DIR__", filesDir)

        // Carrega o estilo
        map.setStyle(Style.Builder().fromJson(json)) { style ->
            if (!showStreetNames) hideAllLabels(style)
            setupMapLayers(style, polylineWidthPx, darkEnabled)
            styleLoaded.value = true
        }
    } catch (e: Exception) {
        // Fallback para estilo online se offline falhar
        val fallbackUrl = if (darkEnabled) {
            MapBaseStyle.DARK.url
        } else {
            baseStyle.url
        }
        map.setStyle(fallbackUrl) { style: Style ->
            if (!showStreetNames) hideAllLabels(style)
            setupMapLayers(style, polylineWidthPx)
            styleLoaded.value = true
        }
    }
}

/**
 * Prepara assets offline copiando PMTiles, glyphs e sprites de assets para filesDir
 */
private suspend fun prepareOfflineAssets(context: Context) {
    val filesDir = context.filesDir
    val coroutineScope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO)

    coroutineScope.launch {
        // Copia PMTiles
        copyAssetToFile(context, "brazil.pmtiles", File(filesDir, "brazil.pmtiles"))

        // Copia glyphs (estrutura de pastas)
        copyAssetDir(context, "glyphs", File(filesDir, "glyphs"))

        // Copia sprites
        copyAssetDir(context, "sprites", File(filesDir, "sprites"))
    }
}

/**
 * Copia um arquivo de assets para o sistema de arquivos
 */
private suspend fun copyAssetToFile(context: Context, assetName: String, destFile: File) {
    if (destFile.exists() && destFile.length() > 0) return

    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        context.assets.open(assetName).use { input ->
            FileOutputStream(destFile).use { output ->
                input.copyTo(output)
            }
        }
    }
}

/**
 * Copia um diretório de assets recursivamente
 */
private suspend fun copyAssetDir(context: Context, assetDir: String, destDir: File) {
    if (destDir.exists() && destDir.listFiles()?.isNotEmpty() == true) return

    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        val assets = context.assets.list(assetDir) ?: return@withContext
        destDir.mkdirs()

        for (asset in assets) {
            val srcPath = "$assetDir/$asset"
            val destFile = File(destDir, asset)

            try {
                val subAssets = context.assets.list(srcPath)
                if (subAssets?.isNotEmpty() == true) {
                    // É um diretório
                    copyAssetDir(context, srcPath, destFile)
                } else {
                    // É um arquivo
                    copyAssetToFile(context, srcPath, destFile)
                }
            } catch (e: Exception) {
                // Ignora arquivos que não podem ser listados
            }
        }
    }
}

internal fun createDirectionBeam(): android.graphics.Bitmap {
    val arrow = android.graphics.Bitmap.createBitmap(128, 128, android.graphics.Bitmap.Config.ARGB_8888)
    // Keep the beam size stable on high-density phones instead of shrinking behind the position dot.
    arrow.density = android.util.DisplayMetrics.DENSITY_DEFAULT
    val canvas = android.graphics.Canvas(arrow)
    val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
    val sector = android.graphics.RectF(5f, 5f, 123f, 123f)
    paint.style = android.graphics.Paint.Style.STROKE
    paint.strokeWidth = 2f
    paint.color = android.graphics.Color.argb(70, 0, 0, 0)
    paint.setShadowLayer(6f, 0f, 3f, android.graphics.Color.argb(120, 0, 0, 0))
    canvas.drawArc(sector, 235f, 70f, true, paint)
    paint.clearShadowLayer()
    paint.style = android.graphics.Paint.Style.FILL
    paint.alpha = 255
    paint.shader = android.graphics.RadialGradient(64f, 64f, 59f,
        android.graphics.Color.argb(190, 255, 255, 255),
        android.graphics.Color.argb(65, 255, 255, 255), android.graphics.Shader.TileMode.CLAMP)
    canvas.drawArc(sector, 235f, 70f, true, paint)
    return arrow
}
