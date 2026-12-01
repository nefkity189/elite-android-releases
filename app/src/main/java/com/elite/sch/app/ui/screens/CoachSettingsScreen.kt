package com.elite.sch.app.ui.screens

import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.elite.sch.app.ui.components.SettingsGroup
import com.elite.sch.app.ui.theme.*
import com.elite.sch.app.ui.theme.Text as TextColor
import java.util.Locale
import com.elite.sch.app.tracker.CoachPhrases

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CoachSettingsScreen(
    voiceEnabled: Boolean, distanceEnabled: Boolean, distanceMeters: Int,
    onVoiceChange: (Boolean) -> Unit, onDistanceChange: (Boolean) -> Unit,
    onIntervalChange: (Int) -> Unit, onBack: () -> Unit
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("coach_settings", Context.MODE_PRIVATE) }
    var enabled by remember { mutableStateOf(prefs.getBoolean("enabled", false)) }
    var distance by remember { mutableStateOf(prefs.getBoolean("distance", true)) }
    var interval by remember { mutableIntStateOf(prefs.getInt("interval", 1000)) }
    var steps by remember { mutableStateOf(prefs.getBoolean("steps", true)) }
    var progress by remember { mutableStateOf(prefs.getBoolean("progress", true)) }
    var pace by remember { mutableStateOf(prefs.getBoolean("pace", false)) }
    var target by remember { mutableIntStateOf(prefs.getInt("targetPace", 340).coerceIn(180, 900)) }
    var gps by remember { mutableStateOf(prefs.getBoolean("gps", true)) }
    var cheer by remember { mutableStateOf(prefs.getBoolean("cheer", false)) }
    var rate by remember { mutableIntStateOf(prefs.getInt("speechRate", 1).coerceIn(0, 2)) }
    var voiceName by remember { mutableStateOf(prefs.getString("voice", "").orEmpty()) }
    var voices by remember { mutableStateOf(emptyList<android.speech.tts.Voice>()) }
    var engine by remember { mutableStateOf<TextToSpeech?>(null) }
    var available by remember { mutableStateOf(false) }
    var playing by remember { mutableStateOf(false) }
    val reducedMotion = rememberReducedMotion()
    var defaultVoice by remember { mutableStateOf<android.speech.tts.Voice?>(null) }
    val sample = CoachPhrases.sample(context, if (enabled) distance else distanceEnabled, if (enabled) interval else distanceMeters, enabled && steps, enabled && pace, enabled && gps, enabled && cheer, enabled && progress, legacy = !enabled)
    fun save(key: String, value: Boolean) { prefs.edit().putBoolean(key, value).apply() }
    DisposableEffect(context) {
        val main = Handler(Looper.getMainLooper())
        var disposed = false
        val tts = TextToSpeech(context) { status -> main.post {
            if (!disposed && status == TextToSpeech.SUCCESS) {
                available = (engine?.setLanguage(Locale.forLanguageTag("pt-BR")) ?: TextToSpeech.LANG_NOT_SUPPORTED) >= TextToSpeech.LANG_AVAILABLE
                defaultVoice = engine?.voice
                voices = engine?.voices.orEmpty().filter { it.locale.language == "pt" && it.locale.country == "BR" && !it.isNetworkConnectionRequired }
                    .sortedWith(compareByDescending<android.speech.tts.Voice> { it.quality }.thenBy { it.name }).let { all -> (all.take(4) + all.filter { it.name == voiceName }).distinctBy { it.name } }

            }
        } }
        engine = tts
        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(id: String?) { main.post { if (!disposed) playing = true } }
            override fun onDone(id: String?) { main.post { if (!disposed) playing = false } }
            @Deprecated("Deprecated in Java") override fun onError(id: String?) { main.post { if (!disposed) playing = false } }
        })
        onDispose { disposed = true; main.removeCallbacksAndMessages(null); tts.stop(); tts.shutdown(); engine = null }
    }
    BackHandler(onBack = onBack)
    Column(Modifier.fillMaxSize().background(Background).statusBarsPadding().navigationBarsPadding()) {
        Row(Modifier.fillMaxWidth().heightIn(min = 64.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Voltar", tint = TextColor) }
            Text("Coach por voz", color = TextColor, fontFamily = EliteBodyFont, fontWeight = FontWeight.SemiBold, fontSize = 18.sp)
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Surface(shape = RoundedCornerShape(20.dp), color = com.elite.sch.app.ui.theme.Card, border = androidx.compose.foundation.BorderStroke(1.dp, Line)) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Row(Modifier.fillMaxWidth().height(64.dp), horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
                    if (playing && !reducedMotion) {
                        val animation = rememberInfiniteTransition(label = "coachWave")
                        repeat(7) { index ->
                            val height by animation.animateFloat(6f, 28f, infiniteRepeatable(tween(450, delayMillis = index * 80), RepeatMode.Reverse), label = "bar$index")
                            Box(Modifier.width(4.dp).height(height.dp).background(OliveDark, CircleShape))
                        }
                    } else repeat(7) { Box(Modifier.size(4.dp, if (playing) 18.dp else 6.dp).background(OliveDark, CircleShape)) }
                }
                Column(Modifier.padding(horizontal = 20.dp).fillMaxWidth().background(Background, RoundedCornerShape(16.dp)).padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Você vai ouvir", color = TextMuted, fontSize = 13.sp)
                    Text(if (!enabled) "Coach desligado. Valem os avisos configurados abaixo." else if (!available) "Sem voz em português. Instale uma voz para ouvir os avisos do Coach." else sample, color = TextColor, fontSize = 16.sp, lineHeight = 23.sp, textAlign = TextAlign.Center)
                }
                Spacer(Modifier.height(20.dp)); HorizontalDivider(color = Line)
                CoachTopic(null, "Coach ligado", "Fala com a tela bloqueada", enabled, {
                    enabled = it; save("enabled", it)
                    if (it) onVoiceChange(true) else { engine?.stop(); playing = false }
                })
            }
            }
            if (!available) Surface(shape = RoundedCornerShape(16.dp), color = Amber.copy(alpha = .12f)) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Icon(Icons.Outlined.ErrorOutline, contentDescription = null, tint = Amber)
                        Column {
                            Text("Sem voz em português neste aparelho", color = TextColor, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                            Text("Até instalar a voz, alguns avisos não poderão ser falados.", color = TextMuted, fontSize = 13.sp, lineHeight = 18.sp)
                        }
                    }
                    Button(onClick = { runCatching { context.startActivity(Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA)) }.onFailure { android.widget.Toast.makeText(context, "Não foi possível abrir as vozes do Android.", android.widget.Toast.LENGTH_LONG).show() } }, colors = ButtonDefaults.buttonColors(containerColor = Amber, contentColor = Background), shape = CircleShape, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Instalar voz em português") }
                }
            }
            if (!enabled) {
                CoachSection("Avisos sem Coach: configurações do Perfil")
                SettingsGroup {
                    CoachTopic(Icons.Outlined.VolumeUp, "Áudio dos treinos", "Som nas corridas e nas trocas de etapa", voiceEnabled, onVoiceChange)
                    HorizontalDivider(color = Line)
                    CoachTopic(Icons.Outlined.Straighten, "Avisos por distância", "Desligado: não anuncia marcas na corrida livre", distanceEnabled, onDistanceChange)
                    CoachOptions(listOf(500 to "500 m", 1000 to "1 km", 2000 to "2 km"), distanceMeters, voiceEnabled && distanceEnabled, onIntervalChange)
                }
            }
            CoachSection("O que o Coach fala")
            SettingsGroup(Modifier.alpha(if (enabled) 1f else .4f)) {
                CoachTopic(Icons.Outlined.Flag, "Troca de etapa", "Diz o que fazer e por quanto tempo", steps, { steps = it; save("steps", it) }, enabled)
                HorizontalDivider(color = Line)
                CoachTopic(Icons.Outlined.Speed, "Ritmo fora da meta", "Avisa para acelerar ou ir mais devagar", pace, { pace = it; save("pace", it) }, enabled)
                HorizontalDivider(color = Line)
                CoachTopic(Icons.Outlined.Straighten, "Distância percorrida", "Tempo e ritmo a cada marca", distance, { distance = it; save("distance", it) }, enabled)
                HorizontalDivider(color = Line)
                CoachTopic(Icons.Outlined.Timelapse, "Metade e reta final", "Dois avisos nos treinos com etapas", progress, { progress = it; save("progress", it) }, enabled)
                HorizontalDivider(color = Line)
                CoachTopic(Icons.Outlined.AutoAwesome, "Incentivo", "Frases curtas para manter o ritmo", cheer, { cheer = it; save("cheer", it) }, enabled)
                HorizontalDivider(color = Line)
                CoachTopic(Icons.Outlined.MyLocation, "GPS fraco", "Avisa quando o sinal cai e quando volta", gps, { gps = it; save("gps", it) }, enabled)
            }
            CoachSection("A cada quanto")
            SettingsGroup(Modifier.alpha(if (enabled) 1f else .4f)) {
                CoachOptions(listOf(500 to "500 m", 1000 to "1 km", 0 to "5 min"), interval, enabled && distance) { interval = it; prefs.edit().putInt("interval", it).apply() }
            }
            Text(if (interval == 0) "Fala a cada cinco minutos de tempo ativo." else "Fala a cada ${if (interval == 500) "500 metros" else "quilômetro"} concluído.", color = TextMuted, textAlign = TextAlign.Center, fontSize = 13.sp, modifier = Modifier.fillMaxWidth())
            if (enabled && !voiceEnabled) {
                Text("Áudio silenciado. Ative o som para ouvir o Coach durante a corrida.", color = Brass)
                TextButton(onClick = { onVoiceChange(true) }) { Text("Ativar som") }
            }
            CoachSection("Voz")
            SettingsGroup(Modifier.alpha(if (enabled) 1f else .4f)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Qual voz usar", color = TextColor)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(selected = voiceName.isBlank(), onClick = { voiceName = ""; prefs.edit().putString("voice", "").apply() }, enabled = enabled, shape = CircleShape, label = { Text("Voz padrão do aparelho", fontSize = 13.sp) })
                        voices.forEachIndexed { index, voice ->
                            FilterChip(selected = voiceName == voice.name, onClick = { voiceName = voice.name; prefs.edit().putString("voice", voice.name).apply() }, enabled = enabled, shape = CircleShape, label = { Text("Voz ${index + 1}", fontSize = 13.sp) })
                        }
                    }
                    if (available && voiceName.isNotBlank() && voices.none { it.name == voiceName }) Text("Voz salva indisponível neste aparelho. Usaremos a voz padrão até você escolher outra.", color = TextMuted)
                    Text("Velocidade", color = TextColor)
                    CoachOptions(listOf(0 to "Devagar", 1 to "Normal", 2 to "Rápida"), rate, enabled) { rate = it; prefs.edit().putInt("speechRate", it).apply() }
                }
            }
            CoachSection("Ritmo-alvo na corrida livre")
            SettingsGroup(Modifier.alpha(if (enabled) 1f else .4f)) {
                Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(enabled = enabled && target > 180, onClick = { target -= 5; prefs.edit().putInt("targetPace", target).apply() }, contentPadding = PaddingValues(0.dp), modifier = Modifier.size(48.dp), shape = CircleShape) { Text("−", fontSize = 24.sp) }
                    Text("%d:%02d /km".format(target / 60, target % 60), color = TextColor, fontFamily = EliteDisplayFont, fontSize = 42.sp)
                    OutlinedButton(enabled = enabled && target < 900, onClick = { target += 5; prefs.edit().putInt("targetPace", target).apply() }, contentPadding = PaddingValues(0.dp), modifier = Modifier.size(48.dp), shape = CircleShape) { Text("+", fontSize = 24.sp) }
                }
                HorizontalDivider(color = Line)
                Text("Avisa quando o ritmo varia mais de 15 segundos da meta. Controle em Ritmo fora da meta.", color = TextMuted, modifier = Modifier.padding(16.dp))
            }
            Text("A música continua tocando e só abaixa o volume enquanto o Coach fala.", color = TextMuted, fontSize = 13.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            Text("Competição online: somente a voz escolhida; velocidade normal e narração da prova. Sem Coach.", color = TextMuted, fontSize = 13.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(4.dp))
        }
        HorizontalDivider(color = Line)
        Button(onClick = {
            if (playing) { engine?.stop(); playing = false } else if (sample != CoachPhrases.silence) {
                (if (enabled) voices.firstOrNull { it.name == voiceName } ?: defaultVoice else defaultVoice)?.let { engine?.voice = it }
                engine?.setSpeechRate(if (enabled) listOf(.85f, 1f, 1.2f)[rate] else 1f); engine?.setPitch(1f)
                if (engine?.speak(sample, TextToSpeech.QUEUE_FLUSH, null, "coach-preview") == TextToSpeech.SUCCESS) playing = true
            }
        }, enabled = available && sample != CoachPhrases.silence, shape = CircleShape, colors = ButtonDefaults.buttonColors(containerColor = if (playing) OliveDark else Olive, contentColor = Background), modifier = Modifier.fillMaxWidth().padding(16.dp).heightIn(min = 56.dp)) {
            Icon(if (playing) Icons.Outlined.Stop else Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text(if (playing) "Parar" else "Testar voz", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable private fun CoachSection(label: String) { Text(label, color = TextMuted, fontFamily = EliteBodyFont, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, modifier = Modifier.padding(start = 4.dp, top = 12.dp)) }

@Composable private fun CoachTopic(icon: ImageVector?, title: String, description: String, checked: Boolean, onChange: (Boolean) -> Unit, enabled: Boolean = true) {
    Row(Modifier.fillMaxWidth().heightIn(min = 68.dp).toggleable(value = checked, enabled = enabled, role = Role.Switch, onValueChange = onChange).padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        if (icon != null) Box(Modifier.size(40.dp).background(CardElevated, CircleShape), contentAlignment = Alignment.Center) { Icon(icon, null, tint = Olive, modifier = Modifier.size(22.dp)) }
        Column(Modifier.weight(1f)) {
            Text(title, color = TextColor, fontFamily = EliteBodyFont, fontSize = 15.sp, lineHeight = 20.sp)
            Text(description, color = TextMuted, fontSize = 13.sp, lineHeight = 18.sp)
        }
        Switch(checked = checked, onCheckedChange = null, enabled = enabled, colors = SwitchDefaults.colors(checkedTrackColor = Olive, checkedThumbColor = Background, uncheckedTrackColor = androidx.compose.ui.graphics.Color.Transparent, uncheckedThumbColor = TextMuted, uncheckedBorderColor = LineStrong))
    }
}

@Composable private fun CoachOptions(options: List<Pair<Int, String>>, selected: Int, enabled: Boolean, onSelect: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        options.forEach { (value, label) ->
            TextButton(onClick = { onSelect(value) }, enabled = enabled, shape = RoundedCornerShape(12.dp), colors = ButtonDefaults.textButtonColors(contentColor = if (selected == value) Olive else TextMuted), modifier = Modifier.weight(1f).heightIn(min = 48.dp).background(if (selected == value) OliveSoft else androidx.compose.ui.graphics.Color.Transparent, RoundedCornerShape(12.dp))) { Text(label, fontSize = 14.sp) }
        }
    }
}
