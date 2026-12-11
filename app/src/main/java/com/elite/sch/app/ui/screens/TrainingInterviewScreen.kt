package com.elite.sch.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.elite.sch.app.generator.TrainingInterview
import com.elite.sch.app.generator.TrainingFocus
import com.elite.sch.app.generator.PersonalizedPlanGenerator
import com.elite.sch.app.generator.LongDistancePlanGenerator
import com.elite.sch.app.data.local.DatabaseProvider
import com.elite.sch.app.ui.components.EliteButton
import java.time.DayOfWeek
import java.time.LocalDate

@Composable
fun TrainingInterviewScreen(
    modality: String, days: List<DayOfWeek>, start: LocalDate, daysCount: Int,
    onDaysCount: (Int) -> Unit, onDayToggle: (DayOfWeek) -> Unit,
    onStart: (LocalDate) -> Unit, onGenerate: (TrainingInterview) -> Unit,
    onBack: () -> Unit, error: String?, initial: TrainingInterview? = null
) {
    var page by rememberSaveable(modality) { mutableIntStateOf(0) }
    var continuous by rememberSaveable(modality) { mutableIntStateOf(initial?.continuousMinutes ?: 0) }
    var volume by rememberSaveable(modality) { mutableIntStateOf(initial?.weeklyKm ?: 0) }
    var longest by rememberSaveable(modality) { mutableIntStateOf(initial?.longestMinutes ?: 15) }
    var available by rememberSaveable(modality) { mutableIntStateOf(initial?.sessionMinutes ?: 40) }
    var focus by rememberSaveable(modality) { mutableIntStateOf(initial?.focus?.ordinal ?: 0) }
    var health by rememberSaveable(modality) { mutableIntStateOf(if (modality in DatabaseProvider.longModalities) -1 else if (initial?.returningFromInjury == true) 1 else 0) }
    var hills by rememberSaveable(modality) { mutableStateOf(initial?.hillyTerrain ?: false) }
    var weeks by rememberSaveable(modality) { mutableIntStateOf(initial?.weeks ?: 12) }
    var longDay by rememberSaveable(modality) { mutableIntStateOf(initial?.longDay?.value ?: days.lastOrNull()?.value ?: 5) }
    val weeksRange = PersonalizedPlanGenerator.weekRange(modality, continuous, volume, health == 1)
    val selectedWeeks = weeks.coerceIn(weeksRange)
    val isLongDistance = modality in DatabaseProvider.longModalities
    val daysRange = if (isLongDistance) LongDistancePlanGenerator.daysRange(modality) else 2..4
    LaunchedEffect(modality, daysCount) {
        if (isLongDistance && daysCount !in daysRange) onDaysCount(daysCount.coerceIn(daysRange))
    }
    val longDaySelected = longDay in days.map { it.value }
    val restAfterLongRun = !isLongDistance || DayOfWeek.of(longDay).plus(1) !in days
    val back: () -> Unit = { if (page > 0) { page -= 1 } else onBack() }
    BackHandler(onBack = back)
    if (page == 5) {
        DaysSelectionScreen(daysCount, days, start, onDaysCount, onDayToggle, onStart,
            onNextClick = { page++ }, onBackClick = back, nextButtonText = "Revisar meu plano",
            daysRange = daysRange, allowConsecutiveDays = isLongDistance)
        return
    }
    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().verticalScroll(rememberScrollState()).padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        TextButton(onClick = back) { Text("Voltar") }
        Text("Seu plano, sua rotina", style = MaterialTheme.typography.headlineMedium)
        Text("Etapa ${page + 1} de 7", style = MaterialTheme.typography.labelLarge)
        LinearProgressIndicator(progress = { (page + 1) / 7f }, modifier = Modifier.fillMaxWidth())
        when (page) {
            0 -> {
                Text("Como está sua saúde para correr?", style = MaterialTheme.typography.titleLarge)
                listOf("Sem dor atual ou restrição", "Lesão antiga já recuperada", "Dor atual, sintomas ou restrição médica").forEachIndexed { i, label ->
                    InterviewOption(label, health == i) { health = i }
                }
                Text("Dor no peito, desmaio, falta de ar fora do habitual ou lesão atual exigem avaliação antes de começar. O ELITE não faz diagnóstico.")
                if (health == 2) Text("Procure avaliação profissional. Você pode voltar à entrevista quando estiver liberado para treinar.", color = MaterialTheme.colorScheme.error)
            }
            1 -> {
                Text("Sua base hoje", style = MaterialTheme.typography.titleLarge)
                Text("Quanto tempo consegue correr sem caminhar?")
                InterviewNumber(continuous, "min", 0..90, 5) { continuous = it }
                Text("Quantos quilômetros corre por semana atualmente? Inclua só corrida.")
                InterviewNumber(volume, "km", 0..100, 2) { volume = it }
                Text("Maior sessão nos últimos 30 dias, incluindo caminhada")
                InterviewNumber(longest, "min", 10..120, 5) { longest = it }
                Text("Se ainda não corre, mantenha zero. Começaremos alternando caminhada e corrida.")
            }
            2 -> {
                Text("O que você quer desenvolver?", style = MaterialTheme.typography.titleLarge)
                listOf("Completar a distância com conforto", "Criar uma rotina consistente", "Melhorar meu ritmo").forEachIndexed { i, label -> InterviewOption(label, focus == i) { focus = i } }
                Text("Velocidade só entra com base de corrida suficiente e sem retorno recente de lesão.")
                InterviewOption("Meu percurso tem subidas", hills) { hills = !hills }
            }
            3 -> {
                Text("Tempo que cabe na sua rotina", style = MaterialTheme.typography.titleLarge)
                Text("Limite por sessão, incluindo aquecimento e volta à calma")
                InterviewNumber(available, "min", 20..90, 5) { available = it }
                Text("Em percursos com subida, as instruções usam esforço, sem exigir ritmo no relógio.")
            }
            4 -> {
                Text("Duração do ciclo", style = MaterialTheme.typography.titleLarge)
                InterviewNumber(selectedWeeks, "semanas", weeksRange, 1) { weeks = it }
                if (modality == "plano_10k") {
                    OutlinedButton(onClick = { weeks = 52 }, modifier = Modifier.fillMaxWidth()) {
                        Text("Escolher 1 ano (52 semanas)")
                    }
                    Text("Mínimo para seu perfil: ${weeksRange.first} semanas. Máximo: 52 semanas, aproximadamente um ano.")
                    Text(if (weeksRange.first == 12) "Pouca base ou retorno de lesão: reservamos pelo menos 12 semanas para preparação gradual."
                        else "O piso de 9 semanas mantém o ciclo acima de dois meses. O prazo não garante estar pronto para correr 10 km.")
                }
                if (isLongDistance) Text("Mínimo para este modo: ${weeksRange.first} semanas. Máximo: ${weeksRange.last} semanas.")
                Text("Mais semanas dão mais tempo de adaptação. A progressão é gradual, com semanas de recuperação. Não há garantia de atingir a distância ao final de um único ciclo.")
            }
            6 -> {
                Text("Revise antes de gerar", style = MaterialTheme.typography.titleLarge)
                Text("${selectedWeeks} semanas, ${days.size} dias por semana, até $available minutos por sessão.")
                Text("Base: $volume km por semana; $continuous minutos contínuos. Maior sessão recente: $longest minutos.")
                Text("Escolha o dia da sessão de resistência")
                days.sorted().forEach { day -> InterviewOption(day.getDisplayName(java.time.format.TextStyle.FULL, java.util.Locale.forLanguageTag("pt-BR")), longDay == day.value) { longDay = day.value } }
                if (longDay !in days.map { it.value }) Text("Selecione um dos dias acima.", color = MaterialTheme.colorScheme.error)
                if (longDaySelected && !restAfterLongRun) Text("Reserve descanso no dia seguinte ao longão. Escolha outro dia de longão ou ajuste os dias de treino.", color = MaterialTheme.colorScheme.error)
                Text("Os treinos serão salvos no aparelho quando você confirmar a prévia. O plano atual só será substituído nessa confirmação.")
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        }
        EliteButton(text = if (page == 6) "Gerar meu plano" else "Continuar", enabled = health in 0..1 && (page != 6 || (longDaySelected && restAfterLongRun)), onClick = {
            if (page < 6) page++ else onGenerate(TrainingInterview(continuous, volume, longest, available,
                TrainingFocus.entries[focus], health == 1, health == 2, hills, selectedWeeks, DayOfWeek.of(longDay),
                healthScreeningCompleted = health in 0..1))
        }, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun InterviewOption(label: String, selected: Boolean, onClick: () -> Unit) {
    OutlinedCard(onClick = onClick, modifier = Modifier.fillMaxWidth(), border = androidx.compose.foundation.BorderStroke(if (selected) 2.dp else 1.dp,
        if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline)) {
        Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            RadioButton(selected, onClick = null)
            Text(label, modifier = Modifier.weight(1f).padding(top = 10.dp))
        }
    }
}

@Composable
private fun InterviewNumber(value: Int, unit: String, range: IntRange, step: Int, change: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        OutlinedButton(onClick = { change((value - step).coerceIn(range)) }, enabled = value > range.first) { Text("Diminuir") }
        Text("$value $unit", Modifier.padding(top = 14.dp))
        OutlinedButton(onClick = { change((value + step).coerceIn(range)) }, enabled = value < range.last) { Text("Aumentar") }
    }
}
