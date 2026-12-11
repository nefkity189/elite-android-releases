package com.elite.sch.app.ui.screens

import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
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
import kotlin.math.roundToInt
import com.elite.sch.app.tracker.CoachPhrases
import com.elite.sch.app.tracker.CoachEngine
import com.elite.sch.app.tracker.CoachEvent
import com.elite.sch.app.tracker.CoachTone
import androidx.compose.ui.platform.testTag

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CoachSettingsScreen(
    voiceEnabled: Boolean, distanceEnabled: Boolean, distanceMeters: Int,
    onVoiceChange: (Boolean) -> Unit, onDistanceChange: (Boolean) -> Unit,
    onIntervalChange: (Int) -> Unit, onBack: () -> Unit
) {
    val context = LocalContext.current
    val upgradeFeatures by com.elite.sch.app.weather.UpgradeFeatures.state.collectAsState()
    val prefs = remember { context.getSharedPreferences("coach_settings", Context.MODE_PRIVATE) }
    var section by remember { mutableIntStateOf(0) }
    var enabled by remember { mutableStateOf(prefs.getBoolean("enabled", false)) }
    var tone by remember { mutableStateOf(CoachTone.from(prefs.getString("tone", null))) }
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
    val baseSample = CoachPhrases.sample(context, if (enabled) distance else distanceEnabled, if (enabled) interval else distanceMeters, enabled && steps, enabled && pace, enabled && gps, enabled && cheer, enabled && progress, legacy = !enabled)
    val sample = if (upgradeFeatures.coachTones && enabled && baseSample != CoachPhrases.silence) CoachEngine.sample(CoachEvent.ENCOURAGEMENT, tone) + " " + baseSample else baseSample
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
    // Fala o exemplo atual. Usado pelo botão Testar voz e ao trocar voz ou velocidade, para o usuário ouvir na hora.
    fun speakSample(voiceChoice: String = voiceName, rateChoice: Int = rate) {
        val tts = engine ?: return
        if (!available || sample == CoachPhrases.silence) return
        (if (enabled) voices.firstOrNull { it.name == voiceChoice } ?: defaultVoice else defaultVoice)?.let { tts.voice = it }
        tts.setSpeechRate(if (enabled) listOf(.85f, 1f, 1.2f)[rateChoice] else 1f); tts.setPitch(1f)
        if (tts.speak(sample, TextToSpeech.QUEUE_FLUSH, null, "coach-preview") == TextToSpeech.SUCCESS) playing = true
    }
    BackHandler(onBack = onBack)
    // sem navigationBarsPadding(): o Scaffold do app já reserva o espaço da barra de baixo (que cuida do inset do sistema)
    Column(Modifier.fillMaxSize().background(Background).statusBarsPadding()) {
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

            // Avisos que impedem o Coach de ser ouvido ficam no topo, com a ação ao lado.
            if (!available) CoachNotice(
                "Sem voz em português neste aparelho",
                "Até instalar a voz, alguns avisos não poderão ser falados.",
                "Instalar voz em português"
            ) { runCatching { context.startActivity(Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA)) }.onFailure { android.widget.Toast.makeText(context, "Não foi possível abrir as vozes do Android.", android.widget.Toast.LENGTH_LONG).show() } }
            if (enabled && !voiceEnabled) CoachNotice(
                "Som silenciado",
                "Ative o som para ouvir o Coach durante a corrida.",
                "Ativar som"
            ) { onVoiceChange(true) }

            if (!enabled) {
                CoachSection("Avisos simples, sem Coach")
                SettingsGroup {
                    CoachTopic(Icons.Outlined.VolumeUp, "Áudio dos treinos", "Som nas corridas e nas trocas de etapa", voiceEnabled, onVoiceChange)
                    HorizontalDivider(color = Line)
                    CoachTopic(Icons.Outlined.Straighten, "Avisos por distância", "Desligado: não anuncia marcas na corrida livre", distanceEnabled, onDistanceChange)
                    CoachOptions(listOf(500 to "500 m", 1000 to "1 km", 2000 to "2 km"), distanceMeters, voiceEnabled && distanceEnabled, onSelect = onIntervalChange)
                }
                Text("Ligue o Coach para escolher o que ele fala, a voz e o ritmo-alvo.", color = TextMuted, fontSize = 13.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp))
            } else {
                TabRow(selectedTabIndex = section, containerColor = Background, contentColor = Olive) {
                    listOf("Avisos", "Voz e estilo").forEachIndexed { index, label ->
                        Tab(selected = section == index, onClick = { section = index }, text = { Text(label) })
                    }
                }
                Text(if (section == 0) "Escolha os avisos que ajudam durante a corrida." else "Escolha como o Coach fala. Use Testar voz para ouvir antes de correr.",
                    color = TextMuted, fontSize = 14.sp, modifier = Modifier.padding(vertical = 8.dp))
                if (section == 1) {
                if (upgradeFeatures.coachTones) {
                CoachSection("Tom do Coach")
                Box(Modifier.testTag("coach_tone_group")) {
                    SettingsGroup {
                        CoachOptions(CoachTone.entries.map { it.ordinal to it.label }, tone.ordinal, true,
                            optionTag = { "coach_tone_${CoachTone.entries[it].key}" }) {
                            tone = CoachTone.entries[it]
                            prefs.edit().putString("tone", tone.key).apply()
                        }
                        Text(when (tone) {
                            CoachTone.DIRECT -> "Orientações objetivas e frases curtas."
                            CoachTone.PARTNER -> "Fala em frases curtas e incentiva a seguir junto com você."
                            CoachTone.CALM -> "Lembra de respirar e seguir no seu ritmo, com calma."
                        }, color = TextMuted, fontFamily = EliteBodyFont, fontSize = 13.sp,
                            modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp))
                    }
                }
                }
                }
                if (section == 0) {
                CoachSection("O que o Coach fala")
                SettingsGroup {
                    CoachTopic(Icons.Outlined.Flag, "Troca de etapa", "Diz o que fazer e por quanto tempo", steps, { steps = it; save("steps", it) })
                    HorizontalDivider(color = Line)
                    CoachTopic(Icons.Outlined.Straighten, "Distância percorrida", "Tempo e ritmo a cada ${if (interval == 0) "5 minutos" else if (interval == 500) "500 metros" else "quilômetro"}", distance, { distance = it; save("distance", it) })
                    AnimatedVisibility(visible = distance) {
                        Column(Modifier.padding(start = 12.dp, end = 12.dp, bottom = 12.dp)) {
                            Text("A cada quanto", color = TextMuted, fontSize = 13.sp, modifier = Modifier.padding(start = 4.dp, bottom = 4.dp))
                            CoachOptions(listOf(500 to "500 m", 1000 to "1 km", 0 to "5 min"), interval, true) { interval = it; prefs.edit().putInt("interval", it).apply() }
                        }
                    }
                    HorizontalDivider(color = Line)
                    CoachTopic(Icons.Outlined.Speed, "Ritmo fora da meta", "Avisa para acelerar ou ir mais devagar", pace, { pace = it; save("pace", it) })
                    AnimatedVisibility(visible = pace) {
                        Column(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Ritmo-alvo na corrida livre", color = TextColor, fontSize = 14.sp)
                                Text("%d:%02d /km".format(target / 60, target % 60), color = Olive, fontFamily = EliteDisplayFont, fontSize = 26.sp)
                            }
                            Slider(
                                value = target.toFloat(),
                                onValueChange = { target = ((it / 5f).roundToInt() * 5).coerceIn(180, 900) },
                                onValueChangeFinished = { prefs.edit().putInt("targetPace", target).apply() },
                                valueRange = 180f..900f,
                                colors = SliderDefaults.colors(thumbColor = Olive, activeTrackColor = Olive, inactiveTrackColor = OliveSoft)
                            )
                            Text("Avisa quando o ritmo varia mais de 15 segundos da meta.", color = TextMuted, fontSize = 13.sp, lineHeight = 18.sp)
                        }
                    }
                    HorizontalDivider(color = Line)
                    CoachTopic(Icons.Outlined.Timelapse, "Metade e reta final", "Dois avisos nos treinos com etapas", progress, { progress = it; save("progress", it) })
                    HorizontalDivider(color = Line)
                    CoachTopic(Icons.Outlined.AutoAwesome, "Incentivo", "Frases curtas para manter o ritmo", cheer, { cheer = it; save("cheer", it) })
                    HorizontalDivider(color = Line)
                    CoachTopic(Icons.Outlined.MyLocation, "GPS fraco", "Avisa quando o sinal cai e quando volta", gps, { gps = it; save("gps", it) })
                }
                }
                if (section == 1) {
                CoachSection("Voz")
                SettingsGroup {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("Qual voz usar", color = TextColor)
                            Text("Toque em uma voz para ouvir. A Voz 1 costuma ser a de melhor qualidade.", color = TextMuted, fontSize = 13.sp, lineHeight = 18.sp)
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilterChip(selected = voiceName.isBlank(), onClick = { voiceName = ""; prefs.edit().putString("voice", "").apply(); speakSample(voiceChoice = "") }, shape = CircleShape, label = { Text("Voz padrão do aparelho", fontSize = 13.sp) })
                            voices.forEachIndexed { index, voice ->
                                FilterChip(selected = voiceName == voice.name, onClick = { voiceName = voice.name; prefs.edit().putString("voice", voice.name).apply(); speakSample(voiceChoice = voice.name) }, shape = CircleShape, label = { Text("Voz ${index + 1}", fontSize = 13.sp) })
                            }
                        }
                        if (available && voiceName.isNotBlank() && voices.none { it.name == voiceName }) Text("Voz salva indisponível neste aparelho. Usaremos a voz padrão até você escolher outra.", color = TextMuted)
                        Text("Velocidade", color = TextColor)
                        CoachOptions(listOf(0 to "Devagar", 1 to "Normal", 2 to "Rápida"), rate, true) { rate = it; prefs.edit().putInt("speechRate", it).apply(); speakSample(rateChoice = it) }
                    }
                }
            }
            }
            Column(Modifier.fillMaxWidth().padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("A música continua tocando e só abaixa o volume enquanto o Coach fala.", color = TextMuted, fontSize = 13.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                Text("Competição online: somente a voz escolhida; velocidade normal e narração da prova. Sem Coach.", color = TextMuted, fontSize = 13.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            }
            Spacer(Modifier.height(4.dp))
        }
        HorizontalDivider(color = Line)
        Button(onClick = {
            if (playing) { engine?.stop(); playing = false } else speakSample()
        }, enabled = available && sample != CoachPhrases.silence, shape = CircleShape, colors = ButtonDefaults.buttonColors(containerColor = if (playing) OliveDark else Olive, contentColor = Background), modifier = Modifier.fillMaxWidth().padding(16.dp).heightIn(min = 56.dp)) {
            Icon(if (playing) Icons.Outlined.Stop else Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text(if (playing) "Parar" else "Testar voz", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable private fun CoachSection(label: String) { Text(label, color = TextMuted, fontFamily = EliteBodyFont, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, modifier = Modifier.padding(start = 4.dp, top = 12.dp)) }

@Composable private fun CoachNotice(title: String, text: String, action: String, onAction: () -> Unit) {
    Surface(shape = RoundedCornerShape(16.dp), color = Amber.copy(alpha = .12f)) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Icon(Icons.Outlined.ErrorOutline, contentDescription = null, tint = Amber)
                Column {
                    Text(title, color = TextColor, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                    Text(text, color = TextMuted, fontSize = 13.sp, lineHeight = 18.sp)
                }
            }
            Button(onClick = onAction, colors = ButtonDefaults.buttonColors(containerColor = Amber, contentColor = Background), shape = CircleShape, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text(action) }
        }
    }
}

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

@Composable private fun CoachOptions(options: List<Pair<Int, String>>, selected: Int, enabled: Boolean, optionTag: ((Int) -> String)? = null, onSelect: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        options.forEach { (value, label) ->
            TextButton(onClick = { onSelect(value) }, enabled = enabled, shape = RoundedCornerShape(12.dp), colors = ButtonDefaults.textButtonColors(contentColor = if (selected == value) Olive else TextMuted), modifier = Modifier.weight(1f).heightIn(min = 48.dp).background(if (selected == value) OliveSoft else androidx.compose.ui.graphics.Color.Transparent, RoundedCornerShape(12.dp)).then(if (optionTag == null) Modifier else Modifier.testTag(optionTag(value)))) { Text(label, fontSize = 14.sp) }
        }
    }
}
