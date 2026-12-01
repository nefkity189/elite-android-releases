# Como usar (VS Code, qualquer IA)
1. Descompacte na raiz do projeto ELITE (pasta `ELITE-coach-saude`).
2. Abra `prototipo/viewer.html` no navegador para ver o fluxo (Perfil, Coach por voz, Saúde). Cada tela também está em `telas/*.png`.
3. Cole o prompt abaixo na IA.

## Prompt
Você vai implementar duas telas novas no app Android ELITE (Kotlin, Jetpack Compose, pacote com.elite.sch.app). Leia `ELITE-coach-saude/SPEC.md` (visual) e `ELITE-coach-saude/LOGICA_COACH.md` (lógica, etapas A a G) inteiros e olhe `telas/*.png`. Passo a passo, compilando entre eles:
1. Tema: use apenas as cores e componentes que já existem (`Color.kt`, `SettingsComponents.kt`: SettingsGroup, SwitchRow, NavRow, SegmentedControl). Crie só o que faltar (hero, onda, stepper, selos).
2. Navegação: adicione `AppScreen.CoachSettings` e `AppScreen.HealthSettings` em WorkspaceState.kt, os blocos em MainActivity.kt ao lado de `PlanAdjustments`, e os callbacks `onOpenCoach` e `onOpenHealth` no ProfileScreen. Em ProfileScreen, troque as chaves de voz pela linha "Coach por voz" e crie a seção "Saúde e sensores".
2b. Lógica: implemente as etapas A a E do `LOGICA_COACH.md` no `RunTrackingService` (preferências novas, voz e velocidade, `CoachPhrases.kt`, gatilhos com fila e limites de repetição).
3. CoachSettingsScreen.kt: UI conforme a seção 3, ligada às preferências que já existem (voiceEnabled, avisoDistanciaAtivo, avisoDistanciaMetros). Preferências novas (tópicos, velocidade, voz, ritmo-alvo) entram no mesmo armazenamento das atuais, com migração de Room se for coluna nova e suporte no BackupManager.
4. HealthSettingsScreen.kt: UI conforme a seção 4. Health Connect via `androidx.health.connect:connect-client`, pulseira via BLE, seguindo as etapas F e G do `LOGICA_COACH.md`. Se a lógica ainda não existir, entregue a UI com os estados e deixe a ligação atrás de uma interface (`HealthConnectGateway`, `HeartRateSensor`) com implementação falsa para testes.
5. Verifique: compile, rode os testes, tire screenshots dos 6 estados do SPEC e compare com `telas/`, corrigindo até ficar igual. Teste em largura 360 e fonte 130%.
Regras: não mude a lógica de voz existente, não peça permissão antes do toque do usuário, não crie cores novas, não use emojis. No final liste o que ficou diferente do protótipo.

## Limites honestos
O protótipo foi renderizado e conferido em HTML, mas o Kotlin não foi compilado nem testado em aparelho. Fontes: o protótipo usa Barlow Condensed e Inter (Google Fonts); no app use as que o ELITE já tem.
