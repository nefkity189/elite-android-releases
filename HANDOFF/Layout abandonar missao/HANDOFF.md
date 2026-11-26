# HANDOFF - Botão "Abandonar missão" (segure 1,5 s) na prova online  (v1)

Origem: pedido sem screenshot; o botão foi localizado no código e o diagnóstico abaixo vem da leitura do Compose, não de um print. Se algo não bater com o que você vê no aparelho, mande o print.

Arquivo: `app/src/main/java/com/elite/sch/app/ui/screens/competition/CompetitionFlowScreen.kt`, `HoldToAbandonButton` (linhas ~771-905), usado no fim de `MissionRaceScreen` (linha ~974, tela da prova ao vivo).

## 1. Objetivo
Botão de abandono da prova ao vivo, protegido contra toque acidental: precisa segurar **1,5 s**. O visual novo deixa de ser o elemento mais pesado da tela (hoje é uma pílula vermelha cheia de 68dp, mais chamativa que o cronômetro) e passa a ser um controle discreto, premium e que **mostra o progresso do segurar**.

**Problemas encontrados no código atual (`HoldToAbandonButton`):**
1. **Desalinhado com o resto da tela.** A coluna da tela já tem padding horizontal 16 e o botão soma outro `padding(horizontal = 16.dp)`: fica com 329dp de largura enquanto os cards têm 361.
2. **Texto e indicador sobrepostos.** Ao segurar, um `CircularProgressIndicator` de 46dp aparece no centro, em cima do texto "Solte p/ cancelar", que também está no centro. Ficam um sobre o outro.
3. **Dica nunca aparece num toque rápido.** O aviso "Segure 1,5s para desistir" só é exibido quando `waitForUpOrCancellation()` retorna `null` (gesto cancelado). Um toque normal devolve o evento de soltar (não nulo), então o usuário toca, nada acontece e não há nenhuma explicação.
4. **Código morto.** `completionScale` só anima quando `isHolding && progress >= 1f`, mas `isHolding` vira `false` antes de `onAbandon()`; a animação nunca roda.
5. **Sem acessibilidade.** Só há `pointerInput`; TalkBack não consegue acionar o botão (não existe `onClick`/`onLongClick` semântico, nem `contentDescription`).
6. **Sem feedback tátil** ao começar nem ao concluir.
7. **Dedo solto = progresso zera de uma vez** (`snapTo(0f)`), sem retorno visual suave.
8. **Pode disparar duas vezes.** Nada trava o botão depois de `onAbandon()`; um segundo toque durante a chamada de rede chama `confirmAbandonMission` de novo.
9. **Peso visual errado.** Vermelho sólido de 68dp para uma ação destrutiva e rara; compete com o cronômetro (92sp) e "Sua posição".
10. **Texto divergente.** O botão diz "Desistir"; a sala de espera diz "Abandonar prova"; o pedido fala "Abandonar missão". Padronizado para **"Abandonar missão"**.

**Solução:** pílula escura de 64dp com borda vermelha discreta, ícone de saída em círculo, título + legenda ("Segure para confirmar") e uma pastilha à direita com a contagem ("1,5 s"). Ao segurar, um preenchimento vermelho avança da esquerda para a direita em 1,5 s, com uma linha de borda mais clara na frente, a legenda vira "Solte para cancelar" e a pastilha faz a contagem regressiva. Ao completar, a pílula fica vermelha cheia ("Abandonando…") e trava.

## 2. Dispositivo
Poco X7, 393 x 851 dp, tema escuro Elite, Jetpack Compose. Fontes: Barlow Condensed (números), Inter (texto). Premissa do protótipo: status bar 32dp e barra de gestos 20dp já descontadas pelo pai (`statusBarsPadding().navigationBarsPadding()` em `CompetitionFlowScreen`, linha 271); o `screen.html` representa isso com padding 32 em cima e 20 embaixo.

## 3. Tokens
Paleta Elite (`ui/theme/Color.kt`).

| Variável CSS | Valor | Nome Kotlin |
|---|---|---|
| --bg | #0A0B09 | `Background` |
| --card | #161911 | `Card` (fundo da pílula em repouso) |
| --elevated | #1D2116 | `CardElevated` |
| --line | rgba(236,232,218,.10) | `Line` |
| --text | #ECE8DA | `Text` |
| --muted | #8F9384 | `TextMuted` |
| --olive | #A3B565 | `Olive` |
| --red | #D12B2B | `Red` |
| --red-soft | rgba(209,43,43,.15) | `RedSoft` (círculo do ícone, pastilha) |
| --red-line | rgba(209,43,43,.35) | `RedLine` (borda em repouso; já existe) |
| --red-fill | rgba(209,43,43,.30) | `Red.copy(alpha = 0.30f)` (preenchimento do segurar) |
| --red-text | #F0837E | **`RedText`** (novo, `Color(0xFFF0837E)`) |
| --on-red | #FFF4F0 | `OnRed` |

`RedText` é novo: o vermelho `#D12B2B` sobre `Card` só tem contraste 3,5:1 e não serve para texto pequeno. `RedText` dá 7,0:1 sobre `Card`, 6,3:1 sobre `RedSoft` e 5,4:1 sobre o preenchimento. `OnRed` sobre `Red` dá 4,75:1.

Tipografia (via `CompetitionText`, que usa lineHeight = 1,2 x tamanho): título 15 bold (Inter); legenda 12 regular; pastilha 12 bold com algarismos tabulares.

## 4. Mapa de componentes
| data-id | Composable | Arquivo | Novo? |
|---|---|---|---|
| `screen` | `MissionRaceScreen` | `CompetitionFlowScreen.kt` | não (contexto) |
| `race.column` .. `race.info` | blocos da tela da prova (pílulas, cronômetro, progresso, métricas, placar, aviso) | `CompetitionFlowScreen.kt` | **não alterar**; só desenhados para dar contexto de altura |
| `race.abandon` | `HoldToAbandonButton` | `CompetitionFlowScreen.kt` | reescrito (mesma assinatura, mesmo `testTag("btn_abandon_hold")`) |
| `race.abandon.fill` / `.edge` | preenchimento e linha de frente (desenhados com `drawBehind`) | `CompetitionFlowScreen.kt` | novo |
| `race.abandon.icon` | círculo 40 com `Icons.AutoMirrored.Filled.ExitToApp` | `CompetitionFlowScreen.kt` | novo |
| `race.abandon.title` / `.caption` | `CompetitionText` | `CompetitionFlowScreen.kt` | novo |
| `race.abandon.chip` | pastilha da contagem | `CompetitionFlowScreen.kt` | novo |

## 5. Regras de layout
Medidas em dp do `screen.html` (estado `repouso`).

- Botão: x=16, largura **361** (`fillMaxWidth()`, **sem** padding horizontal extra), altura **64** (`heightIn(min = 64.dp)` para aguentar fonte grande), forma pílula (`CircleShape`), fundo `Card`, borda 1 `RedLine`. Alvo de toque = o botão inteiro.
- Conteúdo em `Row`, `verticalAlignment = CenterVertically`, padding start 12 / end 14, gap 12:
  - ícone: círculo 40 (x=28, y=779), fundo `RedSoft`, glifo 22 `RedText`;
  - texto: `Column(weight(1f))`; título 15 bold `Text` (18 de linha), legenda 12 `TextMuted` (14 de linha, margem 2); `maxLines = 1` nos dois, com reticências;
  - pastilha: altura 28, padding horizontal 10, raio 14, fundo `RedSoft`, borda 1 `RedLine`, texto 12 bold `RedText`; ~49 de largura.
- Posição na tela: o botão é o último item da `Column` da tela (y=767 a 831 em 851), precedido por `race.info` (y=739, 18 de altura) com 10 de espaçamento. Não precisa de `navigationBarsPadding()` próprio (o pai já tem).
- **Elástico:** o placar (`race.board`) é o único `weight(1f)`; neste dispositivo mede 312 de altura e mostra 4 linhas e meia. O botão cresceu de 68 para 64: o placar ganha 4dp.
- Telas baixas (< 760dp): nenhum elemento é escondido; o placar encolhe (ele rola por dentro).
- Rolagem: não (a tela); o placar rola internamente, como hoje.
- **Estados de fase** (`HoldPhase`): `Idle`, `Holding`, `ReleasedEarly`, `Confirmed`.

### Comportamento (a regra de toque)
1. Dedo desce: fase `Holding`, haptic leve (`HapticFeedbackType.TextHandleMove`), `progress` anima 0 -> 1 em **1500 ms linear**.
2. Dedo sobe antes de 1500 ms (soltar **ou** cancelar): cancela a animação, `progress` volta a 0 em 200 ms, fase `ReleasedEarly`: legenda vira "Segure até completar" em `RedText` por 1800 ms e volta a "Segure para confirmar". Isso corrige o problema 3 (vale para toque rápido).
3. `progress` chegou a 1: fase `Confirmed` (uma única vez), haptic `HapticFeedbackType.LongPress`, chama `onAbandon()`; o botão fica travado (ignora novos toques) até a tela sair.
4. Contagem regressiva da pastilha = `(1 - progress) * 1,5 s` arredondada a 0,1, formatada `"%.1f s"` em pt-BR (vírgula).
5. Acessibilidade: `semantics { role = Role.Button; contentDescription = "Abandonar missão. Segure por 1,5 segundos para confirmar."; stateDescription = <legenda atual>; onLongClick(label = "Abandonar missão") { dispararUmaVez(); true } }`. O `onLongClick` semântico é o caminho do TalkBack (que já exige toque-e-segura); mantenha a trava de disparo único.

## 6. Estados
| Estado | Como disparar (states.json) | O que muda |
|---|---|---|
| repouso | `repouso` | Pílula escura, legenda "Segure para confirmar", pastilha "1,5 s", borda `RedLine` |
| segurando (30% e 75%) | `segurando_30`, `segurando_75` | Preenchimento até 30%/75%, linha `Red` de 2dp na frente, borda `Red`, legenda "Solte para cancelar" em `Text`, pastilha mostra 1,0 s / 0,4 s |
| soltou_cedo | `soltou_cedo` | Preenchimento zerado; legenda "Segure até completar" em `RedText` por 1,8 s |
| confirmado | `confirmado` | Pílula `Red` cheia, texto `OnRed`: "Abandonando…" / "Registrando desistência", pastilha "0,0 s"; toque ignorado |

Erro de rede após confirmar: o pai (`confirmAbandonMission`) hoje só registra log; se falhar, o botão deve **destravar** (volta a `Idle`) e a tela já mostra `CompetitionSync.error` acima. Precisa de um parâmetro `enabled`/`resetKey` vindo do pai; marcado como pergunta em aberto 3.
Vazio/carregando: não se aplicam.

## 7. Motion
| data-id | Gatilho | Propriedade | De -> Para | Duração | Atraso | Easing | Loop | Reduzir animação |
|---|---|---|---|---|---|---|---|---|
| `race.abandon.fill` | segurar | largura do preenchimento (`progress`) | 0 -> 1 | 1500ms | 0 | linear | não | **mantém** (é o indicador funcional da trava) |
| `race.abandon.fill` | soltar antes de completar | largura do preenchimento | valor atual -> 0 | 200ms | 0 | cubic-bezier(.4,0,.2,1) | não | pula para 0 |
| `race.abandon.edge` | segurar | posição/opacidade da linha de frente | segue o `progress`; visível só entre 0 e 1 | acompanha | 0 | linear | não | mantém |
| `race.abandon` | dedo desce / sobe | escala | 1 -> .98 -> 1 | 100ms | 0 | cubic-bezier(.4,0,.2,1) | não | sem escala |
| `race.abandon` | segurar | cor da borda | `RedLine` -> `Red` | 150ms | 0 | linear | não | instantâneo |
| `race.abandon.chip` | segurar | texto da contagem | "1,5 s" -> "0,0 s" | passos de 0,1 s | 0 | - | não | mantém |
| `race.abandon.title` / `.caption` | mudança de fase | troca de texto (cross-fade) | alpha 1 -> 0 -> 1 | 120ms | 0 | linear | não | troca direta |
| `race.abandon` | confirmar (progress = 1) | cor de fundo | `Card` -> `Red` | 120ms | 0 | linear | não | instantâneo |
| `race.abandon.caption` (soltou_cedo) | soltou antes | volta ao texto de repouso | - | espera 1800ms | 0 | - | não | igual |

No `screen.html` o preenchimento avança com `requestAnimationFrame` (não há `@keyframes`); as transições CSS correspondem às linhas de 200ms, 100ms, 150ms da tabela. Os estados parados estão em `states.json` via `__setHold(estado, progresso)`.

## 8. Assets
Fontes já existentes (`barlow_condensed_*.ttf`, `inter_*.otf`), nenhuma nova.
Ícone: `Icons.AutoMirrored.Filled.ExitToApp` (22dp; Material, já disponível no projeto via `material-icons-extended`). O `Icons.Default.Stop` antigo sai. O SVG do protótipo é só referência.

## 9. Mudanças
Em ordem. Arquivos sob `app/src/main/java/com/elite/sch/app/`.

| Arquivo / Componente | Hoje | Alvo | Observação |
|---|---|---|---|
| 1. `ui/theme/Color.kt` | sem token de texto vermelho legível | `val RedText = Color(0xFFF0837E)` junto de `Red`/`RedSoft` | Contraste >= 5,4:1 nos fundos usados |
| 2. `ui/screens/competition/CompetitionFlowScreen.kt` > `HoldToAbandonButton` (linhas ~771-905) | `Column` com `padding(horizontal = 16.dp)`; dica `Surface` acima; `Surface(CircleShape)` 68dp com `background(Red)`; `pointerInput` + `LaunchedEffect(isHolding)`; `CircularProgressIndicator` 46dp; "Desistir" / "Solte p/ cancelar"; `completionScale` morto | Um único `Box` de 64dp conforme seções 5 e 7: fundo `Card`, borda `RedLine`/`Red`, `drawBehind` lendo `progress.value` (não ler na composição), `Row` com ícone, texto e pastilha; gesto único com `awaitEachGesture` que lança `scope.launch { progress.animateTo(1f, tween(1500, LinearEasing)) }` e cancela/retorna a 0 ao soltar | Mantém a assinatura `(onAbandon: () -> Unit, modifier: Modifier = Modifier)` e `testTag("btn_abandon_hold")`. Remover imports que ficarem sem uso (`CircularProgressIndicator`, `AnimatedVisibility` se não usados em outro lugar do arquivo, `Icons.Default.Stop` só se ninguém mais usar). |
| 3. Mesmo composable: trava de disparo | `onAbandon()` pode rodar mais de uma vez | `var fired by remember { mutableStateOf(false) }`; checar e setar antes de `onAbandon()`; fase `Confirmed` ignora novos `awaitFirstDown` | Ver pergunta em aberto 3 para destravar em caso de erro |
| 4. Mesmo composable: feedback tátil | nenhum | `LocalHapticFeedback`: `TextHandleMove` ao tocar, `LongPress` ao confirmar | - |
| 5. Mesmo composable: acessibilidade | só `pointerInput` | `semantics` conforme seção 5 item 5 | Testar com TalkBack |
| 6. Textos | "Desistir", "Solte p/ cancelar", "Segure 1,5s para desistir" | "Abandonar missão", "Segure para confirmar", "Solte para cancelar", "Segure até completar", "Abandonando…", "Registrando desistência" | Remover a dica flutuante acima do botão (a legenda faz esse papel) |
| 7. Teste novo `src/test/.../ui/screens/competition/HoldToAbandonButtonTest.kt` | não existe | Robolectric/Compose: `performTouchInput { down(center); advanceEventTime(1600); up() }` -> `onAbandon` chamado 1 vez; `advanceEventTime(800)` -> 0 vezes e legenda "Segure até completar"; dois gestos completos seguidos -> 1 chamada | O composable é `private`: torne `internal` ou teste via `MissionRaceScreen`. |

## 10. Armadilhas
- **Leitura de `progress.value` na composição** recomporia a tela a cada frame. Leia só dentro de `drawBehind { }` e no `derivedStateOf` da contagem.
- **`Animatable` e gesto:** use o `CoroutineScope` do `pointerInput`/`rememberCoroutineScope()` e guarde o `Job`; ao soltar, `job.cancel()` e depois anime de volta a 0 (200ms). Não use `LaunchedEffect(isHolding)` + `snapTo(0f)` (causa o retorno seco e a corrida atual).
- **Disparo único:** o fim da animação e o dedo subindo podem acontecer no mesmo frame; sempre cheque `fired` antes de chamar `onAbandon()`.
- **Largura:** sem padding horizontal extra; o botão deve ter exatamente a largura dos cards (361dp).
- **Altura mínima, não fixa:** `heightIn(min = 64.dp)`; com fonte grande a legenda não deve cortar.
- **`weight(1f)` do placar:** o botão fica sempre ao final; não use `fill = false` no placar.
- **Borda por dentro:** `Modifier.border` desenha por dentro, igual ao `box-shadow: inset` do HTML; clip a pílula **antes** de desenhar o preenchimento para ele não vazar nos cantos.
- **Contraste:** nunca use `Red` (#D12B2B) como cor de texto pequeno sobre `Card`; use `RedText`. Durante o segurar, a legenda usa `Text` (o `TextMuted` cai para 4,4:1 sobre o preenchimento).
- **ARGB vs RGBA:** `rgba(209,43,43,.30)` = `Red.copy(alpha = 0.30f)`.
- **Redução de animações:** o preenchimento é o indicador da trava de segurança; não o desligue em `rememberReducedMotion()`, só as decorações (escala, retorno animado, cross-fade).
- **Mesmo padrão em outros lugares:** `ActionBar.kt` ("Parar") e `ActiveRunScreen.kt` usam a mesma lógica de segurar 1,5 s com o mesmo código frágil. Não foram tocados; se quiser, extraia depois um `HoldToConfirm` comum.

## 11. Aceitação
- Diff médio <= 3.0 e pior célula <= 10.0 em cada estado de `states.json`.
- `compare_bounds` ±2dp. Valores-chave (repouso): botão (16, 767, 361x64); ícone (28, 779, 40x40); bloco de texto (80, 782, ~222x34); pastilha (~314, 785, ~49x28); `race.info` (16, 739, 361x18); placar 312 de altura. A largura da pastilha e do bloco de texto depende da fonte (±4dp aceitável).
- Comportamento verificado no aparelho: segurar 1,5 s abandona uma vez; soltar a 0,8 s não abandona e mostra "Segure até completar"; toque rápido mostra a legenda de erro; TalkBack consegue acionar; haptics presentes.
- Contraste dos textos >= 4,5:1 (valores medidos na seção 3).
- Cada linha da tabela Motion implementada e conferida.
- Desvios aceitos: no HTML o retorno a 0 usa transição de 200ms em vez do `animateTo`; o haptic não existe no protótipo; as linhas do placar são dados fictícios.

## 12. Perguntas em aberto
1. **Qual tela você via?** Assumi a tela da prova ao vivo (`MissionRaceScreen`), onde está o botão de segurar 1,5 s. A sala de espera (`CompetitionRoomScreen`, depois que a prova começa) tem outro "Abandonar prova", que abre um `AlertDialog` sem trava de 1,5 s; **não mexi**. Quer unificar os dois no mesmo controle?
2. **Texto:** padronizei "Abandonar missão" (o app hoje alterna entre "Desistir" e "Abandonar prova"; o diálogo da sala também diz "prova").
3. **Destravar após erro:** `confirmAbandonMission` não devolve falha hoje; para o botão voltar a `Idle` em caso de erro de rede, o pai precisa passar um sinal (ex. `abandoning: Boolean`). Quer que entre no mesmo pacote?
4. **Alturas do dispositivo:** assumi status bar 32dp e barra de gestos 20dp; se o Poco X7 usar navegação por 3 botões, o placar perde ~28dp (sem impacto no botão).
