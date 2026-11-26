# 02 - Splash (logotipo novo + barra de 0 a 100% mantida)

Arquivo: `app/src/main/java/com/elite/sch/app/ui/components/EliteSplash.kt`. Patch: `patches/02-EliteSplash.patch`. Pacote completo (tabela Motion, aceitação): `splash/HANDOFF.md`. Imagens: `previews/splash-quadros.png` e `previews/splash-0000ms.png` a `splash-2500ms.png`.

## O que NÃO muda (confira que o diff não toca nisso)
- Barra de carregamento: 260dp (`BAR_W`), filete oliva de 2dp sobre trilho `#1D2116`, `padding(bottom = 84.dp)`, aparece com fade de 300ms a partir de 200ms.
- Progresso de 0 a 100% (`loadPct`): 28% em 0,5s, 58% em 1,15s, 86% em 1,8s, 100% em 2,5s (de 200ms a 2500ms).
- Corredor (`SmallRunner`) **correndo** em cima da barra, deslocado por `BAR_W * pct / 100 - 16`. A corrida vem do `cycle` (`rememberInfiniteTransition`, 600ms, linear) que `EliteSplash` passa para `SmallRunner(cycle = if (reduce) -1f else cycle)`; as pernas e os braços alternam com `kf4`/`swing` e o corpo balança 3 unidades a cada 0,3s. Pose estática só quando "reduzir animação" está ligado.
- Texto de porcentagem abaixo da barra (13sp).
- `T_HOLD = 2800`, `T_END = 3100`, espera por `isReady()`, saída de 300ms (fade + escala 1,04).
- Splash do sistema (`ic_splash_empty`, em `themes.xml`): continua vazia de propósito.

## O que muda
Antes (centro da tela): `SplashMark` 104dp, espaço 22dp, texto "ELITE" 40sp Stencil (ls 0,24em, entra entre 900ms e 1600ms), espaço 14dp, tagline 9sp (entra em 1350ms).
Depois: `SplashWordmark` 304 x 76,8dp, espaço 20dp, `SplashTagline` entre dois filetes oliva 45%, 304dp de largura (entra em 1450ms). O brilho oliva passa a `0,24 * glow * (0,7 + 0,3 * respiração)`.

## Linha do tempo (ms desde o início)
| ms | Acontece |
|---|---|
| 0 a 900 | Brilho oliva aparece (alpha até 0,7 do máximo) |
| 200 | Barra de carregamento começa a aparecer (fade 300ms) e a encher; corredor sai da esquerda |
| 200 a 650 | Haste do "E" desce 24dp e aparece |
| 350 a 750 | Barra de cima do "E" entra pela esquerda (18dp) |
| 450 a 850 | Barra de baixo do "E" entra pela esquerda (18dp) |
| 750 a 1200 | Barra vermelha cresce da esquerda para a direita |
| 900 a 1350 | "L" entra (14dp da esquerda) |
| 1000 a 1450 | "I" |
| 1100 a 1550 | "T" |
| 1200 a 1650 | Último "E". O brilho começa a respirar (ciclo de 3200ms) |
| 1450 a 1950 | Filetes crescem e a tagline sobe 6dp e aparece |
| 2500 | Barra em 100% |
| 2800 | Se `isReady()`, começa a saída (300ms); senão espera |
| 3100 | `onFinished()` |

Porcentagem esperada: 22% em 600ms, 51% em 1200ms, 77% em 1800ms, 100% em 2500ms.

## Como colocar
1. Copie `EliteWordmark.kt` (guia 01) e compile.
2. `git apply --check --ignore-whitespace .\elite-logo-handoff\patches\02-EliteSplash.patch`, depois sem `--check`. Se falhar, faça à mão:
   - adicione os imports: `androidx.compose.foundation.layout.Row`, `...layout.aspectRatio`, `androidx.compose.ui.graphics.TransformOrigin`, `...graphics.graphicsLayer`, `...graphics.drawscope.scale as drawScale`, `...graphics.drawscope.translate`, `com.elite.sch.app.ui.theme.EliteBodyFont`;
   - apague `private const val SKEW`, a função `SplashMark` e a variável `wm`;
   - troque `val tg = seg(tv, 1350f, 500f, ...)` por `1450f`;
   - troque o cálculo do brilho (`a` e `alpha`) pelo do patch;
   - troque o `Column` do "logo centralizado" por `SplashWordmark(tv)` + `Spacer(20.dp)` + `SplashTagline(tg)` e acrescente as duas funções do final do patch.
3. Compile.

## Como conferir no aparelho
- Normal: abra o app do zero e filme (`adb shell screenrecord /sdcard/splash.mp4`, depois `adb pull`). Confira a ordem: "E" monta, barra vermelha, L I T E, tagline; a barra 0 a 100% corre o tempo todo.
- Reduzir animação: `adb shell settings put global animator_duration_scale 0` e abra o app: logotipo completo e barra em 100% sem movimento. Volte com `... 1`.
- Compare quadros com `previews/splash-*ms.png`.

## Erros comuns
- Remover `loadPct` ou `SmallRunner` junto com `SplashMark` (são funções diferentes; só `SplashMark` sai).
- Fixar altura e largura juntas no `Canvas` do wordmark (use `width(304.dp)` + `aspectRatio`).
- Esquecer o pivô da barra vermelha (`Offset(14.45f * s, 23.5f * s)`): sem ele, a barra cresce do centro.

## O corredor corre, não desliza
O patch 02 não toca em `SmallRunner`, `cycle`, `kf4`, `swing`, `THIGH`, `SHIN` nem no `Modifier.offset` do corredor. Se no aparelho ele parecer deslizar (corpo parado andando sobre a barra), confira:
1. `val cycle by rememberInfiniteTransition(label = "run").animateFloat(...)` continua no topo de `EliteSplash` (0f a 1f em 600ms, `LinearEasing`).
2. A chamada continua `SmallRunner(cycle = if (reduce) -1f else cycle, ...)`.
3. `reduce` é falso: `adb shell settings get global animator_duration_scale` deve devolver 1.0 (se for 0, o app usa a pose estática de propósito, e o corredor só desliza).
4. O arquivo da splash não foi trocado pelo `EliteSplash.kt` do `elite.zip` sem o patch (ele é a versão original, com `SplashMark`; também corre, mas sem o logotipo novo).
Referência visual: `previews/corredor-ciclo.png` (6 poses entre 1200 e 1500ms).
