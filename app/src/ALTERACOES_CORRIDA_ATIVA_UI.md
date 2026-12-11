# Corrida ativa: clima no cabeçalho, FC com ícone, ícones no clima e bússola abaixada

Pacote de design `corrida-ativa-clima/` (v1 a v4). Esta lista é o que foi aplicado no código.

## O que muda para o usuário
- O chip de clima deixa de ficar solto por cima da tela: vai para o cabeçalho, ao lado do chip de GPS (y 24..56, sem ocupar altura nova).
- O chip de clima usa ícones: termômetro (temperatura), termômetro com riscos (sensação térmica) e gota (umidade). O ponto de nível virou a cor do termômetro. Leitura antiga = tudo cinza + relógio (só se couber).
- A linha "Frequência cardíaca: 82 bpm" virou um selo (coração + número + "bpm") à esquerda do anel do cronômetro. O hero sobe 30dp e fica na mesma posição com ou sem sensor. Vale também na corrida livre.
- O MapLibre agora ocupa **só a área abaixo do bloco de medidas** (da base do hero até o fim da tela; a barra de ações fica por cima). Atrás do cabeçalho, cronômetro e medidas fica só o fundo sólido. O topo do mapa tem uma borda suave de 40dp. A bússola fica 16dp abaixo do topo do mapa e a câmera centraliza o ponto acima da barra de ações (`cameraBottomInset`).
- No mapa claro, Altitude e Ganho voltam a ser legíveis: o degradê escuro sobre o mapa agora acompanha a base real do bloco de medidas (antes eram % fixas da tela e a linha de elevação ficava depois do fim do degradê).
- A bússola ("N") fica 49dp mais abaixo (ancorada pelo topo a 430dp), fora de cima de "+0 / Ganho (m)". Nada do botão foi alterado além da posição.

## Arquivos
Alterados:
- `main/java/com/elite/sch/app/weather/WeatherComponents.kt` (LF): `WeatherChip(..., compact: Boolean = false)` (compact = chip com ícones, área de toque 48dp, pílula 32dp; padrão = visual antigo, usado na tela Hoje); `RunWeatherOverlay` agora recebe `weather: CachedWeather?` e só desenha o alerta de 8 s (o chip saiu daqui).
- `main/java/com/elite/sch/app/ui/screens/ActiveRunScreen.kt` (CRLF): mapa só abaixo do hero (`Modifier.padding(top = base do hero)`, criado só depois de medir), `compassTopOffset = 16.dp`, `cameraBottomInset`, degradê de borda de 40dp (`heroBottomInRoot`, `scrimTopInRoot`, `scrimHeightPx`; `EliteTopScrimStops` fica como reserva); `rememberWeather` chamado uma vez na tela; cabeçalho com `Row(weight 1f)` [GPS + clima]; removida a linha de texto da FC; `TimerWithHeartRate` no hero estruturado; `heartBpm` para `FreeRunLayout`; `compassTopOffset = 430.dp`; `RunWeatherOverlay(weather = weather, ...)`.
- `main/java/com/elite/sch/app/ui/components/FreeRunLayout.kt` (LF): parâmetro `heartBpm: Int? = null`; anel dentro de `TimerWithHeartRate`.
- `main/java/com/elite/sch/app/ui/components/MapComponents.kt` (CRLF): `MapViewComposable(compassTopOffset: Dp? = null, cameraBottomInset: Dp? = null)`. Nulos = bússola e câmera como antes (`CenterRight` + 12dp; padding superior de 20%), então a `MapScreen` não muda.

Novos:
- `main/java/com/elite/sch/app/ui/components/HeartRateBadge.kt`: `HeartRateBadge` e `TimerWithHeartRate`.
- `main/res/drawable/ic_weather_temp.xml`, `ic_weather_feels.xml`, `ic_weather_humidity.xml`, `ic_weather_stale.xml`.

## Não verificado (sem Android SDK no ambiente de geração)
Nada foi compilado nem rodado em aparelho. Antes de commitar:
1. Compilar (`./gradlew :app:compileDebugKotlin` ou equivalente) e abrir a corrida ativa no aparelho.
2. Conferir: com clima, o chip fica ao lado do GPS e não cobre "Caminhe", coach nem FC; com "GPS desligado" os 3 pares ainda cabem; o toque no chip abre "Clima para sua corrida".
3. Conferir: com sensor de FC, o selo aparece à esquerda do anel e o anel não sai do centro; sem sensor, nada se desloca.
4. Conferir: o mapa começa logo abaixo de Altitude/Ganho (nada de mapa atrás do cronômetro), sem linha dura na borda; ponto de posição visível acima da barra de ações; "Rota completa" mostra o trajeto inteiro (se ficar sob a barra, trocar por `newLatLngBounds` com 4 paddings); funciona no mapa claro e no escuro.
5. Conferir: a bússola não cobre "Ganho (m)". Se o aviso de bateria estiver visível o hero desce e a folga some (não tratado); ajustar `compassTopOffset` se precisar.
6. `WeatherUiTest` (androidTest) usa o chip padrão e não deveria mudar.

## Sala da missão: selo "FALTA 1 COMPETIDOR" colado no número da contagem
Causa: o `Row` do topo do cartão (rótulo "COMEÇA EM" + selo de status) não tinha `fillMaxWidth`, então o `SpaceBetween` não fazia nada: o selo ficava colado no rótulo, bem em cima do número (45:45).
Layout novo, tudo centralizado (escolha do usuário):
1. Selo de status no topo, centralizado (FALTA 1 COMPETIDOR, CONFIRMADA, GO!, LARGADA EM n, ENTRADA TARDIA).
2. "COMEÇA EM" centralizado, logo abaixo do selo.
3. Contagem (45:45) centralizada.
4. Linha do alarme centralizada. As métricas (DISTÂNCIA / HORÁRIO / MÍNIMO) e "Vence quem concluir primeiro" ficam como estavam.
- `ui/screens/competition/CompetitionFlowScreen.kt` (`CompetitionRoomScreen`): o `Row` foi removido; selo e rótulo usam `Modifier.align(Alignment.CenterHorizontally)`; a contagem trocou `fillMaxWidth()` por `align(CenterHorizontally)`; o alarme usa `Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)`.
- `ui/components/competition/CompetitionComponents.kt` (`CompetitionPill`): novo parâmetro opcional `compact: Boolean = false` (28dp de altura, texto 12sp, padding 10/4). Padrão = visual de hoje, então os outros 26 usos do selo não mudam.
Conferir no aparelho: com o estado `LARGADA EM n` (contagem de 72sp, vermelha) e `GO!`, o conjunto continua centrado e cabe; "ENTRADA TARDIA · mm:ss" cabe em uma linha.

## Corrida livre: tela Hoje mais completa
A tela Hoje do modo corrida livre era só título, texto, botão e histórico. Agora segue a mesma linguagem do Hoje com plano:
1. Cabeçalho com data ("Segunda-feira, 7 de dezembro") e saudação ("Olá, <nome>").
2. Faixa da semana (segunda a domingo): hoje em destaque, ponto verde nos dias com corrida salva; tocar num dia com corrida abre a atividade.
3. Cartão "Corrida livre": ícone, descrição curta, três selos (GPS, Ritmo, Percurso), "Tudo fica registrado neste celular." e o botão Começar treino livre / Retomar corrida.
4. Dois cartões de totais da semana: "N corridas esta semana" e "X,X km / N min em movimento".
5. "Corridas recentes" com o histórico (mesmos cartões, agora na superfície do tema e com as fontes do app). Estado vazio com ícone.
6. "Proteja seu histórico": texto curto + botão Abrir perfil e backup.
- `ui/screens/FreeRunHomeScreen.kt`: novos parâmetros opcionais no fim, `userName: String = ""` e `currentDate: LocalDate = LocalDate.now()`; os 6 primeiros parâmetros e todas as tags de teste (`free_run_home`, `free_run_start`, `free_run_empty`, `free_run_history_<id>`) foram mantidos. Novas tags: `free_run_greeting`, `free_run_week_strip`, `free_run_day_<dia>`, `free_run_hero`, `free_run_week_stats`.
- `MainActivity.kt` (CRLF): passa `userName = state.userName` e `currentDate = state.currentDate` para a `FreeRunHomeScreen`.
Conferir no aparelho: o botão Começar treino livre aparece sem rolar em telas de ~640dp; com fonte grande os três selos (GPS/Ritmo/Percurso) cabem (o texto usa reticências se faltar espaço); o toque num dia com corrida abre a atividade certa; `FreeRunHomeScreenTest` continua passando.

## Corrida ativa: duas visualizações (detalhada e mapa em destaque)
Sem funções novas: as mesmas medidas, botões (Pausar/Parar), bússola, leque de estilos do mapa, engrenagem e chips de GPS/clima, em dois arranjos. O usuário escolhe e a escolha é lembrada (`SharedPreferences` "elite_run_ui", chave `map_focus`).
- **Detalhada (padrão, como já era):** novo botão redondo no canto superior esquerdo do mapa (ícone de expandir, tag `run_expand_map`) troca para o mapa em destaque.
- **Mapa em destaque:** o mapa ocupa a tela toda; o bloco de medidas some; em cima ficam os chips de GPS e clima, a engrenagem e a linha do coach (agora numa pílula de vidro para ler sobre o mapa, começando 8dp abaixo da engrenagem para não encostar nela); a bússola desce para ficar abaixo do aviso/coach; embaixo, um painel compacto (`run_map_panel`) com faixa de status (Corrida livre / "Corra|Caminhe · Etapa x de y" / Pausado, cor do passo, amarelo se pausado) e o botão de voltar (ícone de recolher, tag `run_collapse_map`), as medidas Tempo, Ritmo (min/km) e Distância (km) (+ FC quando há sensor) e a linha "A seguir: ..." nos treinos do plano; depois a barra Pausar/Parar de sempre. A câmera centraliza o ponto acima do painel.
- Sem mapa (GPS desligado) a tela volta sozinha para a visualização detalhada.
- `ui/screens/ActiveRunScreen.kt` (CRLF): estado `mapFocusPref`/`mapFocus`, painel `RunMapPanel` e `RunMapMetric` (privados, no fim do arquivo), hero e card "A seguir" condicionais, degradê do mapa específico do modo destaque, `topStackBottomInRoot` para a bússola. Imports novos: `Fullscreen`, `FullscreenExit`, `foundation.border`.
Conferir no aparelho: alternar várias vezes sem o mapa "pular"/piscar; a escolha persiste ao abrir outra corrida; com o aviso de bateria e o coach visíveis a bússola não cobre nada; o ponto fica visível acima do painel; painel com 4 medidas (com FC) cabe em telas estreitas; texto do painel legível no mapa claro e no escuro; "Rota completa" enquadra o trajeto acima do painel.
