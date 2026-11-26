# HANDOFF - Modal "Detalhe do treino" (tela Plano)  (v1)

Arquivo principal: `app/src/main/java/com/elite/sch/app/ui/screens/plan/WorkoutRow.kt` (`WorkoutDetailsDialog`), aberta de `FullPlanScreen.kt` linha ~283.

## 1. Objetivo
Diálogo que abre ao tocar num treino do Plano: mostra o treino (título, data, duração total), a lista de passos e as ações **Pular / Concluir** (ou **Desfazer** se já resolvido) e **Fechar**.

**O que estava errado no print (localizado no código):**
1. **Só 3 de 18 passos visíveis.** `WorkoutDetailsDialog` usa `LazyColumn` de altura fixa 280dp. O treino "Leve Alternado" (Semana 1, 3º treino) tem 18 passos (aquecimento, 8x corra 1 min + caminhe 1 min, desaquecimento); o resto fica escondido sem nenhum sinal de rolagem.
2. **Texto quase invisível nos passos.** `StepItemView` usa `EliteOnSurfaceVariant` (= `LineStrong`, uma cor de borda com 18% de alpha) como cor de texto/ícone do passo "Caminhe" (contraste 1,7:1) e `EliteOnPrimaryContainer` (= `OnOlive`, quase preto) sobre `OliveSoft` no passo "Corra" (1,4:1). Por isso as linhas parecem "apagar" de cima para baixo.
3. **Botão Concluir ilegível.** `EliteButton` Primary pinta o texto com `EliteTextPrimary` (osso `#ECE8DA`) sobre o oliva `#A3B565`: contraste **1,8:1**. Correto: `OnOlive` (`#0E1306`), 8,4:1.
4. **Informação duplicada e contraditória.** O título "Semana 1 • Leve Alternado 15 min" e a linha "Leve Alternado 15 min" repetem o mesmo texto, e o "15 min" contradiz os "26 min" reais (5 aquecimento + 16 + 5 desaquecimento). O título agora perde o sufixo de duração e a duração real aparece só na linha de metadados.
5. **Duração repetida dentro de cada passo** ("Aquecimento: ... (5 min)" + selo "5 min"; "Corra (leve) 1 min" + selo "1 min"). Agora o texto do passo não repete o tempo que o selo já mostra.
6. **Botões soltos.** Pular/Concluir ficavam alinhados à direita com largura do texto; agora são duas colunas iguais. "Fechar" continua como botão de texto.

Passos repetidos (corra/caminhe iguais, 2 ou mais vezes) agora são **agrupados em uma linha** ("8 séries"), o que resolve o problema 1 para a imensa maioria dos treinos sem rolagem. Para treinos que não agrupam, a lista rola de verdade, com degradê no rodapé como sinal.

## 2. Dispositivo
Poco X7, 393 x 851 dp, tema escuro Elite (oliva), Jetpack Compose. Fontes: Barlow Condensed (títulos), Inter (texto). O diálogo é centralizado na tela; altura máxima = 86% da altura (732dp em 851dp).

## 3. Tokens
Paleta **Elite** do projeto (`ui/theme/Color.kt`), não a Runna padrão da skill.

| Variável CSS | Valor | Nome Kotlin |
|---|---|---|
| --bg | #0A0B09 | `Background` |
| --card | #161911 | `Card` (fundo das linhas de passo) |
| --elevated | #1D2116 | `CardElevated` (= `EliteCardBottom`, fundo do diálogo) |
| --line-strong | rgba(236,232,218,.18) | `LineStrong` (borda 1px do diálogo e das linhas) |
| --text | #ECE8DA | `Text` |
| --muted | #8F9384 | `TextMuted` |
| --olive | #A3B565 | `Olive` |
| --olive-soft | rgba(163,181,101,.14) | `OliveSoft` |
| --on-olive | #0E1306 | `OnOlive` |
| --brass | #C9A24B | `Brass` |
| --brass-soft | rgba(201,162,75,.14) | `Brass.copy(alpha = 0.14f)` (já usado em `SecondaryContainerDark`) |
| --step-rest | #4A4E40 | `StepRest` (ponto "caminhe") |
| --scrim | rgba(0,0,0,.62) | `Color.Black.copy(alpha = 0.62f)` (scrim do Dialog) |
| --press-dark | rgba(0,0,0,.08) | já existe dentro de `EliteButton` |
| --fade-end | rgba(29,33,22,0) | `CardElevated.copy(alpha = 0f)` |

Tipografia: título do diálogo Barlow Condensed 600 22/26 (**novo**; hoje `titleLarge` 20/23); metadados Inter 13/18; título de passo Inter 14/20 600; subtítulo de passo Inter 12,5/18 400 (`titleSmall`); selo Inter 11/16 700; botões Inter 16/22 600 (`titleMedium`).

## 4. Mapa de componentes
| data-id | Composable | Arquivo | Novo? |
|---|---|---|---|
| `screen` | (tela Plano por baixo) | `ui/screens/FullPlanScreen.kt` | não |
| `plan.backdrop` | só contexto, não implementar | - | - |
| `modal.scrim` | `Dialog` (scrim da janela) | `ui/screens/plan/WorkoutRow.kt` | não |
| `modal.card` | `WorkoutDetailsDialog` (layout próprio, sem `EliteDialog`) | `ui/screens/plan/WorkoutRow.kt` | reescrito |
| `modal.header` / `.title` / `.meta` / `.summary` | cabeçalho dentro de `WorkoutDetailsDialog` | `WorkoutRow.kt` | reescrito |
| `modal.list` / `modal.list.long` | `Column` + `verticalScroll` | `WorkoutRow.kt` | novo (troca o `LazyColumn` 280dp) |
| `modal.list.fade` | degradê de rolagem | `WorkoutRow.kt` | novo |
| `modal.step.N` | `StepItemView(display: StepDisplay)` | `ui/components/CommonComponents.kt` | reescrito (mesmo nome, nova assinatura) |
| `modal.step.2` | mesma `StepItemView`, variante grupo (2 linhas) | `CommonComponents.kt` | novo |
| (lógica) | `groupSteps(steps): List<StepDisplay>` | `ui/screens/plan/StepGrouping.kt` | novo arquivo |
| `modal.actions.skip` | `EliteButton(Secondary)` | `ui/components/EliteControls.kt` | não |
| `modal.actions.complete` | `EliteButton(Primary)` | `EliteControls.kt` | muda cor do texto (ver Mudanças 1) |
| `modal.actions.undo` | `EliteButton(Secondary)` | `EliteControls.kt` | não |
| `modal.actions.close` | `EliteButton(Text)` | `EliteControls.kt` | não |

`StepItemView` só é usado em `WorkoutRow.kt` (conferido com grep). `TodayScreen.kt` importa o nome mas não o chama; pode manter o import ou remover.

## 5. Regras de layout
Medidas em dp, vindas do render do `screen.html` (estado `padrao`).

- Diálogo: x=24, largura **345** (`fillMaxWidth` com padding horizontal 24 e `widthIn(max = 360)`), centralizado na vertical; padding interno **20** nos 4 lados; raio 20 (`EliteShape.lg`); fundo `CardElevated`; borda 1 `LineStrong`. Altura no estado padrão: **496** (y=177,5 a 673,5).
- Cabeçalho (altura 48): título 1 linha, máx. 2 com reticências; abaixo, margem 4, linha `data • duração` (a duração em `Text` 600, o resto `TextMuted`). Linha `modal.header.summary` só aparece quando `resumoEtapa` não estiver em branco **e** não estiver contida no título (sem diferenciar maiúsculas); margem 2, Inter 13/18 muted.
- Título exibido = `titulo` sem o sufixo `\s+\d+\s*min$` (regex `Regex("""\s+\d+\s*min$""")`). O dado em banco não muda.
- Lista: margem superior 16, gap 8 entre linhas. Altura da lista é a do conteúdo (**260** no padrão) até o limite do diálogo; passando disso rola.
- Linha de passo: padding 12, raio 16, fundo `Card`, borda 1 `LineStrong`; ícone em círculo **44**; gap 12; texto `weight(1f)`; selo à direita (padding 8x2, raio 8). Alturas medidas: aquecimento 82 (subtítulo quebra em 2 linhas), grupo 80, desaquecimento 82; linha só com título = 68.
- Ações: margem superior 20; duas colunas iguais com gap 12 (146,5 cada), altura **54** (o `EliteButton` já dá 54: texto 22 + padding vertical 16x2), raio pílula. Concluído/pulado/pausado: um único `Desfazer` de largura total no lugar das duas. Abaixo, `Fechar` (botão de texto, largura total, altura 54, margem superior 4).
- **Elástico:** a lista é o único elemento elástico (`weight(1f, fill = false)` dentro de uma `Column` com `heightIn(max = screenHeightDp * 0.86)`). Aqui `fill = false` é proposital: o diálogo deve encolher ao conteúdo (diferente da tela de corrida, onde `fill = false` quebrou).
- Altura máxima do diálogo 732 (86% de 851). Com cabeçalho de 1 linha a lista pode ter até **496** antes de rolar.
- Telas baixas (< 760dp): nada é escondido; só a lista rola antes (86% da altura da tela).
- **Rolagem:** sim, só na lista, com `verticalScroll(rememberScrollState())`; barra de rolagem oculta; degradê `modal.list.fade` (28dp, de transparente até `CardElevated`) visível só quando `scrollState.canScrollForward`.
- Toque fora do diálogo ou botão voltar fecha (`onDismissRequest = onDismiss`), como hoje.

### Regra de agrupamento (`groupSteps`)
Entrada: `List<WorkoutStep>`. Saída: `List<StepDisplay>` (ver estrutura abaixo).
1. `WARMUP` e `COOLDOWN` ficam sempre como linhas individuais.
2. Procure sequências maximais `RUN, WALK, RUN, WALK, ...` onde todos os RUN têm a mesma `instruction`, `durationSeconds` e `distanceMeters`, e todos os WALK idem. Se houver **2 ou mais pares**, vira **uma linha de grupo**; caso contrário os passos ficam individuais.
3. Linha de grupo: título `"{n} séries"`; duas sublinhas, cada uma com ponto 6dp (`Olive` para corra, `StepRest` para caminhe) + `instruction` do RUN e do WALK (texto original, ex. "Corra (leve) 1 min"); selo = soma de `durationSeconds` dos passos do grupo.
4. Linha individual:
   - `WARMUP`/`COOLDOWN`: título "Aquecimento" / "Desaquecimento"; subtítulo = `instruction` sem o prefixo "Aquecimento: "/"Desaquecimento: " e sem o sufixo ` (N min)`, com a 1ª letra maiúscula ("Caminhada em ritmo confortável"). Se não casar com o padrão, título = tipo e subtítulo = `instruction` inteira.
   - `RUN`/`WALK`: título = `instruction` inteira, **sem subtítulo** (não inventar texto).
   - Selo = `durationFormatted` (para passos por distância é a duração estimada, como hoje).
5. Mantenha `testTag("step_item_$index")` na linha (índice na lista exibida).

```kotlin
sealed interface StepDisplay { val badge: String }
data class SingleStep(val step: WorkoutStep, val title: String, val subtitle: String?, override val badge: String) : StepDisplay
data class StepGroup(val repetitions: Int, val runLine: String, val walkLine: String, override val badge: String) : StepDisplay
```

## 6. Estados
| Estado | Como disparar (states.json) | O que muda |
|---|---|---|
| padrao | `padrao` (`WorkoutEntity.STATUS_PLANEJADO`) | Treino 26 min com 3 linhas, Pular + Concluir + Fechar |
| entrada | `entrada` (`__replay()`, quadros 0/100/200/300 ms) | Scrim e card aparecendo (ver Motion) |
| pular_pressionado | `pular_pressionado` | Escala 0,97 no botão |
| concluir_pressionado | `concluir_pressionado` | Escala 0,97 e escurece 8% |
| fechar_pressionado | `fechar_pressionado` | Escala 0,97 |
| concluido | `concluido` (status concluído, pulado ou pausado) | Pular/Concluir somem; aparece `Desfazer` largura total |
| lista_longa | `lista_longa` (treino sem repetição agrupável, 9 passos) | Card na altura máxima 732, lista rola, degradê no rodapé |
| com_resumo | `com_resumo` | Linha extra `resumoEtapa` abaixo dos metadados (+20dp de altura) |

Vazio/erro: não se aplicam (o treino sempre tem ao menos aquecimento e desaquecimento). Se `passosJson` vier vazio ou inválido, mostre só o cabeçalho e as ações (sem lista).

## 7. Motion
| data-id | Gatilho | Propriedade | De -> Para | Duração | Atraso | Easing | Loop | Reduzir animação |
|---|---|---|---|---|---|---|---|---|
| `modal.scrim` (@keyframes `modal-scrim-in`) | abrir | alpha do scrim | 0 -> 1 | 200ms (`EliteMotion.DialogEnter`) | 0 | cubic-bezier(.4,0,.2,1) (`FastOutSlowInEasing`) | não | sem animação |
| `modal.card` (@keyframes `modal-card-in`) | abrir | alpha e escala | alpha 0 -> 1, escala .96 -> 1 | 200ms | 0 | cubic-bezier(.4,0,.2,1) | não | sem animação |
| `modal.card` (saída) | fechar | alpha e escala | 1 -> 0, 1 -> .96 | 150ms (`EliteMotion.DialogExit`) | 0 | cubic-bezier(.4,0,.2,1) | não | sem animação |
| `modal.actions.skip`, `.complete`, `.undo`, `.close` | toque (pressionado) | escala | 1 -> .97 | 100ms (`EliteMotion.ScalePressDuration`) | 0 | cubic-bezier(.4,0,.2,1) | não | sem animação |
| `modal.actions.complete` | toque (pressionado) | camada escura | 0 -> 8% preto | instantâneo | 0 | - | não | igual |

Hoje o `Dialog` usa a animação padrão da janela. Para ter o card com escala, dentro do `Dialog` use `AnimatedVisibility(visibleState = remember { MutableTransitionState(false).apply { targetState = true } }, enter = fadeIn(tween(200)) + scaleIn(initialScale = 0.96f, animationSpec = tween(200)), exit = fadeOut(tween(150)) + scaleOut(targetScale = 0.96f, animationSpec = tween(150)))` e `DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)`. Para sair animado, ligue o `onDismiss` ao fim da saída (ou aceite saída instantânea e registre como desvio). Com `rememberReducedMotion()` verdadeiro, pule as animações (`snap()`).
Os botões já fazem a escala e o escurecimento em `EliteButton`; não precisa de código novo.

## 8. Assets
Fontes (res/font, nomes que já existem no projeto): `barlow_condensed_medium.ttf`, `barlow_condensed_semibold.ttf`, `barlow_condensed_bold.ttf`, `inter_regular.otf`, `inter_medium.otf`, `inter_semibold.otf`, `inter_bold.otf`. Tudo já referenciado em `theme/Type.kt` (`EliteDisplayFont`, `EliteBodyFont`). Nenhuma fonte nova.
Ícones (Material, `material-icons-extended`, já em uso): `Icons.Default.DirectionsWalk` (aquecimento e caminhe), `Icons.Default.DirectionsRun` (corra e grupo), `Icons.Default.SelfImprovement` (desaquecimento). O SVG do HTML é só referência visual; use os `ImageVector`s. Ícone 22dp, tinta conforme a tabela Mudanças 2. Sem imagens.

## 9. Mudanças
Em ordem. Arquivos sob `app/src/main/java/com/elite/sch/app/`.

| Arquivo / Componente | Hoje | Alvo | Observação |
|---|---|---|---|
| 1. `ui/components/EliteControls.kt` > `EliteButton` | `contentColor` de `Primary` = `EliteTextPrimary` (osso) sobre oliva, contraste 1,8:1 | `Primary` -> `EliteOnPrimary` (= `OnOlive`, 8,4:1) | Afeta os 6 usos de `EliteButtonVariant.Primary` fora de `EliteControls.kt`; todos têm fundo oliva sólido (`BrandButtonGradient = SolidColor(Olive)`), então o ajuste vale para todos. Confira visualmente cada um; `Action` (vermelho) e `Destructive` não mudam. |
| 2. `ui/components/CommonComponents.kt` > `StepItemView` | Recebe `WorkoutStep`; cores `EliteSecondaryContainer`/`EliteOnSecondaryContainer`, `ElitePrimaryContainer`/`EliteOnPrimaryContainer`, `EliteSurfaceVariant`/`EliteOnSurfaceVariant` (esta última é a cor de borda `LineStrong`: ilegível) | Recebe `StepDisplay`. Cores por tipo: aquecimento/desaquecimento: ícone e selo `Brass` sobre `Brass 14%`; corra/grupo: `Olive` sobre `OliveSoft`; caminhe: ícone e selo `TextMuted`, círculo `Card` com borda 1 `LineStrong`, selo sobre `CardElevated` | **Nunca** use `EliteOnSurfaceVariant`, `EliteOnPrimaryContainer` ou `LineStrong` como cor de texto/ícone. Contrastes alvo: >= 4,5:1 (medidos: oliva em oliva-soft 6,1; latão em latão-soft 5,9; muted em card 5,7). Linha: raio 16, padding 12, gap 12, `Card` + borda 1 `LineStrong`; título Inter 14/20 600 `Text`; subtítulo 12,5/18 `TextMuted`; selo 11/16 700, padding 8x2, raio 8. |
| 3. `ui/screens/plan/StepGrouping.kt` (novo) | não existe | `StepDisplay`, `SingleStep`, `StepGroup`, `fun groupSteps(steps: List<WorkoutStep>): List<StepDisplay>` conforme a regra da seção 5 | Função pura; adicionar teste unitário em `src/test/.../ui/screens/plan/StepGroupingTest.kt`: (a) 8x(corra 1/caminhe 1) com aquecimento e desaquecimento -> 3 itens, selo do grupo 16 min; (b) 1 só par -> não agrupa; (c) corra 5/caminhe 1 repetido 3x com último corra sozinho -> grupo de 3 pares + corra solto; (d) `instruction` fora do padrão -> fallback. |
| 4. `ui/screens/plan/WorkoutRow.kt` > `WorkoutDetailsDialog` | Usa `EliteDialog` (`Column` com `Fechar` como 1º botão), `LazyColumn` fixo `height(280.dp)`, mostra `resumoEtapa` sempre, botões `EliteButton` alinhados ao fim | `Dialog(properties = DialogProperties(usePlatformDefaultWidth = false))` com card próprio: largura 345 (padding horizontal 24, `widthIn(max=360)`), `heightIn(max = screenHeightDp * 0.86)`, padding 20, raio 20, `CardElevated`, borda 1 `LineStrong`. Conteúdo: cabeçalho, lista (`weight(1f, fill = false)` + `verticalScroll`), degradê, linha de ações (2 colunas `weight(1f)`, gap 12) ou `Desfazer` largura total, `Fechar` | Manter a assinatura pública (`workout`, `onMarkCompleted`, `onMarkSkipped`, `onResetStatus`, `onDismiss`) e a lógica: ao tocar Pular/Concluir/Desfazer chamar `onDismiss()` e depois a ação, como hoje. **Não** alterar `EliteDialog` (usado por outras telas). |
| 5. `WorkoutRow.kt` cabeçalho | `title = workout.titulo`; subtítulo `"$dateLabel • N min"`; depois `resumoEtapa` | Título = `titulo` sem o sufixo `\s+\d+\s*min$`; linha de metadados com data por extenso (já capitalizada) + " • " + `"${duracaoMinutos} min"` em `Text` 600; `resumoEtapa` só se não estiver em branco e não estiver contida no título | Valores de exemplo: "Semana 1 • Leve Alternado" e "Sexta-feira, 27 de novembro • 26 min" |
| 6. `WorkoutRow.kt` motion | animação padrão da janela | Tabela Motion (card 200ms entra / 150ms sai; escala .96 -> 1) | Respeitar `rememberReducedMotion()` |
| 7. `src/test/.../ui/screens/FullPlanScreenTest.kt` | Procura `onNodeWithText("Fechar")`, `"Desfazer"` | Continua igual: o texto "Fechar" e "Desfazer" permanecem como texto visível | Rodar o teste; se algum teste buscar `step_item_N` por passo, ajustar para a lista agrupada. |

## 10. Armadilhas
- **Dialog fora do layout da tela.** O `Dialog` é uma janela separada: o `max-height` de 86% usa `LocalConfiguration.current.screenHeightDp`, não o tamanho do pai.
- **`LazyColumn` dentro do diálogo** precisa de altura limitada e só ocupa o máximo; use `Column` + `verticalScroll` (a lista tem no máximo ~40 itens).
- **`weight(1f, fill = false)`** só funciona se o `Column` pai tiver `heightIn(max)`. Sem isso, a lista pode virar altura infinita ou ocupar tudo.
- **Cores de borda como cor de texto.** `LineStrong`, `Line` e aliases (`EliteOnSurfaceVariant`, `EliteBorder`) têm alpha de 10-18%; em texto/ícone ficam invisíveis. É a causa do "apagado" do print.
- **`EliteButton` Primary** tinha texto osso sobre oliva; confira todos os 6 usos depois da mudança 1.
- **Borda e padding:** `Modifier.border` e `Surface(border=)` desenham por dentro; o padding de 20 é medido a partir da borda externa de 345, igual ao CSS com `box-shadow: inset`.
- **Estado, não arrays:** `groupSteps` deve estar dentro de `remember(workout.passosJson)`; não recalcular a cada recomposição.
- **Textos longos:** o título ocupa até 2 linhas; subtítulos de passo quebram em 2 linhas (por isso 82dp); não fixe altura de linha.
- **Fontes como arquivos** (`R.font.*`); `Inter` está em `.otf`.
- **ARGB vs RGBA:** os valores do CSS (`rgba(163,181,101,.14)`) vão para `Color(0x24A3B565)` ou `.copy(alpha = 0.14f)`, não `0xA3B56524`.
- **Scrim:** `Dialog` aplica o seu próprio escurecimento (`dimAmount` 0,6 por padrão); para chegar a ~62% use `window.setDimAmount(0.62f)` via `DialogWindowProvider` ou aceite 60% e registre como desvio.

## 11. Aceitação
- Diff médio <= 3.0 e pior célula <= 10.0 em cada estado de `states.json` (o fundo `plan.backdrop` fica fora da comparação: recorte ou use o mesmo plano por baixo).
- `compare_bounds`: todos os `data-id` dentro de ±2dp. Valores-chave (estado padrao): card (24, 177,5, 345x496); lista (44, 261,5, 305x260); `modal.step.1` 82, `.2` 80, `.3` 82; Pular (44, 541,5, 146,5x54); Concluir (202,5, 541,5, 146,5x54); Fechar (44, 599,5, 305x54). Estado lista_longa: card 345x732 em y=59,5; lista 496.
- Estados que precisam bater: padrao, concluido, lista_longa, com_resumo e os três pressionados.
- Contraste: nenhum texto ou ícone abaixo de 4,5:1 (conferir `ContrastRatioTest`; adicionar casos para `OnOlive` sobre `Olive` e `Olive` sobre `OliveSoft`).
- Cada linha da tabela Motion implementada e conferida.
- Desvios já aceitos: scrim pode ficar em 60% (padrão do Android) em vez de 62%; saída animada do diálogo pode ser instantânea se atrapalhar o `onDismiss`; os ícones são os do Material (o traço do SVG do HTML difere de leve).

## 12. Perguntas em aberto
1. **Título "15 min" no template.** `Template25K.kt` nomeia a sessão `s1_quinta` como "Leve Alternado 15 min" mas ela tem 8 x (1 + 1) = 16 min de corrida/caminhada (e o código mesmo comenta "8*2=16... ASSUMIDO ajustado"). Pode ser que o título deva dizer 16 min, ou que o plano profissional peça 7 repetições. Não mexi nos dados; o modal esconde o sufixo, mas o título continua errado na lista de semanas.
2. **Proporção do print.** O screenshot tem proporção 529x904 (0,585), diferente de 393x851 (0,462); parece um recorte ou outro aparelho. Projetei para 393dp; se o app roda numa janela mais larga, o card de 345 continua limitado por `widthIn(max=360)`.
3. **"Fechar" como botão de texto:** mantido (os testes dependem dele). Se preferir um X no canto, é uma troca simples, mas muda 3 asserts em `FullPlanScreenTest`.
4. **Nomes de teste/arquivos novos** (`StepGrouping.kt`, `StepGroupingTest.kt`) são sugestão; pode renomear.
