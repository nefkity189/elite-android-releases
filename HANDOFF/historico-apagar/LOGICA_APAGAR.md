# Lógica de apagar corrida (para o programador)

Baseado no código lido (snapshot s22). Nada foi compilado. Confira nomes reais antes de aplicar.

## 1. Dados (um Room por modalidade)
Histórico lê de bancos separados (livre, plano_2_5k, plano_5k, plano_10k via `DatabaseProvider`). Apagar precisa saber a modalidade da corrida.
- Novo `WorkoutLogDao.deleteById(id: Long)` (hoje não existe delete por id).
- `RoutePointDao` já tem `DELETE ... WHERE workoutId = :workoutId`.
- Uma `@Transaction` por modalidade (`deleteRun(workoutId, logId)`):
  - Corrida livre: apagar route points, o log e o workout.
  - Treino de plano: apagar route points e o log e **voltar o workout ao estado planejado** (usar o que `resetWorkoutStatus(workoutId)` faz). DECISÃO DO DONO: alternativa é apagar também o treino do plano; recomendado voltar ao plano para não furar o calendário. A barra Desfazer mostra a nota "O treino voltou para o plano."
- Guardar um snapshot (log + pontos + estado do workout) em memória para o Desfazer.

## 2. ViewModel: apagar pendente + desfazer
```
pendingDeletes: StateFlow<Map<LogKey, PendingDelete>>  // LogKey = modalidade + id
requestDelete(key)   // some da lista já (filtra pendentes), mostra barra, agenda commit em 6 s
undo(key)            // remove do mapa, lista volta, cancela o job
commit(key)          // transação no Room + Health Connect (item 3), limpa o mapa
```
Commit também: ao ON_STOP da tela, ao pedir outro delete (confirma o anterior e mostra a nova barra), e `onCleared`.
Morte do processo antes do commit: a corrida continua existindo (falha segura, escolha consciente).
A lista = `logs.filter { it.key !in pendingDeletes }` antes do `sortedByDescending`.

## 3. Efeitos colaterais ao confirmar
- **Health Connect** (`HealthSyncWorker`): `clientRecordId` = `"elite-$modality-${log.id}-${log.finalizadoEm}-session"` e `-distance`; marcador `synced-$modality-${log.id}-${log.finalizadoEm}` em `health_settings`. No commit: `deleteRecords` por clientRecordId (melhor esforço, só se houver permissão de escrita; falha não bloqueia) e remover o marcador, para o worker não reenviar.
- **Estatísticas, mapa, recordes, tela de hoje/adaptive**: tudo deve derivar do Room (Flow). Revisar qualquer cache/derivado (totais semanais, melhor ritmo) e invalidar.
- **Backup/WorkspaceManager**: checar se há cópia do log fora do Room; se houver, remover.
- **Competição online**: corrida já enviada a prova/ranking NÃO é desfeita; o texto do dialog diz que não apaga o que foi compartilhado.
- Corrida em andamento nunca aparece no histórico (só finalizadas); não é apagável.

## 4. Gesto (Compose)
Componente único `SwipeToDeleteRow` usado em FreeRunHomeScreen e ProgressScreen. Esqueleto em `codigo/SwipeToDeleteRow.kt` (não compilado).
- `pointerInput` + `detectDragGesturesAfterLongPress`: onDragStart arma; onDrag soma em `Animatable<Float>` (snapTo); onDragEnd decide com limite 0,4·largura; onDragCancel volta.
- Dentro de `LazyColumn`: usar `Modifier.animateItem()` (ou `animateItemPlacement`) e `key = { it.id }`.
- Roteie o clique normal por fora do pointerInput de long press (o `clickable` do card permanece).
- Para a lista não rolar durante o arrasto armado, o detector de long press já consome os eventos após armar.

## 5. Critérios de aceite
1. Segurar e arrastar >40% para direita OU esquerda apaga; <40% volta.
2. Rolar a lista com o dedo (sem segurar) nunca arma nem apaga.
3. Fundo vermelho e lixeira seguem as fórmulas da SPEC; rótulo "Apagar" só após 40%.
4. Corrida some do histórico, contador e estatísticas imediatamente.
5. Desfazer em 6 s restaura posição, dados e (em plano) o estado do treino.
6. Após 6 s, ao sair da tela ou ao apagar outra: remoção definitiva, inclusive route points; Health Connect tentado.
7. Funciona nas 4 modalidades e nas duas telas.
8. TalkBack: ação "Apagar corrida" abre o dialog; sem o gesto é possível apagar.
9. Reduced motion: sem escala/spring/pop.
10. Última corrida apagada: estado vazio "Sua primeira corrida aparece aqui...".

## 6. Testes sugeridos
- DAO: `deleteRun` livre remove log+workout+pontos; plano reseta o workout e mantém o plano.
- ViewModel: request→undo restaura; request→6 s comete; dois requests seguidos cometem o primeiro.
- UI (compose test): `performTouchInput { longClick(); swipeRight() }` apaga; `swipeRight` sem long click não apaga.
- Reapagar o mesmo id é no-op (idempotente).
