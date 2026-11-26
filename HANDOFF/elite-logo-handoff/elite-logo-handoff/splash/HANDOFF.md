# HANDOFF - Splash do Elite com o logotipo v2  (v1)

## 1. Objetivo
Trocar só o bloco do logotipo da splash (`EliteSplash.kt`): sai o símbolo de 104dp com a palavra "ELITE" em Saira Stencil; entra o wordmark v2 (o "E" inclinado com barra vermelha é a primeira letra) montado peça por peça, com a tagline entre dois filetes.
**Não muda, e precisa continuar exatamente como está:** a barra de carregamento de 0 a 100% (260dp, filete oliva sobre trilho escuro), o corredor em cima da barra (`SmallRunner`, ciclo de 600ms), o texto de porcentagem, o ritmo irregular do carregamento (`loadPct`: 28% em 0,5s, 58% em 1,15s, 86% em 1,8s, 100% em 2,5s), a espera de 2,8s no mínimo (`T_HOLD`), a espera por `isReady()` e a saída de 300ms (fade + escala 1,04).
O protótipo `screen.html` desta pasta mostra a splash inteira, incluindo a barra e o corredor **correndo** (mesmo ciclo de 0,6s do app, desenhado quadro a quadro). O corredor corre o tempo todo enquanto a barra anda; ele não desliza. Só fica parado quando "reduzir animação" está ligado.

## 2. Dispositivo
Poco X7, 393 x 851 dp, tema escuro, Jetpack Compose. Fontes: Inter (tagline e porcentagem). A splash do sistema (Android 12+) continua vazia de propósito (`ic_splash_empty`); não mexer.

## 3. Tokens
| Variável CSS | Valor | Nome Kotlin |
|---|---|---|
| --ink | #0A0B09 | `EliteBrand.Ink` |
| --bone | #ECE8DA | `EliteBrand.Bone` |
| --olive | #A3B565 | `EliteBrand.Olive` |
| --red | #D12B2B | `EliteBrand.Red` |
| --muted | #8F9384 | `Color(0xFF8F9384)` (já usado na tagline e na porcentagem) |
| --track | #1D2116 | `Color(0xFF1D2116)` (trilho, já usado) |
| --far | #6F735E | `FarTone` (corredor, sem alteração) |
| --far-shoe | #8E1F1F | `FarShoe` (corredor, sem alteração) |
| --olive-glow | rgba(163,181,101,.24) | `Olive.copy(alpha = 0.24f)`, antes 0,18 a 0,27 |
| --olive-rule | rgba(163,181,101,.45) | `Olive.copy(alpha = 0.45f)` (novo: filetes da tagline) |

## 4. Mapa de componentes
| data-id | Composable | Arquivo | Novo? |
|---|---|---|---|
| `screen` | `EliteSplash` | ui/components/EliteSplash.kt | não |
| `splash.glow` | `Canvas` com `drawCircle` + `radialGradient` (r = 240dp) | EliteSplash.kt | não (alpha muda) |
| `splash.logo` | `Column` centralizada na tela | EliteSplash.kt | não (conteúdo muda) |
| `splash.logo.wordmark` | `SplashWordmark(tv)` | EliteSplash.kt | sim (substitui `SplashMark` e o `Text("ELITE")`) |
| `splash.logo.tagline` | `SplashTagline(p)` | EliteSplash.kt | sim |
| `splash.loader` | `Column` da barra (largura 260dp, `BAR_W`) | EliteSplash.kt | não |
| `splash.loader.bar` | `Box` 260 x 40dp | EliteSplash.kt | não |
| `splash.loader.track` | `Box` 260 x 2dp | EliteSplash.kt | não |
| `splash.loader.fill` | `Box` `fillMaxWidth(pct / 100f)` x 2dp | EliteSplash.kt | não |
| `splash.loader.runner` | `SmallRunner(cycle)` 30 x 40dp | EliteSplash.kt | não |
| `splash.loader.pct` | `Text("${pct.toInt()}%")` 13sp | EliteSplash.kt | não |

## 5. Regras de layout
- Grupo do logotipo (wordmark 304 x 76,8 + 20dp + tagline 11dp = 107,8dp de altura) centralizado na tela inteira: topo em y = 371,6dp, `Arrangement.Center`. Wordmark em x = 44,5dp; tagline em y = 468,4dp, 304dp de largura.
- Tagline: filetes de 1dp com `weight(1f)` + texto + 10dp de espaço de cada lado. O texto ocupa cerca de 206dp (9sp, ls 1,6sp, sem quebra de linha).
- Barra: `Column` alinhada ao `BottomCenter`, `padding(bottom = 84.dp)`, largura 260dp (x = 66,5dp, y = 697dp, altura 70dp). Dentro: 40dp de altura de corredor + trilho de 2dp (y = 735dp) + 14dp + porcentagem (16dp de linha).
- Corredor: `offset(x = (260 * pct / 100 - 16).dp)`, como já está.
- Telas com altura < 760dp: nada é escondido; o grupo continua centralizado e a barra continua a 84dp da base (conferir se a tagline não encosta no corredor: com 700dp de altura a tagline fica em y = 393dp e o corredor em y = 546dp).
- Rolagem: não.

## 6. Estados
| Estado | Como disparar (states.json) | O que muda |
|---|---|---|
| final | `final` | logotipo completo, barra em 100%, brilho em respiração |
| entrada | `entrada` | montagem do logotipo e carregamento, quadros de 0 a 2500 ms |

## 7. Motion
Tempos em ms desde o início da splash (`t = 0`). Reduzir animação (`ANIMATOR_DURATION_SCALE == 0`): tudo já no estado final, barra em 100%, corredor parado na pose estática (como o código atual faz).
| data-id | Gatilho | Propriedade | De -> Para | Duração | Atraso | Easing | Loop | Reduzir animação |
|---|---|---|---|---|---|---|---|---|
| `splash.glow` (`glow-in`) | abrir | alpha | 0 -> 0,7 (do máximo de 0,24) | 900ms | 0 | cubic-bezier(.4,0,.2,1) | não | já no final |
| `splash.glow` (`glow-breath`) | repouso | alpha | 0,7 -> 1 -> 0,7 | 3200ms | 1200ms | ease-in-out (seno no código) | infinito | parado em 1 |
| `splash.logo.wordmark.e1.spine` (`mk-spine`) | abrir | alpha + translateY | 0 -> 1, -24dp -> 0 | 450ms | 200ms | cubic-bezier(.2,.8,.2,1) | não | já no final |
| `splash.logo.wordmark.e1.top` (`mk-bar`) | abrir | alpha + translateX | 0 -> 1, -18dp -> 0 | 400ms | 350ms | cubic-bezier(.2,.8,.2,1) | não | já no final |
| `splash.logo.wordmark.e1.bottom` (`mk-bar`) | abrir | alpha + translateX | 0 -> 1, -18dp -> 0 | 400ms | 450ms | cubic-bezier(.2,.8,.2,1) | não | já no final |
| `splash.logo.wordmark.e1.red` (`mk-red`) | abrir | scaleX (origem na esquerda) | 0 -> 1 | 450ms | 750ms | cubic-bezier(.4,0,.2,1) | não | já no final |
| `splash.logo.wordmark.l` (`mk-letter`) | abrir | alpha + translateX | 0 -> 1, -14dp -> 0 | 450ms | 900ms | cubic-bezier(.2,.8,.2,1) | não | já no final |
| `splash.logo.wordmark.i` (`mk-letter`) | abrir | alpha + translateX | 0 -> 1, -14dp -> 0 | 450ms | 1000ms | cubic-bezier(.2,.8,.2,1) | não | já no final |
| `splash.logo.wordmark.t` (`mk-letter`) | abrir | alpha + translateX | 0 -> 1, -14dp -> 0 | 450ms | 1100ms | cubic-bezier(.2,.8,.2,1) | não | já no final |
| `splash.logo.wordmark.e2` (`mk-letter`) | abrir | alpha + translateX | 0 -> 1, -14dp -> 0 | 450ms | 1200ms | cubic-bezier(.2,.8,.2,1) | não | já no final |
| `splash.logo.tagline.text` (`mk-fade`) | abrir | alpha + translateY | 0 -> 1, 6dp -> 0 | 500ms | 1450ms | cubic-bezier(.4,0,.2,1) | não | já no final |
| `splash.logo.tagline.ruleleft` (`mk-rule`) | abrir | alpha + scaleX (origem na direita) | 0 -> 1 | 500ms | 1450ms | cubic-bezier(.4,0,.2,1) | não | já no final |
| `splash.logo.tagline.ruleright` (`mk-rule`) | abrir | alpha + scaleX (origem na esquerda) | 0 -> 1 | 500ms | 1450ms | cubic-bezier(.4,0,.2,1) | não | já no final |
| `splash.loader` (`load-in`) | abrir | alpha | 0 -> 1 | 300ms | 200ms | linear | não | já no final |
| `splash.loader.fill` (`load-fill`) | abrir | largura | 0 -> 72,8 -> 150,8 -> 223,6 -> 260dp (0%, 22%, 50%, 78%, 100% do tempo) | 2300ms | 200ms | linear entre os pontos | não | 260dp |
| `splash.loader.runner` (`load-run`) | abrir | translateX | -16 -> 56,8 -> 134,8 -> 207,6 -> 244dp | 2300ms | 200ms | linear entre os pontos | não | 244dp |
| `splash.loader.pct` | abrir | texto | 0% -> 100% (`loadPct`) | 2300ms | 200ms | mesma curva da barra | não | 100% |
| `splash.loader.runner` (ciclo de corrida) | de 0 até a saída | coxa, canela, braço, antebraço e balanço vertical (`SmallRunner(cycle)`) | uma passada completa (tabela abaixo) | 600ms | 0 | ease-in-out entre as poses | infinito | pose estática |
| `screen` (saída) | `isReady()` e 2800ms | alpha + escala | 1 -> 0, 1 -> 1,04 | 300ms | 2800ms | FastOutLinearIn | não | corte seco |

Porcentagem esperada: 22% em 600ms, 51% em 1200ms, 77% em 1800ms, 100% em 2500ms (curva da função `loadPct`, que não muda).
As linhas de `splash.loader.runner` (ciclo) e `screen` (saída) já existem no código e não mudam. A saída não é desenhada no protótipo; o ciclo de corrida é.

Ciclo de corrida do `SmallRunner` (o que o código atual já faz; não alterar). Perna e braço do lado de longe usam a mesma curva com meio ciclo de atraso (0,3s). Balanço vertical: o corpo sobe e desce 3 unidades da grade a cada 0,3s.
| Fase do ciclo | Coxa (perto) | Canela (perto) | Braço (perto) | Antebraço (perto) |
|---|---|---|---|---|
| 0% | -50 | 20 | 40 | -60 |
| 25% | -10 | 15 | (meio) | (meio) |
| 50% | 35 | 40 | -45 | -90 |
| 75% | -5 | 110 | (meio) | (meio) |
Quadros de conferência: `../previews/corredor-ciclo.png` (6 quadros, de 1200 a 1500ms). Em `states.json`, o estado `corrida`.

## 8. Assets
- `../novos-arquivos/app/src/main/java/com/elite/sch/app/ui/components/EliteWordmark.kt` (geometria `EliteWordmarkGeometry` e `drawPoly`).
- Fonte: `inter_semibold.otf` (tagline e porcentagem). `saira_stencil_one_regular.ttf` deixa de ser usada na splash.
- Sem imagens, sem ícones novos.

## 9. Mudanças
| Arquivo / Componente | Hoje | Alvo | Observação |
|---|---|---|---|
| `EliteWordmark.kt` (novo) | não existe | copiar de `../novos-arquivos/` | Antes do patch 02. Compile |
| `EliteSplash.kt` > bloco "logo centralizado na tela" | `SplashMark(tv)` + `Spacer(22)` + `Text("ELITE", 40sp)` + `Spacer(14)` + `Text(tagline 9sp)` | `SplashWordmark(tv)` + `Spacer(20)` + `SplashTagline(tg)` | Patch `../patches/02-EliteSplash.patch` |
| `EliteSplash.kt` > `tg` | `seg(tv, 1350f, 500f, ...)` | `seg(tv, 1450f, 500f, ...)` | E remove `wm` (não usado mais) |
| `EliteSplash.kt` > glow | `0,18 * a` com teto 0,27, `a = glow * (1 + 0,5 * breath)` | `0,24 * a`, `a = glow * (0,7 + 0,3 * breath)` | Mesmo seno de 3200ms depois de 1200ms |
| `EliteSplash.kt` > `SplashMark`, `SKEW` | existem | removidos | `EliteStencilFont` fica até o fim (guia 03, fase 7) |
| `EliteSplash.kt` > `loadPct`, `SmallRunner`, `rot`, `kf4`, `swing`, `THIGH`, `SHIN`, bloco da barra, `T_HOLD`, `T_END`, `isReady`, saída | existem | NÃO MEXER | Se o diff mostrar mudança aí, está errado |

## 10. Armadilhas
- Não apague nem renomeie `loadPct`, `SmallRunner`, `BAR_W`, `T_HOLD`, `T_END`, `kf4`, `swing`, `THIGH`, `SHIN`, `rot`. A barra de 0 a 100% e o corredor dependem deles.
- O corredor só corre se o `cycle` (o `rememberInfiniteTransition` de 600ms no topo de `EliteSplash`) continuar sendo passado para `SmallRunner(cycle = if (reduce) -1f else cycle)`. Se esse parâmetro sumir ou ficar fixo, ele desliza em vez de correr.
- O `Canvas` do wordmark usa `aspectRatio(190f / 48f)` com `width(304.dp)`; não fixe a altura também.
- A inclinação já está nas coordenadas de `EliteWordmarkGeometry`: nada de skew, `rotate` ou `graphicsLayer` no wordmark.
- Barra vermelha: `scaleX` com pivô na borda esquerda dela (x = 14,45 e y = 23,5 na grade 190 x 48), não no centro do Canvas.
- Filetes: o da esquerda cresce a partir do texto (origem na direita), o da direita também a partir do texto (origem na esquerda).
- `Text` da tagline com `maxLines = 1` e `softWrap = false`.
- Todo o bloco fica dentro do `Box` que recebe `alpha(1f - exit).scale(1f + 0.04f * exit)`; o logotipo sai junto com o resto.
- Com `reduce` verdadeiro o `t` já começa em `T_HOLD`: todas as funções `seg` retornam 1 e o logotipo aparece pronto. Não crie um caminho separado.
- Cores como `0xFF...` (ARGB) em Kotlin; fonte como arquivo em `res/font`.

## 11. Aceitação
- diff médio <= 3.0 e pior célula <= 10.0 em `final` e em cada quadro de `entrada` (0, 300, 600, 900, 1200, 1500, 2000, 2500 ms).
- compare_bounds: wordmark 304 x 76,8dp em (44,5; 371,6), tagline 304 x 11dp em (44,5; 468,4), barra 260 x 40dp em (66,5; 697), porcentagem em y = 751dp, ±2dp.
- Porcentagem: 22%, 51%, 77%, 100% (±2) em 600, 1200, 1800 e 2500ms.
- A splash continua durando no mínimo 2800ms e saindo só quando `isReady()` for verdadeiro.
- Cada linha da tabela Motion implementada e conferida.
- Corredor: nos quadros de 1200, 1260, 1320, 1380, 1440 e 1500ms as pernas e os braços têm que alternar (veja `../previews/corredor-ciclo.png`); ele nunca pode parecer deslizar sobre a barra.
- Desvios aceitos: a fonte do protótipo é Inter do Google Fonts (no app, `inter_semibold.otf`); a curva do brilho é ease-in-out no protótipo e seno no app.
- Não verificado por mim: o lado Compose (sem emulador aqui; os patches foram aplicados em cópia limpa do `src.zip`, mas não compilados).

## 12. Perguntas em aberto
- Em "reduzir animação" o corredor continua na pose estática que o código atual já usa (pernas abertas)? Estou assumindo que sim.
- Quer manter o clarão avermelhado (`FF7A6E` para vermelho) que a barra vermelha tinha ao entrar na splash antiga? O protótipo não tem; seria um desvio pequeno a combinar.
