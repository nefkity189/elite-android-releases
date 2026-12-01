# Como usar (VS Code, qualquer IA)
1. Descompacte na raiz do projeto ELITE (pasta `ELITE-entrada-online`).
2. Abra `prototipo/viewer.html` no navegador: escolha o motivo e veja o card. Cada estado também está em `handoff/screens/*.png`.
3. Cole o prompt abaixo na IA.

## Prompt
Você vai implementar no app Android ELITE (Kotlin, Jetpack Compose, pacote com.elite.sch.app) os avisos de impedimento da corrida online: aviso no topo da lista, selos nas linhas e o card "Não foi possível entrar". Leia inteiros `ELITE-entrada-online/SPEC.md` (visual), `LOGICA_ENTRADA.md` (lógica, critérios e testes) e `TABELA_MOTIVOS.md`, e olhe `handoff/screens/*.png`. Passo a passo, compilando e rodando os testes entre cada etapa (ordem da seção 9 de LOGICA_ENTRADA.md):
1. Copie `codigo/JoinBlockReason.kt` para `ui/competition/` e os textos de `codigo/strings_join_block.xml` para `res/values/strings.xml` (ajuste ao que já existir).
2. Crie `joinBlockFor` (função pura) com testes de unidade.
3. Em `OnlineCompetitionRepository.joinMission` e `CompetitionDemoState.joinMission`, troque `error(...)`/`check(...)` por `JoinBlockedException`, SEM mudar nenhuma regra (janela de 5 min, desistência definitiva, uma sala por vez, UF).
4. Guarde `joinBlock` no estado e mostre `JoinBlockedSheet` em `CompetitionFlowScreen`, no lugar da linha vermelha "Falha na sincronização com o Firebase".
5. Aviso no topo e selos na `MissionRow` conforme `SPEC.md`. Use `ModalBottomSheet` do Material 3 e só as cores de `Color.kt`.
6. Ligue as ações da seção 5 de LOGICA_ENTRADA.md às navegações que já existem.
7. Verifique: build, testes, screenshot de cada um dos 14 cards e 6 avisos e compare com `handoff/screens/`; teste largura 360, fonte 200% e TalkBack. Corrija até ficar igual.
Regras: não mude regra de negócio nem Firestore rules; não mostre texto de exceção; não crie cores; vermelho só em WITHDRAWN; não use emoji; não remova a rolagem de nenhuma tela. No final liste o que ficou diferente do protótipo e o que não foi possível testar.

## Limites honestos
Protótipo renderizado e conferido em HTML; o Kotlin não foi compilado nem testado em aparelho. As fontes do protótipo (Barlow Condensed, Inter) caíram em fallback na renderização; no app use as que o ELITE já tem.
