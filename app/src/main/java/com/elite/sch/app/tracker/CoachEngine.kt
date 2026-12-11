package com.elite.sch.app.tracker

/** Offline phrases and a priority queue; elapsed training time excludes pauses. */
internal enum class CoachTone(val key: String, val label: String) {
    DIRECT("direct", "Direto"), PARTNER("partner", "Parceiro"), CALM("calm", "Calmo");
    companion object { fun from(key: String?) = entries.firstOrNull { it.key == key } ?: PARTNER }
}
internal enum class CoachEvent { ENCOURAGEMENT, SLOWER, FASTER, HALFWAY, FINAL, GPS_WEAK, GPS_RECOVERED, HEART_HIGH, FUEL }
internal enum class CoachPriority { MOTIVATION, DISTANCE, HEALTH, WEATHER, STEP, SAFETY }
internal data class CoachSpeech(val text: String, val priority: CoachPriority)

internal class CoachSpeechQueue {
    private val waiting = mutableListOf<CoachSpeech>()
    fun offer(speech: CoachSpeech): Boolean {
        if (speech.text.isBlank()) return false
        waiting.add(speech)
        return true
    }
    fun peek(): CoachSpeech? = waiting.maxByOrNull { it.priority.ordinal }
    fun next(): CoachSpeech? = peek()?.also { waiting.remove(it) }
    fun clear() {
        waiting.clear()
    }
}

internal class CoachEngine {
    private val recent = mutableMapOf<CoachEvent, ArrayDeque<String>>()
    fun phrase(event: CoachEvent, tone: CoachTone): String {
        val choices = phrases(event, tone)
        val history = recent.getOrPut(event) { ArrayDeque() }
        val choice = choices.filterNot { it in history }.random()
        history.addLast(choice)
        if (history.size > 3) history.removeFirst()
        return choice
    }
    companion object {
        fun sample(event: CoachEvent, tone: CoachTone) = phrases(event,tone).first()
        fun weatherBriefing(title: String, temperature: Double?, referencePace: Int?): String {
            val weather = temperature?.takeIf { it.isFinite() }?.let { " Sensação estimada de ${kotlin.math.round(it).toInt()} graus." }
                ?: " Previsão do tempo indisponível."
            val pace = referencePace?.takeIf { it in 180..900 }?.let {
                val suggested = if (temperature != null && temperature >= 30) kotlin.math.ceil(it / 0.94).toInt() else it
                " Ritmo de referência${if (suggested != it) " sugerido com ajuste de calor" else ""}: ${suggested / 60} minutos e ${suggested % 60} segundos por quilômetro. Priorize o esforço confortável, sem forçar."
            } ?: " Sem ritmo de referência cadastrado; corra por esforço confortável."
            return "Hoje: ${title.take(80)}.$weather$pace"
        }
        fun spokenSummary(seconds: Long, meters: Double): String {
            val duration = seconds.coerceAtLeast(0)
            val time = "${duration / 60} minutos e ${duration % 60} segundos"
            if (duration == 0L || !meters.isFinite() || meters < 100) return "Treino encerrado. Tempo: $time. Dados insuficientes para calcular o ritmo."
            val distance = String.format(java.util.Locale.forLanguageTag("pt-BR"), "%.2f", meters / 1000.0)
            val pace = (duration * 1000.0 / meters).toInt()
            return "Treino encerrado. $distance quilômetros em $time. Ritmo médio: ${pace / 60} minutos e ${pace % 60} segundos por quilômetro."
        }
        fun opening(name: String, title: String, lastDistanceMeters: Double?): String {
            val firstName = name.trim().split(Regex("\\s+")).firstOrNull().orEmpty().take(30)
                .takeIf { it.isNotBlank() && it.all { char -> char.isLetter() || char == '-' } }
            val greeting = if (firstName == null) "Vamos começar." else "Vamos começar, $firstName."
            val history = lastDistanceMeters?.takeIf { it.isFinite() && it >= 1000 }?.let {
                " Seu último treino registrado teve ${kotlin.math.floor(it / 1000).toInt()} quilômetros completos."
            }.orEmpty()
            return "$greeting Hoje: ${title.take(80)}.$history Respeite seu ritmo."
        }
        fun briefing(title: String, lowEnergy: Boolean = false, pain: Boolean = false): String = when {
            pain -> "Você relatou dor. Pare e procure avaliação antes de correr."
            lowEnergy -> "Hoje: $title. Comece leve e observe como se sente."
            else -> "Hoje: $title. Respeite seu ritmo e as pausas."
        }
        fun feedback(effort: Int, pain: Boolean): String = when {
            pain -> "Dor merece atenção. Interrompa o treino e procure avaliação."
            effort >= 8 -> "Foi pesado hoje. Priorize a recuperação antes do próximo treino."
            else -> "Treino registrado. Recupere-se e siga o plano no seu ritmo."
        }
        private fun phrases(event: CoachEvent,tone: CoachTone): List<String> {
            if (event == CoachEvent.ENCOURAGEMENT) return when (tone) {
                CoachTone.DIRECT -> listOf("Mantenha o ritmo confortável.", "Um passo de cada vez.", "Relaxe os ombros.", "Respire com conforto.", "Respeite o ritmo de hoje.", "Siga com constância.", "Corra sem forçar.", "Ajuste pelo seu esforço.")
                CoachTone.PARTNER -> listOf("Boa! Seguimos no seu ritmo.", "Cada passo conta. Vamos juntos.", "Você está construindo constância.", "Muito bem. Mantenha o conforto.", "Boa! Respeite seu ritmo hoje.", "Estamos juntos nessa jornada.", "Seu esforço de hoje importa.", "Você está cuidando de você.")
                CoachTone.CALM -> listOf("Solte os ombros e respire.", "Siga no ritmo da sua respiração.", "Um passo tranquilo de cada vez.", "Perceba como seu corpo está.", "Respire suavemente e siga.", "Sem pressa. Encontre conforto.", "Relaxe o corpo enquanto avança.", "Acolha o ritmo de hoje.")
            }
            val core = when(event) {
                CoachEvent.ENCOURAGEMENT -> listOf("Siga no seu ritmo.","Um passo de cada vez.","Relaxe os ombros.","Mantenha a respiração confortável.","Respeite o ritmo de hoje.","Consistência se constrói aos poucos.")
                CoachEvent.SLOWER -> listOf("Um pouco mais devagar.","Solte o ritmo.","Reduza para a faixa do plano.","Respire e diminua o ritmo.","Busque um ritmo mais confortável.","Segure um pouco o ritmo.")
                CoachEvent.FASTER -> listOf("Confira a faixa de ritmo do plano.","A meta está acima do ritmo atual.","Se estiver confortável, ajuste o ritmo.","Observe o ritmo, sem forçar.","Busque a meta somente se estiver bem.","Ajuste o ritmo com conforto.")
                CoachEvent.HALFWAY -> listOf("Metade do treino concluída.","Você chegou à metade.","Meio do treino. Respeite seu ritmo.","A primeira metade está feita.","Metade feita. Confira como se sente.","Chegamos ao meio do treino.")
                CoachEvent.FINAL -> listOf("Reta final. Respeite seu ritmo.","A parte final começou.","Falta pouco, sem precisar acelerar.","Última parte. Mantenha o conforto.","Entramos na reta final.","Termine no ritmo planejado.")
                CoachEvent.GPS_WEAK -> listOf("Sinal de GPS fraco. Aguarde para conferir o ritmo.","GPS instável. O ritmo pode oscilar.","Aguardando o GPS melhorar.","Sinal fraco. Guie-se pelo esforço.","GPS temporariamente impreciso.","O GPS perdeu precisão. Aguarde.")
                CoachEvent.GPS_RECOVERED -> listOf("Sinal de GPS recuperado.","O GPS voltou.","Localização recuperada.","O sinal de GPS melhorou.","GPS disponível novamente.","A leitura do GPS voltou.")
                CoachEvent.HEART_HIGH -> listOf("Batimento acima da faixa. Reduza o ritmo.","Frequência alta. Vá mais devagar.","Solte o ritmo e observe o batimento.","Reduza o esforço até o batimento baixar.","O batimento está alto. Desacelere.","Faça uma pausa se sentir desconforto.")
                CoachEvent.FUEL -> listOf("Confira a água e a alimentação que planejou.","Lembre da hidratação planejada para o longão.","Siga sua estratégia de alimentação e água.","Confira se precisa de água.","No longão, respeite seu plano de hidratação.","Lembre do combustível que você já conhece.")
            }
            if (tone == CoachTone.DIRECT) return core
            return when (event) {
                CoachEvent.SLOWER -> if (tone == CoachTone.PARTNER) listOf("Vamos soltar um pouco o ritmo.", "Boa, desacelere comigo.", "Vamos buscar um passo confortável.", "Diminua um pouco, estamos juntos.") else listOf("Solte os ombros e diminua o ritmo.", "Respire e encontre um passo mais leve.", "Sem pressa, desacelere aos poucos.", "Reduza o esforço e observe sua respiração.")
                CoachEvent.FASTER -> if (tone == CoachTone.PARTNER) listOf("Se estiver confortável, ajuste um pouco o ritmo.", "Vamos conferir a meta, sem forçar.", "Se estiver bem, aproxime-se da meta.", "Boa, confira o ritmo sem se cobrar.") else listOf("Observe seu esforço antes de ajustar.", "Só ajuste o ritmo se estiver confortável.", "Respire e confira sua meta, sem pressa.", "Escute seu corpo ao conferir o ritmo.")
                CoachEvent.HALFWAY -> if (tone == CoachTone.PARTNER) listOf("Boa! Chegamos à metade.", "Metade feita, seguimos juntos.", "Você completou metade do treino.", "Muito bem, já estamos na metade.") else listOf("Metade concluída. Respire com calma.", "Você chegou à metade. Observe seu corpo.", "A primeira metade passou. Siga confortável.", "Estamos na metade. Solte os ombros.")
                CoachEvent.FINAL -> if (tone == CoachTone.PARTNER) listOf("Estamos na reta final, sem forçar.", "Boa! Falta a parte final.", "Vamos terminar no seu ritmo.", "Chegamos ao fim do percurso planejado.") else listOf("Última parte. Continue confortável.", "Falta pouco; não precisa acelerar.", "Respire com calma nesta parte final.", "Siga leve até terminar.")
                CoachEvent.GPS_WEAK -> if (tone == CoachTone.PARTNER) listOf("O GPS perdeu precisão; vamos pelo esforço.", "Sinal fraco. Aguarde para conferir o ritmo.", "O GPS oscilou. Siga pelo esforço.", "Estamos aguardando o GPS melhorar.") else listOf("GPS instável. Guie-se pelo esforço.", "O sinal enfraqueceu. Aguarde com calma.", "A leitura de ritmo pode oscilar; siga confortável.", "GPS impreciso. Observe seu esforço.")
                CoachEvent.GPS_RECOVERED -> if (tone == CoachTone.PARTNER) listOf("Boa, o GPS voltou.", "Recuperamos o sinal de GPS.", "O sinal melhorou. Seguimos juntos.", "GPS disponível novamente para você.") else listOf("O sinal de GPS voltou.", "A localização foi recuperada.", "GPS disponível novamente.", "A leitura do GPS melhorou.")
                CoachEvent.HEART_HIGH -> if (tone == CoachTone.PARTNER) listOf("Seu batimento está alto. Vamos reduzir.", "Frequência alta; diminua o esforço.", "Desacelere e observe o batimento.", "Vamos mais devagar; pare se sentir mal.") else listOf("Batimento alto. Reduza o esforço.", "Desacelere e observe como se sente.", "Diminua o ritmo; pare se sentir mal.", "Respire e reduza o esforço agora.")
                CoachEvent.FUEL -> if (tone == CoachTone.PARTNER) listOf("Vamos conferir sua água.", "Hora de lembrar da hidratação planejada.", "Confira sua água e alimentação planejadas.", "Lembre do que preparou para o longão.") else listOf("Confira se precisa de água.", "Lembre da hidratação que planejou.", "Observe sua necessidade de água.", "Siga com calma seu plano de alimentação.")
                CoachEvent.ENCOURAGEMENT -> core
            }
        }
    }
}
