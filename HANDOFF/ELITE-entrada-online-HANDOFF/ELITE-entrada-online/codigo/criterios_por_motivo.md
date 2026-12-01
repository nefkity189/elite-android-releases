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
