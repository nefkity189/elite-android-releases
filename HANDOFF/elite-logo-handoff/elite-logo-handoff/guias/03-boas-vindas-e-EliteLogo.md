# 03 - `EliteLogo` (Login, Meta, Competição) e Boas-vindas

## `EliteLogo` - `ui/components/EliteComponents.kt` (patch 03)
Antes: `Row` com `EliteSymbol(symbolSize)` + espaço 12dp + "ELITE" (26sp, Saira Stencil, ls 6,24sp), e tagline 8sp embaixo.
Depois: `Column` centralizada com `EliteWordmark` de largura `symbolSize * 5` e, se `showTagline`, espaço de 6,58% da largura (20dp quando a largura é 304) + tagline.
- Largura >= 260dp: tagline 9sp SemiBold, ls 1,6sp, cor `TextMuted`, entre dois filetes oliva 45% de 1dp.
- Largura < 260dp: tagline 8sp SemiBold, ls 1,04sp, sem filetes.
A assinatura é a mesma: `EliteLogo(modifier, symbolSize, showTagline)`. Nenhum chamador muda.

| Chamador | Arquivo:linha | Parâmetro | Resultado novo |
|---|---|---|---|
| Login | `ui/screens/LoginScreen.kt:52` | `symbolSize = 34.dp, showTagline = false` | wordmark 170 x 43dp, centralizado (o `Modifier.fillMaxWidth()` é respeitado) |
| Meta | `ui/screens/GoalScreen.kt:149` | `symbolSize = 36.dp` | wordmark 180 x 45,5dp + tagline 8sp |
| Competição | `ui/components/competition/CompetitionComponents.kt:370` (`CompetitionBrand`) | `symbolSize = 34.dp, showTagline = false` | wordmark 170 x 43dp |
Se achar o logotipo grande no Login ou na Competição (antes o símbolo tinha 34dp de altura), reduza para `symbolSize = 30.dp` (150 x 38dp). É uma escolha sua; não está no patch.

## Boas-vindas - `ui/screens/WelcomeScreen.kt` (patch 04)
Antes (~linha 139): comentário "Logo Elite vertical" e um `Column` com `Image(ic_elite_mark)` 72x82dp, espaço 10dp, "ELITE" 38sp Stencil (ls 9,12sp) e tagline 9sp, seguido de `Spacer(18.dp)`.
Depois: `EliteLogo(modifier = Modifier.fillMaxWidth(), symbolSize = 52.dp)` (wordmark 260 x 65,7dp + tagline larga com filetes). O `Spacer(18.dp)` depois do logotipo continua.
A animação de entrada da tela não muda: o logotipo continua dentro do `AnimatedVisibility` que já existe (fade 300ms + slide vertical; fade de 100ms em "reduzir animação"). O wordmark aparece inteiro, sem a montagem peça por peça da splash. O arquivo já importava `EliteLogo`. Os imports de `EliteLogoFont` e `painterResource` podem ficar (só geram aviso).

## Como colocar
1. Aplique os patches 03 e 04 (ou faça à mão pelo "Depois").
2. Compile. Abra: Login, Meta (`GoalScreen`), a tela de competição e as Boas-vindas.

## Como conferir
Wordmark centralizado, tagline nunca mais larga que o wordmark nas telas com 260dp ou mais, sem quebra de linha na tagline, sem o "E" duplicado.
