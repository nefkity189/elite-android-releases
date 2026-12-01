# Como fazer o Coach funcionar (100% gratuito)

Complementa o `SPEC.md` (visual). Aqui está a LÓGICA, escrita sobre o código atual do ELITE (src_7). Nenhuma peça abaixo tem custo: tudo é recurso do próprio Android ou biblioteca oficial gratuita. Sem chave de API, sem servidor, sem internet.

## 1. O que o app já tem (não refazer)
`service/RunTrackingService.kt` já tem `TextToSpeech` em pt-BR (`onInit`, `configureEliteCoachVoice`), foco de áudio (`requestAudioFocusAndSpeak`, `releaseAudioFocus`), `speakAndVibrate(text, vibrate)`, clipes gravados em `R.raw` para frases fixas ("Agora, corra", "Agora, ande"), avisos de distância por `KmMilestoneTracker` e o estado `ttsAvailable`/`ttsWarning` em `_runState`. As preferências `voiceEnabled`, `avisoDistanciaAtivo`, `avisoDistanciaMetros` já chegam ao serviço por `intent extra`.
Decisão para o dono: os clipes gravados NÃO obedecem à "velocidade" nem à "voz" escolhidas. Regra recomendada: a velocidade e a escolha de voz valem só para a fala sintetizada; os clipes continuam como estão.

## 2. O que falta e como fazer, em ordem

### Etapa A. Preferências novas (1 dia)
Guardar: `coachTopicos` (step, pace, km, half, cheer, gps; padrão tudo ligado, incentivo desligado), `coachFrequencia` (500, 1000 ou 5min), `coachVozNome` (String, nome da `Voice`), `coachVelocidade` (0, 1 ou 2), `ritmoAlvoSegKm` (Int, padrão 340), `avisarForaFaixa` (Boolean).
Onde: mesmo lugar de `voiceEnabled` (RunnerProfileEntity e GlobalSessionStore). Coluna nova de Room exige migração nas 5 bases, `MigrationTest` e inclusão no `BackupManager` (regra do projeto). Alternativa mais barata: um `DataStore` de preferências só do Coach, sem mexer no Room; o backup então precisa exportar esse arquivo também.
Passar ao serviço por novos `EXTRA_*`, como já é feito com `EXTRA_AVISO_DISTANCIA_METROS`.

### Etapa B. Voz e velocidade (meio dia)
Em `configureEliteCoachVoice(engine, locale)`: hoje fixa `setSpeechRate(1.0f)`. Trocar por `setSpeechRate(listOf(0.85f, 1.0f, 1.2f)[coachVelocidade])`.
Lista de vozes para a tela: `tts.voices.filter { it.locale.language == "pt" && it.locale.country == "BR" && !it.isNetworkConnectionRequired }`, ordenadas por `quality`. A tela chama a lista como "Voz 1, 2, 3". Ao escolher: `tts.voice = voz`.
Voz ausente: `ttsAvailable == false` mostra o banner; o botão dispara `Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA)`. Gratuito, vem do Google/Samsung TTS do aparelho.
Teste de voz na tela: a tela de configurações cria o PRÓPRIO `TextToSpeech` (não depende do serviço, que só existe durante a corrida), fala a frase e chama `shutdown()` ao sair.

### Etapa C. Frase de exemplo e frases reais com a MESMA função (meio dia)
Criar `CoachPhrases.kt` (Kotlin puro, sem Android) com funções que recebem números e devolvem texto: `km(indice, ritmoSeg)`, `meioKm(distancia)`, `tempo(minutos, distancia)`, `foraDaFaixa(delta)`, `etapa(...)`. O serviço e a tela de configurações usam essas funções. Assim o "Você vai ouvir" nunca mente. Números por extenso ("cinco e quarenta") evitam leitura errada do TTS; o protótipo tem a conversão em JavaScript (`say`/`pw`), portar para Kotlin e cobrir com teste unitário (0 a 59 segundos, 1 a 20 km).

### Etapa D. Gatilhos novos no serviço (1 a 2 dias)
No bloco de localização que já calcula `totalDistanceMeters` (por volta da linha 928 do serviço):
1. Frequência por tempo (5 min): um contador de tempo em movimento; ao cruzar múltiplos de 300 s, falar tempo e distância. Reaproveitar o padrão do `KmMilestoneTracker`.
2. Ritmo fora da meta: calcular o ritmo dos últimos 30 s (média móvel de distância por tempo). Falar "Um pouco mais devagar" se estiver mais de 15 s/km mais rápido que o alvo; "Um pouco mais rápido" se mais lento. Regras para não irritar: só depois dos primeiros 200 m, no máximo 1 aviso a cada 45 s, e só repetir depois que o ritmo voltar à faixa (histerese de 5 s/km).
3. Metade e reta final: só quando há distância-alvo (treinos 2,5k, 5k, 10k). Disparar uma vez em 50% e uma vez a 90%.
4. GPS fraco: quando a precisão do fix passa de 50 m por mais de 10 s, falar uma vez; ao voltar, falar "GPS recuperado". O app já tem filtro de fixes; usar o mesmo critério.
5. Incentivo: máximo 1 frase a cada 3 minutos, sorteada de uma lista curta de 6 a 8 frases; só se o tópico estiver ligado.
Fila de fala: uma única fila no serviço com prioridade (etapa > ritmo > distância > metade > GPS > incentivo). Nunca falar duas coisas ao mesmo tempo (`QUEUE_ADD` para as comuns, `QUEUE_FLUSH` só para troca de etapa).
Tudo passa por `speakAndVibrate`, que já respeita `voiceEnabled`.

### Etapa E. Música e tela bloqueada (já resolvido, só conferir)
O foco de áudio deve ser `AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK` para a música abaixar e voltar. A fala em tela bloqueada funciona porque o serviço é foreground (`location|specialUse`). Conferir os dois num aparelho real.

### Etapa F. Pulseira de batimentos por Bluetooth (2 a 3 dias, gratuito)
Sem biblioteca paga. API nativa `android.bluetooth.le`.
- Serviço GATT padrão "Heart Rate": UUID `0000180D-0000-1000-8000-00805F9B34FB`; característica de medida `00002A37-0000-1000-8000-00805F9B34FB`; ativar notificação escrevendo no descritor `00002902-...`. O primeiro byte são flags: bit 0 = 0 significa batimento em 8 bits no byte seguinte; bit 0 = 1 significa 16 bits. Funciona com cintas e pulseiras que transmitem batimento padrão (Polar, Garmin em modo transmissão, Wahoo, Coospo e similares).
- Permissões (Manifest + pedido em tempo de execução SÓ quando o usuário toca em "Procurar pulseira"): Android 12 ou superior: `BLUETOOTH_SCAN` (com `neverForLocation`) e `BLUETOOTH_CONNECT`. Android 11 ou inferior: `BLUETOOTH`, `BLUETOOTH_ADMIN` e `ACCESS_FINE_LOCATION` (já existe).
- Classe `HeartRateSensor` com `scan()`, `connect(mac)`, `disconnect()` e um `StateFlow<Int?>` com o batimento. Guardar o MAC da pulseira pareada e reconectar ao iniciar a corrida. Reconexão automática com espera de 3, 6 e 12 s.
- A conexão vive dentro do `RunTrackingService`. Para manter a conexão com a tela bloqueada, acrescentar `connectedDevice` ao `foregroundServiceType` e a permissão `FOREGROUND_SERVICE_CONNECTED_DEVICE`.
- Mostrar o batimento na `ActiveRunScreen` e gravar uma amostra por segundo (ou a cada 5 s) na tabela da corrida para o resumo e o Health Connect. Coluna nova = migração nas 5 bases.
- Zonas: porcentagens da frequência máxima (50 a 60, 60 a 70, 70 a 80, 80 a 90, 90 a 100). O Coach pode falar "Zona 4" quando mudar de zona (tópico opcional futuro).

### Etapa G. Health Connect (2 a 3 dias, gratuito)
Biblioteca oficial `androidx.health.connect:connect-client` (sem custo, sem chave).
- Manifest: `<queries><package android:name="com.google.android.apps.healthdata"/></queries>`; uma Activity (ou alias) com a ação `androidx.health.ACTION_SHOW_PERMISSIONS_RATIONALE` que mostra a política de privacidade; e, para o Android 14, um `activity-alias` com `android.intent.action.VIEW_PERMISSION_USAGE` e a categoria `android.intent.category.HEALTH_PERMISSIONS`. O site elitesch.web.app já tem política de privacidade: ligar ali.
- Disponibilidade: `HealthConnectClient.getSdkStatus(context)`. `SDK_UNAVAILABLE` = não suportado; `SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED` = mostrar "Instalar Health Connect" (abrir a loja do app `com.google.android.apps.healthdata`). No Android 14 ou superior já vem no sistema.
- Permissões: `HealthPermission.getWritePermission(ExerciseSessionRecord::class)`, `DistanceRecord`, `HeartRateRecord` (leitura) e, se o usuário ligar "Salvar o trajeto", a de rota. Pedir com `PermissionController.createRequestPermissionResultContract()` só ao tocar em "Permitir acesso".
- Gravar ao terminar a corrida: um `ExerciseSessionRecord` (tipo `EXERCISE_TYPE_RUNNING`, início, fim, título) mais `DistanceRecord` e, se houver, `HeartRateRecord` com as amostras. Trajeto: `ExerciseRoute` dentro da sessão; o Android pede consentimento do usuário a cada treino (`ExerciseRouteResult.ConsentRequired`), por isso a chave diz "pede confirmação a cada treino".
- Gravar na hora certa: depois de salvar a corrida no banco do ELITE, com `try/catch` e uma fila de reenvio (se falhar, tentar de novo no próximo abrir do app). Guardar "último envio" para a linha "Conectado" da tela.
- Limite importante: o Health Connect NÃO entrega batimentos em tempo real. Ele serve para guardar e ler dados depois. Batimento ao vivo = pulseira Bluetooth (etapa F). Batimentos de um relógio (Galaxy Watch, Pixel Watch etc.) chegam ao Health Connect depois da sincronização do relógio e podem ser lidos no RESUMO da corrida (ler `HeartRateRecord` no intervalo da sessão).

### Etapa H. Relógio Wear OS (fase 2, NÃO fazer agora)
É outro aplicativo (módulo `wear`), com Health Services para batimento ao vivo e tela no pulso. Gratuito para criar, mas é projeto separado. Só depois de A a G estarem estáveis.

## 3. Ordem de entrega sugerida
1. Etapas A, B, C e a tela Coach (valor imediato, risco baixo).
2. Etapa D (gatilhos).
3. Etapa F (pulseira) com a tela Saúde.
4. Etapa G (Health Connect) e o resumo com curva de batimento.
5. Etapa H (relógio), depois.

## 4. Testes mínimos (aceite)
- Unitários: `CoachPhrases` (números por extenso), a média móvel e a histerese do ritmo, o interpretador de bytes do batimento (8 e 16 bits).
- Aparelho real, tela bloqueada, com música tocando: 5 km com todos os tópicos ligados; nenhum aviso sobreposto; a música volta ao volume normal.
- Sem voz pt-BR instalada: o banner aparece, bipes e vibração funcionam, a corrida não quebra.
- Pulseira: parear, desligar no meio, ligar de novo (reconecta sozinha); sem pulseira, a corrida segue normal.
- Health Connect: ausente, sem permissão e conectado; uma corrida de teste aparece no app Health Connect com distância e tempo.
- Backup e restauração mantêm as preferências novas.

## 5. Custos e limites honestos
Custo: zero. Distribuição por APK no GitHub não passa por revisão da Play; o Health Connect pode exigir testar em aparelhos reais para confirmar o comportamento. Esta documentação foi escrita lendo o código, mas nada foi compilado nem executado em aparelho. Nomes de classes e permissões da biblioteca do Health Connect mudam entre versões: conferir a documentação oficial da versão que o projeto usar.

## 6. Compatibilidade com relógios (pesquisa de nov/2026)

Regra de ouro: o ELITE NÃO fala com marcas. Ele aceita duas fontes universais, e cada relógio entra por uma delas.
- Fonte 1, AO VIVO: qualquer aparelho que transmita batimento pelo perfil Bluetooth padrão "Heart Rate" (UUID 180D). É a etapa F. Filtrar o scan por esse serviço e mostrar todos os aparelhos encontrados pelo nome.
- Fonte 2, DEPOIS DA CORRIDA: Health Connect (etapa G). O relógio sincroniza com o app da marca, o app da marca grava no Health Connect e o ELITE lê os batimentos do intervalo da corrida.
- Caso sem nenhuma das duas: o relógio não serve para o ELITE. Dizer isso na tela, sem prometer.
- ANT+ NÃO é suportado (a maioria dos celulares Android não tem rádio ANT+). Dizer isso ao usuário quando o manual do relógio só citar ANT+.

### 6.1 Quais relógios pesquisei
Não achei um ranking público de vendas por modelo no Brasil. O que existe são listas de popularidade em lojas e sites de avaliação. A de [My Best Brasil](https://br.my-best.com/22154) (popularidade, não vendas) traz: Amazfit Bip 6, Huawei Watch Fit 3, Garmin Forerunner 265, Garmin Forerunner 55, Amazfit Active 2, Garmin Forerunner 165, Huawei Watch GT 5, além de marcas genéricas baratas. Por isso a tabela abaixo é por MARCA e família, não por modelo. Apple Watch só funciona com iPhone e fica fora (o ELITE é Android).

| Marca e família | Ao vivo (BLE 180D) | Depois da corrida (Health Connect) | Situação |
|---|---|---|---|
| Garmin Forerunner (e Fenix, Venu) | Sim em vários modelos, pelo perfil Virtual Run ou por Transmitir frequência cardíaca | Sim: o Garmin Connect envia batimento, distância, calorias, altitude e passos ao Health Connect (só nessa direção) | Manual do Forerunner 245 cita só ANT+ na função "Transmitir durante a atividade". Por Bluetooth, a fonte (DC Rainmaker, 2020) lista Forerunner 245, 945 e Fenix 6; o Forerunner 645 só tem ANT+. FR 55, 165, 265: NÃO confirmado, testar. |
| Xiaomi Smart Band (Mi Band) | Sim, no Smart Band 10 há Configurações, Compartilhar FC, Ativar (FAQ oficial) | Não confirmado | Modelos antigos variam. |
| Amazfit (Bip, Active, GTR, GTS) | Não confirmado | Sim: o Zepp sincroniza vários dados com o Health Connect (só do Zepp para o Health Connect) | Tratar como "depois da corrida". |
| Samsung Galaxy Watch | Não: usuários pedem a função à Samsung e ela não existe | Sim, via Samsung Health para o Health Connect | "Depois da corrida". |
| Huawei (Watch Fit, GT) | Não confirmado | Não confirmado | Verificar em aparelho antes de prometer. |
| Cintas e pulseiras Bluetooth de batimento (Polar, Wahoo, Coospo, Magene e similares) | Sim, é o caso base | Não se aplica | Funcionam direto. É o caminho mais confiável. |
Observação: "não confirmado" quer dizer que eu não achei fonte oficial, não que não funcione. A tabela tem de ser validada com aparelhos reais (item 6.4).

### 6.2 O que implementar para isso funcionar em vários relógios
1. Scan por serviço 180D, sem filtrar por nome de marca. Listar os aparelhos achados com nome e sinal (RSSI). O usuário escolhe.
2. Tela "Como ativar no meu relógio" (já no protótipo, `saude-como-ativar.png`): folha com uma ficha por marca e um selo "Ao vivo", "Depois da corrida" ou "Verificar". O texto de cada ficha está no protótipo. Quando um modelo for validado em aparelho, atualizar o selo.
3. Reconexão tolerante: relógios que transmitem só durante uma atividade (Garmin Virtual Run, por exemplo) somem do scan quando a atividade para. Reconectar sozinho 3, 6 e 12 s depois e, se falhar, avisar "Sinal do relógio perdido" uma vez (tópico GPS/sensor do Coach).
4. Sem fonte ao vivo, a corrida segue normal e o resumo busca o batimento no Health Connect, se houver permissão.
5. Aceitar atraso e falhas: relatos de leitores indicam atraso e valores travados em alguns relógios transmitindo por Bluetooth. Descartar leituras fora de 30 a 230 bpm e marcar "sem sinal" se não vier valor por 5 s.
6. Aviso de bateria: transmitir batimento gasta a bateria do relógio (manual da Garmin). Dizer isso na ficha.

### 6.3 Relógio próprio do ELITE (futuro)
Wear OS (Galaxy Watch, Pixel Watch) aceita app próprio; Garmin aceita app Connect IQ (linguagem Monkey C). São projetos separados e só valem depois das fontes 1 e 2 estarem estáveis. Garmin e Zepp não recebem dados do Health Connect, então enviar o treino planejado ao relógio por esse caminho NÃO é possível.

### 6.4 Teste de compatibilidade (antes de prometer um modelo)
Para cada relógio: 1) ativar a transmissão no relógio; 2) abrir o app gratuito nRF Connect e conferir se o relógio aparece com o serviço Heart Rate (180D); 3) abrir o ELITE, achar o relógio e correr 10 minutos; 4) comparar o batimento do ELITE com o do relógio; 5) terminar a corrida e conferir se o batimento aparece no Health Connect. Registrar o resultado numa tabela (modelo, versão do firmware, ao vivo sim/não, atraso, Health Connect sim/não) e atualizar os selos da folha "Como ativar no meu relógio".

Fontes: [Android Central, Garmin e Health Connect](https://www.androidcentral.com/wearables/garmin/heres-everything-garmin-will-and-wont-share-with-google-health-connect); [manual Garmin Forerunner 245](https://www8.garmin.com/manuals/webhelp/forerunner245/EN-US/GUID-57A88A77-3813-4E79-9DB1-FC95B06F01BA.html); [DC Rainmaker, Garmin broadcasting](https://dcrainmaker.com/2020/04/garmin-wearable-broadcasting.html); [Xiaomi Smart Band 10 FAQ](https://mi.com/global/support/faq/details/KA-579104); [Gadgets & Wearables, Zepp e Health Connect](https://gadgetsandwearables.com/2025/01/24/zepp-health-connect/); [Samsung Community, transmissão de FC no Galaxy Watch](https://us.community.samsung.com/t5/Galaxy-Watch/Feature-Request-Heart-Rate-Broadcasting-via-BLE-for-Galaxy-Watch/td-p/3314341).
