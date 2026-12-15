package com.elite.sch.app.ui.share.video

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import com.elite.sch.app.ui.theme.CardElevated
import com.elite.sch.app.ui.theme.EliteBodyFont
import com.elite.sch.app.ui.theme.Line
import com.elite.sch.app.ui.theme.Olive
import com.elite.sch.app.ui.theme.OnOlive
import com.elite.sch.app.ui.theme.Text as TextColor
import com.elite.sch.app.ui.theme.TextMuted
import kotlinx.coroutines.CancellationException
import java.util.concurrent.atomic.AtomicBoolean

private sealed interface VideoState {
    data object Working : VideoState
    data class Done(val ok: ShareVideoExporter.Result.Ok) : VideoState
    data class Failed(val reason: String) : VideoState
}

/**
 * Janela que gera o vídeo (progresso + cancelar), mostra o último quadro e oferece Compartilhar e Salvar.
 * Abra quando o usuário tocar em "Gerar vídeo do treino"; chame [onDismiss] para fechar (cancela a geração).
 */
@Composable
fun ShareVideoPanel(data: ShareVideoData, shareText: String, onDismiss: () -> Unit) {
    val context = LocalContext.current
    ShareVideoJobPanel(shareText, onDismiss) { onProgress, isCancelled -> ShareVideoExporter.export(context, data, onProgress, isCancelled) }
}

/** Mesma janela, para qualquer trabalho que gere um MP4 (vídeo de um treino, vídeo da semana). */
@Composable
fun ShareVideoJobPanel(
    shareText: String, onDismiss: () -> Unit,
    job: suspend ((Float) -> Unit, () -> Boolean) -> ShareVideoExporter.Result,
) {
    val context = LocalContext.current
    val jobState by rememberUpdatedState(job)
    var state by remember { mutableStateOf<VideoState>(VideoState.Working) }
    var progress by remember { mutableFloatStateOf(0f) }
    var toast by remember { mutableStateOf<String?>(null) }
    val cancelled = remember { AtomicBoolean(false) }
    var attempt by remember { mutableStateOf(0) }

    LaunchedEffect(attempt) {
        cancelled.set(false); progress = 0f; state = VideoState.Working
        state = try {
            when (val r = jobState({ progress = it }, { cancelled.get() })) {
                is ShareVideoExporter.Result.Ok -> VideoState.Done(r)
                is ShareVideoExporter.Result.Failed -> VideoState.Failed(r.reason)
                ShareVideoExporter.Result.Cancelled -> { onDismiss(); return@LaunchedEffect }
            }
        } catch (e: CancellationException) { cancelled.set(true); throw e }
    }
    DisposableEffect(Unit) { onDispose { cancelled.set(true); (state as? VideoState.Done)?.ok?.preview?.recycle() } }

    fun save() {
        val ok = (state as? VideoState.Done)?.ok ?: return
        toast = try { ShareVideoExporter.saveToGallery(context, ok.file); "Salvo na galeria, pasta Elite." }
        catch (e: Exception) { "Não foi possível salvar: ${e.message ?: "erro desconhecido"}" }
    }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) save() else toast = "Sem permissão para salvar na galeria. Conceda o acesso e tente de novo."
    }

    Dialog(onDismissRequest = { cancelled.set(true); onDismiss() }) {
        Column(
            modifier = Modifier.fillMaxWidth().background(CardElevated, RoundedCornerShape(16.dp)).border(1.dp, Line, RoundedCornerShape(16.dp)).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            when (val s = state) {
                VideoState.Working -> {
                    Text("Gerando o vídeo", fontFamily = EliteBodyFont, fontWeight = FontWeight.SemiBold, fontSize = 18.sp, lineHeight = 24.sp, color = TextColor)
                    Text("Leva cerca de um minuto. Mantenha o app aberto.", fontFamily = EliteBodyFont, fontSize = 14.sp, lineHeight = 20.sp, color = TextMuted)
                    LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth().height(4.dp), color = Olive, trackColor = Line)
                    Text(
                        "${(progress * 100).toInt()}%", fontFamily = EliteBodyFont, fontSize = 13.sp, color = TextMuted,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                    )
                    PanelButton("Cancelar", primary = false, tag = "share_video_cancel") { cancelled.set(true); onDismiss() }
                }
                is VideoState.Done -> {
                    Text("Vídeo pronto", fontFamily = EliteBodyFont, fontWeight = FontWeight.SemiBold, fontSize = 18.sp, lineHeight = 24.sp, color = TextColor)
                    s.ok.preview?.let {
                        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            Image(it.asImageBitmap(), contentDescription = "Último quadro do vídeo do treino", contentScale = ContentScale.Fit,
                                modifier = Modifier.height(280.dp).background(androidx.compose.ui.graphics.Color.Black, RoundedCornerShape(8.dp)))
                        }
                    }
                    if (s.ok.mapFailed) Text("Sem conexão para o mapa: o vídeo usa fundo liso.", fontFamily = EliteBodyFont, fontSize = 13.sp, lineHeight = 18.sp, color = TextMuted)
                    toast?.let { Text(it, fontFamily = EliteBodyFont, fontSize = 13.sp, lineHeight = 18.sp, color = TextMuted, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }) }
                    PanelButton("Compartilhar", primary = true, tag = "share_video_share") { ShareVideoExporter.share(context, s.ok.uri, shareText) }
                    PanelButton("Salvar na galeria", primary = false, tag = "share_video_save") {
                        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q &&
                            ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED
                        ) permissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE) else save()
                    }
                    PanelButton("Fechar", primary = false, tag = "share_video_close") { onDismiss() }
                }
                is VideoState.Failed -> {
                    Text("Não foi possível gerar o vídeo", fontFamily = EliteBodyFont, fontWeight = FontWeight.SemiBold, fontSize = 18.sp, lineHeight = 24.sp, color = TextColor)
                    Text(s.reason, fontFamily = EliteBodyFont, fontSize = 14.sp, lineHeight = 20.sp, color = TextMuted)
                    PanelButton("Tentar de novo", primary = true, tag = "share_video_retry") { attempt++ }
                    PanelButton("Fechar", primary = false, tag = "share_video_close") { onDismiss() }
                }
            }
        }
    }
}

@Composable
private fun PanelButton(label: String, primary: Boolean, tag: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier.fillMaxWidth().height(48.dp)
            .background(if (primary) Olive else CardElevated, RoundedCornerShape(12.dp))
            .border(1.dp, if (primary) Olive else Line, RoundedCornerShape(12.dp))
            .clickable(role = Role.Button, onClick = onClick).testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        Text(label, fontFamily = EliteBodyFont, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = if (primary) OnOlive else TextColor)
    }
}
