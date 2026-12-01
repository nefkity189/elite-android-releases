# SPEC visual: Entrada na corrida online (avisos, selos e card "Não foi possível entrar")

Alvo: Poco X7, 393x851 dp. Faixa de largura 360 a 430. Tema escuro do ELITE, só os tokens que já existem em Color.kt. Textos em pt-BR, sem emoji, sem caixa alta.
Fonte da verdade visual: `handoff/proto.html` e `handoff/screens/*.png`. Medidas em dp: `handoff/spec/*.md`. Textos e códigos: `TABELA_MOTIVOS.md` e `codigo/strings_join_block.xml`.

## 1. Ideia em uma frase
Quando o usuário não pode entrar numa sala, o app explica o motivo, o que isso significa e o que fazer agora, em um único card claro. Nenhum texto técnico, nenhum beco sem saída.

## 2. Três camadas (não misturar)
| Camada | Quando | Componente |
|---|---|---|
| Aviso no topo da lista | o impedimento vale para qualquer sala (login, UF, treino ativo, outra sala, outra prova, sem conexão, servidor recusou) | `BlockNotice` |
| Selo na linha | o impedimento é só desta sala (abandonou, entrada fechada, sem corredores, lotada, indisponível) | chip + cadeado em `MissionRow` |
| Card (bottom sheet) | ao tocar numa sala bloqueada ou ao falhar uma entrada | `JoinBlockedSheet` |
Regra: o selo e o aviso são calculados antes do toque (pré-checagem local). O card é aberto no toque e também quando o servidor recusar (a exceção é a verdade final).

## 3. Tons (4)
| Tom | Significado para o usuário | Cor do ícone e do círculo | Motivos |
|---|---|---|---|
| go | você resolve agora em um toque | `Olive` sobre `OliveSoft` | NOT_SIGNED_IN, STATE_MISSING |
| wait | você precisa fazer outra coisa antes, ou tentar de novo | `Amber` sobre `AmberSoft` | RUN_IN_PROGRESS, IN_OTHER_ROOM, OTHER_RACE_OPEN, OTHER_DEVICE, MISSION_INVALID, OFFLINE, PERMISSION_DENIED |
| closed | esta sala fechou, escolha outra | `TextMuted` sobre `CardElevated` | OTHER_STATE, LATE_WINDOW, EMPTY_ROOM_EXPIRED, ROOM_FULL |
| denied | regra do jogo contra o usuário (decisão dele) | `Red` claro sobre `RedSoft` | WITHDRAWN (único) |
Vermelho só existe para WITHDRAWN. Falha de rede ou servidor nunca é vermelha.

## 4. Tokens (mesmos nomes do protótipo; mapear para Color.kt)
bg 0A0B09, surface 10120D (sheet), card 161911, card-elevated 1D2116, line rgba(236,232,218,.10), line-strong rgba(236,232,218,.18), text ECE8DA, muted 8F9384, dim 5E6255, olive A3B565, on-olive 0E1306, amber E0A93A, red-text F0837E, scrim rgba(0,0,0,.62).
Raios: card 16, sheet 24 (só cantos de cima), botões 28 (56 de altura), chips 14. Fontes: Barlow Condensed (títulos e hora), Inter (resto), as mesmas que o app já usa (`EliteDisplayFont`).

## 5. Componentes
### 5.1 JoinBlockedSheet (bottom sheet)
- Scrim 62%. Toque fora fecha. Botão voltar do sistema fecha. Altura pelo conteúdo, máximo 720; acima disso, corpo rola e os botões ficam fixos.
- Alça 36x4 dp, 8 dp do topo. Botão fechar 48x48 no canto superior direito (absoluto, não ocupa linha).
- Corpo: padding 24 em cima, 20 nas laterais, tudo centralizado, espaçamento 12.
  - Ícone: círculo 64, ícone 30, traço 2 arredondado (24x24 do protótipo).
  - Título: Barlow Condensed 28/32 semibold, máximo 340 dp de largura, pode quebrar em 2 linhas.
  - Motivo: Inter 15/22, `muted`, máximo 340.
  - Fatos (opcional): card `card`, borda 1, raio 16, linhas de 48 dp mínimo; rótulo 13/18 `muted` à esquerda, valor 15/20 medium à direita, números tabulares.
- Ações: coluna com 8 de espaço, padding 12/16/16. Principal: 56 dp, `Olive`, texto `on-olive` 16 semibold. Secundária: texto 15 `muted`, 48 dp, sem fundo. OTHER_DEVICE tem só a principal.
- Acessibilidade: o diálogo anuncia o título; o foco inicial vai para o título (não para um botão); todos os alvos têm 48 dp ou mais; o ícone é decorativo (`contentDescription = null`).

### 5.2 BlockNotice (aviso no topo da lista)
Botão inteiro (toque abre o card), altura mínima 72, padding 12/8/12/16, raio 16, fundo e borda do tom. Círculo de 40 com ícone 22, título 15/20 semibold (uma linha), descrição 13/18 `muted` (uma linha; máximo uns 38 caracteres), chevron em área 48. Só um aviso por vez; ordem de prioridade: OFFLINE, NOT_SIGNED_IN, STATE_MISSING, RUN_IN_PROGRESS, OTHER_RACE_OPEN, IN_OTHER_ROOM. PERMISSION_DENIED nunca vira aviso, só aparece no card depois de uma tentativa.

### 5.3 MissionRow
Altura mínima 84, padding 14/8/14/16. Hora em Barlow 30/34 (largura 68), à direita da hora: linha 1 "N corredores" 15/20 medium; linha 2 chip. À direita um ícone de 20 em área 40x48: chevron se entra, cadeado se bloqueada. Linha bloqueada: hora e texto em `muted` (continua tocável: abre o card). Chip: altura 28, raio 14, 13/18 semibold. Chips: ok (Olive sobre OliveSoft) "Faltam N min"; closed (muted) "Sem corredores", "Largou há N min", "Lotada", "Indisponível"; red "Você abandonou".

## 6. Animações (só em resposta ao toque, nada em repouso)
| Elemento | Gatilho | De para | Duração | Curva |
|---|---|---|---|---|
| Scrim | abrir | alfa 0 para 1 | 200 ms | ease-out |
| Sheet | abrir | translateY 40 dp e alfa 0 para posição final | 300 ms | cubic-bezier(.2,.8,.2,1) (em Compose: `tween(300, easing = CubicBezierEasing(.2f,.8f,.2f,1f))`) |
| Ícone do card | abrir, atraso 120 ms | escala .6 e alfa 0 para 1 | 360 ms | cubic-bezier(.2,.9,.3,1.3) (leve overshoot) |
| Botão principal | pressionar | escala 1 para .98 | 90 ms | ease-out |
Fechar: inverso do sheet em 200 ms. Movimento reduzido (`rememberReducedMotion()`): sem deslocamento nem escala, só fade de 120 ms.
A classe `html.still` do protótipo existe só para as capturas; não implementar.

## 7. Estados renderizados (conferidos a olho)
`entrada-online.png` (lista), `entrada-online--aviso-*.png` (6 avisos), `entrada-online--motivo-*.png` (14 cards), `entrada-online--reduced-motion.png`. Dados do protótipo são ilustrativos (horários, nomes de estado, "1,8 km").

## 8. Aproximações conhecidas
- Fontes do protótipo caíram em fallback na renderização (sem rede); a largura real do texto muda um pouco. Quebra de linha dos títulos pode diferir: o layout aguenta 2 linhas.
- Scrim e sheet em Compose: use `ModalBottomSheet` do Material 3 com `containerColor = Surface`, `scrimColor` do token e `shape` com cantos de cima 24. A alça e o botão fechar são do conteúdo (esconda `dragHandle` padrão ou use a dele com a cor `line-strong`).
- Sem blur, sem sombra, sem gradiente.

## 8b. Escopo do protótipo
O protótipo mostra só a lista de missões e o card. A tela real também tem ranking, conquistas, compartilhar e assistir: mantenha todas. O visual dos avisos, selos e do card deve ser seguido; a moldura da tela real prevalece.

## 9. Não fazer
Não mostrar mensagem de exceção. Não usar a palavra "Firebase" na tela. Não usar vermelho fora de WITHDRAWN. Não criar cores. Não animar nada em repouso. Não fechar o card sozinho. Não bloquear o botão voltar. Não tirar a rolagem da lista (o erro da tela inicial anterior).
