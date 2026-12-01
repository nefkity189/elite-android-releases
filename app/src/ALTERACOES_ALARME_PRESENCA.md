# Alterações: presença em segundo plano + alarme de largada (26/11/2026)

Estado: código escrito a partir do `src.zip` enviado. **Não foi compilado nem testado em aparelho** (a máquina onde foi gerado não tem Kotlin/Gradle).
Compile com `./gradlew.bat :app:assembleDebug` e rode `:app:testDebugUnitTest` antes de instalar. Se aparecer erro de compilação, cole a saída no Claude Code.

## Arquivos novos (`main/java/com/elite/sch/app/`)
- `data/competition/RoomPresencePrefs.kt`: constantes (`PRESENCE_WINDOW_MS = 90_000`, heartbeat 15 s, alarme 60 s, serviço T-10 min / T+5 min) e a sala ativa salva em SharedPreferences.
- `data/competition/LargadaAlarmScheduler.kt`: agenda o alarme de 1 min antes (`setAlarmClock`) e a tentativa de iniciar a presença (T-10 min). Horário calculado pelo relógio do servidor.
- `data/competition/LargadaBeeper.kt`: 3 bips de 250 ms (880 Hz, canal de alarme) + vibração sincronizada.
- `data/competition/LargadaNotifications.kt`: canais `presenca_sala` (discreto) e `largada_alarme` (alta importância).
- `data/competition/RoomPresenceCoordinator.kt`: liga prefs, alarme e serviço; pedido de abrir a sala pela notificação.
- `service/RoomPresenceService.kt`: serviço em primeiro plano (`specialUse`) que grava `readyAt` a cada 15 s, com wake lock parcial.
- `receiver/LargadaAlarmReceiver.kt`: toca o alarme 1 min antes e sobe o serviço de presença.

## Arquivos alterados
- `AndroidManifest.xml`: declara o serviço e o receiver (nenhuma permissão nova).
- `receiver/BootReceiver.kt`: reagenda alarme e presença após reiniciar o celular.
- `MainActivity.kt`: `onStart` restaura a sala; `onNewIntent`/`onCreate` recebem o toque na notificação; abre a competição.
- `ui/competition/CompetitionDemoState.kt`: janela de presença 90 s; liga/desliga o coordenador ao entrar, sair, abandonar e largar; `openRoomById`.
- `ui/screens/competition/CompetitionFlowScreen.kt`: heartbeat registra a sala e cede ao serviço; gravação imediata ao voltar ao app; restaura a sala vazia após o sistema encerrar o app; linha "Alarme 1 min antes da largada: ativo".
- `data/competition/OnlineCompetitionRepository.kt`: janela de presença 90 s.

## Teste novo
- `test/.../data/competition/LargadaAlarmSchedulerTest.kt` (cálculo do horário, bips, janela de presença).

## Regras do Firestore
Publicar `firestore.rules.md` (arquivo separado) pelo console ANTES de instalar este APK. Só muda `startClaim()`: 45 s vira 90 s.

## Teste físico (Poco X7 + 2º celular, duas contas, missão para daqui a ~6 min)
- [ ] Entrar na sala, bloquear a tela e guardar no bolso por 3 min: no console do Firestore, `readyAt` do jogador atualiza a cada ~15 s.
- [ ] Abrir outro app (vídeo tocando) por 3 min: mesmo resultado.
- [ ] Em T-60 s, com tela apagada: 3 bips + vibração; notificação "Largada em 1 minuto"; tocar nela abre a sala.
- [ ] Mídia no mudo e celular em silencioso: vibra; o bip segue o volume de alarme.
- [ ] Remover o app dos recentes depois de entrar na sala: anotar se o alarme ainda toca (limite do Android/HyperOS).
- [ ] Reiniciar o celular com a sala ativa: alarme reagendado.
- [ ] Sair da sala antes de T-60 s: sem alarme. Entrar com menos de 60 s para a largada: sem alarme.
- [ ] Os dois largam em T sem "Aguarde dois corredores presentes".

## Recomendado no Poco X7
Configurações do app Elite → economia de bateria "Sem restrições" e permitir autoinício. O nome dos menus varia por versão do HyperOS.
