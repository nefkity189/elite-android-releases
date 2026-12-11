package com.elite.sch.app.ui.screens

import android.media.MediaPlayer
import android.graphics.Matrix
import android.graphics.SurfaceTexture
import android.view.Surface
import android.view.TextureView
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.TextButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.platform.testTag
import com.elite.sch.app.ui.theme.Background
import com.elite.sch.app.ui.theme.Text as TextColor
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.elite.sch.app.R
import com.elite.sch.app.ui.theme.EliteDisplayFont
import com.elite.sch.app.ui.theme.rememberReducedMotion
import kotlinx.coroutines.delay

internal const val HOME_HERO_DURATION_MS = 20_000
private val chapters = listOf(
    "Corrida livre" to "Distância, ritmo e percurso em tempo real",
    "Planos de treino" to "Treinos de 2.5k, 5k e 10k por semana",
    "Corrida online" to "Entre na sala e espere a contagem da largada",
    "Ranking e ligas" to "Cada corrida vale pontos na temporada",
    "Conquistas" to "Medalhas e pódio estadual"
)

@Composable
internal fun HomeHero(modifier: Modifier = Modifier, fullScreen: Boolean = false, onClose: (() -> Unit)? = null,
    onRevealPlans: (() -> Unit)? = null) {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    val reduced = rememberReducedMotion()
    var paused by remember { mutableStateOf(false) }
    var expanded by remember { mutableStateOf(false) }
    var visible by remember { mutableStateOf(owner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) }
    var position by remember { mutableIntStateOf(0) }
    var player by remember { mutableStateOf<MediaPlayer?>(null) }
    var ready by remember { mutableStateOf(false) }
    var prepared by remember { mutableStateOf(false) }
    var duration by remember { mutableIntStateOf(HOME_HERO_DURATION_MS) }
    val shouldPlay = rememberUpdatedState(visible && !paused && !reduced && !expanded)
    if (expanded) Dialog(onDismissRequest = { expanded = false },
        properties = DialogProperties(usePlatformDefaultWidth = false)) {
        HomeHero(Modifier.fillMaxSize().background(Background).systemBarsPadding().testTag("home_hero_fullscreen"),
            fullScreen = true, onClose = { expanded = false })
    }
    DisposableEffect(owner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) visible = true
            if (event == Lifecycle.Event.ON_PAUSE) visible = false
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer); player?.release(); player = null }
    }
    LaunchedEffect(visible, paused, reduced, expanded, player, prepared) {
        val activePlayer = player
        if (prepared) runCatching { if (shouldPlay.value) activePlayer?.start() else activePlayer?.pause() }
        while (shouldPlay.value) {
            position = runCatching { activePlayer?.currentPosition ?: 0 }.getOrDefault(0)
            delay(100)
        }
    }
    val chapterDuration = (duration / chapters.size).coerceAtLeast(1)
    val chapter = if (reduced) 0 else (position / chapterDuration).coerceIn(0, chapters.lastIndex)
    Box(modifier.fillMaxWidth().clip(androidx.compose.ui.graphics.RectangleShape)
        .then(if (onRevealPlans != null) Modifier.clickable(onClickLabel = "Escolher treino", onClick = onRevealPlans).testTag("home_hero_touch") else Modifier)) {
        if (!reduced) AndroidView(factory = { viewContext ->
            TextureView(viewContext).apply {
                surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                    private var surface: Surface? = null
                    private fun crop(width: Int, height: Int, videoWidth: Int, videoHeight: Int) {
                        if (width <= 0 || height <= 0 || videoWidth <= 0 || videoHeight <= 0) return
                        val scale = if (fullScreen) minOf(width.toFloat() / videoWidth, height.toFloat() / videoHeight)
                            else maxOf(width.toFloat() / videoWidth, height.toFloat() / videoHeight)
                        val sx = videoWidth * scale / width
                        val sy = videoHeight * scale / height
                        setTransform(Matrix().apply { setScale(sx, sy); postTranslate((width - width * sx) / 2f,
                            if (fullScreen) (height - height * sy) / 2f else 0f) })
                    }
                    override fun onSurfaceTextureAvailable(texture: SurfaceTexture, width: Int, height: Int) {
                        surface = Surface(texture)
                        val media = MediaPlayer()
                        player = media
                        try {
                            viewContext.resources.openRawResourceFd(R.raw.home_hero).use { fd ->
                                media.setDataSource(fd.fileDescriptor, fd.startOffset, fd.length)
                            }
                            media.setSurface(surface)
                            media.setVolume(0f, 0f)
                            media.isLooping = true
                            media.setOnPreparedListener {
                                prepared = true
                                duration = it.duration.takeIf { value -> value > 0 } ?: HOME_HERO_DURATION_MS
                                crop(width, height, it.videoWidth, it.videoHeight)
                                if (shouldPlay.value) it.start()
                            }
                            media.setOnInfoListener { _, what, _ ->
                                if (what == MediaPlayer.MEDIA_INFO_VIDEO_RENDERING_START) ready = true
                                false
                            }
                            media.setOnErrorListener { _, _, _ -> ready = false; prepared = false; true }
                            media.prepareAsync()
                        } catch (_: Exception) { ready = false; media.release(); player = null }
                    }
                    override fun onSurfaceTextureSizeChanged(texture: SurfaceTexture, width: Int, height: Int) {
                        if (prepared) player?.let { crop(width, height, it.videoWidth, it.videoHeight) }
                    }
                    override fun onSurfaceTextureDestroyed(texture: SurfaceTexture): Boolean {
                        ready = false
                        prepared = false
                        player?.release(); player = null
                        surface?.release(); surface = null
                        return true
                    }
                    override fun onSurfaceTextureUpdated(texture: SurfaceTexture) = Unit
                }
            }
        }, modifier = Modifier.fillMaxSize())
        Image(painterResource(R.drawable.home_hero_poster), null, Modifier.fillMaxSize().alpha(if (ready && !reduced) 0f else 1f),
            contentScale = if (fullScreen) ContentScale.Fit else ContentScale.Crop, alignment = if (fullScreen) Alignment.Center else Alignment.TopCenter)
        Box(Modifier.fillMaxWidth().height(150.dp).align(Alignment.BottomCenter).background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xFF0A0A0A)))))
        Row(Modifier.fillMaxWidth().align(Alignment.TopCenter).padding(start = 14.dp, end = 14.dp, top = 12.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            repeat(5) { index ->
                Box(Modifier.weight(1f).height(3.dp).background(Color.White.copy(alpha = .22f))) {
                    val progress = if (reduced) if (index == 0) 1f else 0f else ((position - index * chapterDuration) / chapterDuration.toFloat()).coerceIn(0f, 1f)
                    Box(Modifier.fillMaxHeight().fillMaxWidth(progress).background(Color(0xFFEDE3CF)))
                }
            }
        }
        if (onRevealPlans != null) TextButton(onClick = onRevealPlans, modifier = Modifier.align(Alignment.BottomCenter)
            .padding(horizontal = 20.dp, vertical = 12.dp).fillMaxWidth().heightIn(min = 48.dp)
            .clip(CircleShape).background(Background.copy(alpha = .9f))) {
            Text("Toque para escolher seu treino", color = TextColor)
        } else if (fullScreen) IconButton(onClick = { onClose?.invoke() }, modifier = Modifier.align(Alignment.TopEnd)
            .padding(top = 22.dp, end = 14.dp).size(48.dp).clip(CircleShape).background(Background.copy(alpha = .9f))) {
            Icon(Icons.Default.Close, "Fechar apresentação", tint = TextColor)
        } else TextButton(onClick = { expanded = true }, modifier = Modifier.align(Alignment.TopEnd)
            .padding(top = 22.dp, end = 14.dp).heightIn(min = 48.dp).clip(CircleShape).background(Background.copy(alpha = .9f))) {
            Icon(Icons.Default.Fullscreen, null, tint = TextColor)
            Spacer(Modifier.width(6.dp))
            Text("Ver apresentação", color = TextColor)
        }
        AnimatedContent(targetState = chapter, modifier = Modifier.align(Alignment.BottomStart).padding(start = 20.dp, end = 84.dp, bottom = if (onRevealPlans != null) 90.dp else 26.dp),
            transitionSpec = { fadeIn(tween(if (reduced) 0 else 320)) togetherWith fadeOut(tween(if (reduced) 0 else 320)) }, label = "chapter") { index ->
            Column {
                Text(chapters[index].first, fontFamily = EliteDisplayFont, fontWeight = FontWeight.SemiBold, fontSize = 32.sp, lineHeight = 34.sp, color = Color(0xFFEDE3CF))
                Text(chapters[index].second, fontFamily = EliteDisplayFont, fontSize = 16.sp, lineHeight = 20.sp, color = Color(0xFFA8A294))
            }
        }
        if (!reduced) IconButton(onClick = { paused = !paused }, modifier = Modifier.align(Alignment.BottomEnd).padding(end = 14.dp, bottom = if (onRevealPlans != null) 94.dp else 30.dp).size(48.dp).clip(CircleShape).background(Color(0x990A0A0A)).border(1.dp, Color.White.copy(alpha = .2f), CircleShape)) {
            Icon(if (paused) Icons.Default.PlayArrow else Icons.Default.Pause, if (paused) "Reproduzir vídeo" else "Pausar vídeo", tint = Color(0xFFEDE3CF))
        }
    }
}
