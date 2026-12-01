# LÓGICA: como o app decide, mostra e testa cada impedimento

Números de linha são da versão `0b050cbd-src.zip` e podem ter mudado; procure pelo texto indicado.
Nada aqui foi compilado. O Kotlin de `codigo/` é ponto de partida, ajuste ao que existir.

## 1. O problema de hoje
- `OnlineCompetitionRepository.joinMission` e `CompetitionDemoState.joinMission` usam `error("texto")` e `check(...) { "texto" }`. O texto vira `onlineSyncError`, e a lista mostra uma linha vermelha de 12 sp: "Falha na sincronização com o Firebase: <texto>".
- Consequência: regra normal do jogo parece falha técnica, o texto não é testável, e erros do Firestore (`permission-denied`) aparecem crus.
- Só a confirmação de abandono tem card (AlertDialog em `CompetitionFlowScreen`).

## 2. Desenho (4 peças)
1. `JoinBlockReason` (enum) + `JoinBlockedException` + `JoinBlock` + `toJoinBlock()`: ver `codigo/JoinBlockReason.kt`.
2. Pré-checagem pura `joinBlockFor(...)`: função Kotlin sem Android, devolve `JoinBlockReason?` para cada sala, usada pela lista para pintar selos e avisos antes do toque.
3. Lançar `JoinBlockedException` nos mesmos pontos onde hoje há `error`/`check` (tabela em `TABELA_MOTIVOS.md`, coluna "Origem"). Não mude a regra, só o tipo da falha.
4. UI: `JoinBlockedSheet`, `BlockNotice`, selos na `MissionRow` (ver `SPEC.md`). O estado `joinBlock: JoinBlock?` entra em `CompetitionUiState` e substitui `onlineSyncError` no `onFailure` de `joinMission` (linha ~380 de CompetitionDemoState). `onlineSyncError` continua para erros de listener (linhas ~143, 196, 223, 249), mas com texto novo: "Não foi possível atualizar as salas" e, se for rede, o aviso OFFLINE no lugar da linha vermelha.

## 3. Pré-checagem (assinatura sugerida)
```kotlin
data class JoinContext(
    val signedIn: Boolean, val userUf: String?, val online: Boolean,
    val nowMs: Long,                       // ServerTimeSync.nowSync()
    val lateJoinWindowMs: Long,            // DEMO_LATE_JOIN_WINDOW_MS
    val runIsActive: Boolean,              // RunTrackingService.runState.isRunning
    val activeMissionId: String?,          // CompetitionSync.activeMission()
    val hasConfirmedFinish: Boolean,       // CompetitionSync.hasConfirmedFinish()
    val presenceRoomId: String?,           // RoomPresencePrefs.load(...) válido e não expirado
)
fun joinBlockFor(m: DemoMission, uid: String?, ctx: JoinContext): JoinBlockReason?
```
Ordem de prioridade (a primeira que valer ganha), igual à ordem real de execução para que lista e toque nunca discordem:
NOT_SIGNED_IN, STATE_MISSING, OFFLINE (só para o toque, não bloqueia a lista em cache), OTHER_STATE, WITHDRAWN, RUN_IN_PROGRESS, IN_OTHER_ROOM, OTHER_RACE_OPEN, LATE_WINDOW, EMPTY_ROOM_EXPIRED, ROOM_FULL, MISSION_INVALID.
Casos de exceção: se `m.id == ctx.activeMissionId` ou `m.id == ctx.presenceRoomId`, nenhuma regra de "outra sala/outra prova/treino" se aplica (reentrar na própria sala é permitido, como hoje). Quem já está dentro da sala e dentro da janela não é bloqueado por LATE_WINDOW.

### 3b. Cuidados com a pré-checagem (revisão de 29/11)
- Ela usa dados locais, que podem estar velhos. O servidor (transação do Firestore) continua sendo a autoridade final: se a pré-checagem bloquear e o servidor permitiria, o toque deve **tentar a entrada** em vez de só abrir o card; se ela liberar e o servidor recusar, abre o card do motivo devolvido.
- Reentrada de quem já está na sala é tratada antes da janela de entrada no repositório. Preserve essa ordem; a pré-checagem nunca bloqueia por LATE_WINDOW quem já está na sala.
- O selo WITHDRAWN só aparece com dado confirmado pelo servidor (não de cache offline). Sem confirmação, não mostrar o selo: deixar a linha neutra e resolver no toque.
- Não remova nada do que a tela já tem: ranking, conquistas, compartilhar, assistir prova, resultados, permissão de localização, verificação de alarmes antes da inscrição, retomada da própria prova. O protótipo mostra só a região das missões; adapte sem perder essas ações.
- O workspace tem alterações anteriores em muitos arquivos: não reverta nem reformate arquivos inteiros.

## 4. Mapa exceção para motivo (fallback do toque)
`toJoinBlock()` em `codigo/JoinBlockReason.kt`: `JoinBlockedException` vale como está; `UNAVAILABLE` e `DEADLINE_EXCEEDED` viram OFFLINE; `UNAUTHENTICATED` vira NOT_SIGNED_IN; qualquer outra falha do Firestore e qualquer exceção desconhecida viram PERMISSION_DENIED com `errorCode` (nome do código, nunca mensagem nem coordenadas). Registre sempre no Logcat (tag `CompetitionSync`/`OnlineCompetition`) o motivo e o código, sem dados pessoais.

## 5. Ações dos botões
| Ação | O que faz |
|---|---|
| GO_SIGN_IN | `viewModel.switchTab(AppScreen.Profile)` (já é o que MainActivity faz quando não há conta) |
| GO_PICK_STATE | Perfil com `openAccountDialog(AccountDialog.UfSheet)` e `awaitingCompetitionUf = true` (já existe em MainActivity, bloco `GoalSelection`) |
| GO_ROOMS_OWN_STATE | fecha o card e recarrega a lista do estado da conta |
| GO_NEXT_ROOMS | fecha o card e rola a lista até a primeira sala que entra |
| GO_RUN | abre a tela do treino ativo (use a navegação que a notificação do treino já usa) |
| GO_MY_ROOM | `openRoomById(presence.missionId)` (existe, ver ALTERACOES_ALARME_PRESENCA.md) |
| GO_MY_RACE | `go(CompetitionPage.RACE)` com a missão ativa |
| REFRESH, RETRY | repete a consulta/entrada uma vez; se falhar de novo, volta ao card |
| DISMISS | fecha |
O card só fecha quando o usuário decide. Depois de uma ação que muda de tela, ele fecha.

## 5b. Regras de negócio atuais (NÃO alteradas, confirmar com o dono do produto)
- Janela de entrada tardia: 5 minutos (`DEMO_LATE_JOIN_WINDOW_MS`). O texto do card usa a constante convertida em minutos, nunca o número fixo.
- Quem abandona não volta nunca àquela prova.
- Só uma sala por vez; só uma prova aberta por vez; treino livre em andamento também bloqueia.
- Salas são por UF; mudar a UF no perfil durante o dia é permitido? Hoje nada impede. Decidir se é brecha antes de lançar.
- `maxPlayers` hoje é `Int.MAX_VALUE`: ROOM_FULL existe no código mas não acontece. Manter o card pronto.
- OTHER_DEVICE nasce no início da prova (linha ~474 do repositório), não na entrada. Chame o mesmo sheet lá.

## 6. Critérios de aceite por motivo
| Código | Dado | Quando | Então |
|---|---|---|---|
| `NOT_SIGNED_IN` | sem sessão Firebase | abre a tela Corrida online | aviso "Entre para correr online" no topo; toque em qualquer sala abre o card; "Entrar na conta" leva ao Perfil |
| `STATE_MISSING` | conta sem UF | abre a tela ou toca numa sala | aviso "Defina seu estado"; "Escolher meu estado" abre Perfil já com a folha de UF (fluxo que já existe em MainActivity) |
| `OTHER_STATE` | sala de UF diferente da conta (convite ou link) | toca para entrar | card com as duas UFs; nada é gravado no Firestore |
| `WITHDRAWN` | players/{uid}.withdrawnAt existe | abre a lista | linha com selo vermelho "Você abandonou" e cadeado, sem esperar o toque; toque abre o card; o card mostra hora do abandono |
| `LATE_WINDOW` | agora - largada > janela (hoje 5 min) e usuário não está na sala | abre a lista ou toca | linha "Largou há N min" com cadeado; card mostra largada, limite e agora; janela vem da constante DEMO_LATE_JOIN_WINDOW_MS, nunca de texto fixo |
| `EMPTY_ROOM_EXPIRED` | horário passou e playerCount = 0 | abre a lista | linha "Sem corredores"; card explica que a prova não aconteceu |
| `RUN_IN_PROGRESS` | RunTrackingService.runState.isRunning e treino não é desta sala | abre a lista | aviso "Treino em andamento"; "Voltar ao treino" abre a tela do treino ativo |
| `IN_OTHER_ROOM` | RoomPresencePrefs com outra sala do mesmo uid e não expirada | abre a lista | aviso com a sala atual e minutos para a largada; "Ir para minha sala" usa openRoomById |
| `OTHER_RACE_OPEN` | CompetitionSync.activeMission() de outra sala e sem chegada confirmada | abre a lista | aviso "Prova de N km aberta"; "Voltar à minha prova" abre a corrida |
| `OTHER_DEVICE` | sessionId da prova diferente do deste aparelho | o app tenta iniciar a prova | card único com botão "Entendi"; não aparece na lista |
| `ROOM_FULL` | playerCount >= maxPlayers | abre a lista ou toca | linha "Lotada"; hoje maxPlayers é Int.MAX_VALUE, então só testável com valor menor em teste |
| `MISSION_INVALID` | sala sem startsAt válido ou distância inválida | toca | card com "Atualizar lista"; chama de novo o carregamento das salas |
| `OFFLINE` | sem rede, UNAVAILABLE ou DEADLINE_EXCEEDED | abre a lista ou toca | aviso "Sem conexão"; "Tentar de novo" refaz a tentativa; ao voltar a rede o aviso some sozinho |
| `PERMISSION_DENIED` | regra do Firestore recusou ou exceção desconhecida | toca para entrar | card com "Código" (nome do erro, sem coordenadas, sem texto técnico); "Tentar de novo" refaz uma vez |

## 7. Critérios gerais
1. Nenhuma tela mostra texto de exceção nem a palavra "Firebase". `grep -rn "onlineSyncError" ui/screens` não pode mais renderizar mensagem de exceção.
2. Selo e card concordam: para toda sala, `joinBlockFor` igual ao motivo que o servidor devolveria (teste com simulador de repositório).
3. Todo card tem um caminho de saída (fechar, voltar do sistema, toque fora). Nenhuma ação deixa o app em estado inconsistente (sala no Firestore sem presença local).
4. Fonte do sistema a 200%: título quebra, corpo rola, botões continuam visíveis e tocáveis.
5. TalkBack: o card anuncia o título e o motivo; cada linha da lista lê hora, corredores e status ("08:00, 4 corredores, você abandonou, bloqueada").
6. Rotação e processo morto: o card reaberto pelo motivo salvo (`rememberSaveable` com `reason.name`); o `JoinBlockArgs` é recalculado, não salvo.
7. Movimento reduzido respeitado.
8. Largura 360 sem corte nem sobreposição; 430 sem espaço morto estranho.
9. Medida de qualidade (sem dados pessoais): evento `join_blocked(reason)` para saber quais bloqueios mais atrapalham.

## 8. Testes mínimos
- JVM: `joinBlockFor` com uma tabela de 20+ casos (cada motivo, prioridades, exceção da própria sala, janela exatamente no limite de 5 min, relógio do servidor).
- JVM: `toJoinBlock()` para cada tipo de exceção.
- Robolectric/Compose: `JoinBlockedSheet` para os 14 motivos (testTag `join_block_<code>`), checa título, botão principal e que o secundário some quando for null (OTHER_DEVICE).
- Recurso: um teste que percorre `JoinBlockReason.values()` e garante que existem `join_block_<code>_title`, `_body` e `_primary` em strings.xml.
- Regressão: reentrar na própria sala dentro e fora da janela continua funcionando; entrar numa sala vazia continua criando a sala.
- Manual em aparelho: 2 contas, abandonar e tentar voltar; entrar na sala A e tentar a B; treino livre ativo e tentar entrar; modo avião; conta sem UF; relógio do aparelho adiantado (o servidor decide).

## 9. Ordem de trabalho (compilando entre cada etapa)
A. Colar `JoinBlockReason.kt` e `strings_join_block.xml`; testes de recurso. B. `joinBlockFor` + testes JVM. C. Trocar `error/check` por `JoinBlockedException` sem mexer em regra. D. Estado `joinBlock` no ViewModel. E. `JoinBlockedSheet` conforme `SPEC.md` e compare com `handoff/screens/`. F. `BlockNotice` e selos na lista. G. Ligar ações e navegação. H. Testes manuais.
