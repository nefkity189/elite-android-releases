# HANDOFF - Logotipo Elite v2 (prancha da marca)  (v1.1)

## 1. Objetivo
Unir o símbolo e a palavra em um único logotipo. Hoje o app mostra o símbolo "E" inclinado (`ic_elite_mark`) e, ao lado ou embaixo, a palavra ELITE em Saira Stencil One. São dois "E" diferentes (o do símbolo é sólido, o da fonte tem cortes de estêncil) e parece que o E aparece duas vezes. No v2 o "E" do símbolo, com a barra vermelha, passa a ser a primeira letra de ELITE; as letras L, I, T, E foram redesenhadas com a mesma construção (inclinação de 12 graus, haste de 10,2 e barras de 9 unidades), em vetor, sem depender de fonte.
O desenho do "E" não mudou. O ícone do app, o símbolo da barra inferior e o símbolo do Perfil continuam iguais.
Este pacote entrega: (a) a prancha `screen.html` com o logotipo principal, versões e comparação antes/depois; (b) a animação de entrada para a splash; (c) os arquivos de vetor prontos (`../assets/`). A splash completa, com a barra de 0 a 100% mantida, está em `../splash/`.

## 2. Dispositivo
Poco X7, 393 x 851 dp, tema escuro, Jetpack Compose. Fontes: Inter (tagline e rótulos). Saira Stencil One deixa de ser usada no logotipo; continue com o arquivo em `res/font` até a fase 2 da seção 9 terminar.

## 3. Tokens
| Variável CSS | Valor | Nome Kotlin |
|---|---|---|
| --ink | #0A0B09 | `EliteBrand.Ink` / `Background` |
| --card | #161911 | `Card` |
| --bone | #ECE8DA | `EliteBrand.Bone` / `Text` |
| --muted | #8F9384 | `TextMuted` |
| --dim | #5E6255 | `TextDim` |
| --olive | #A3B565 | `EliteBrand.Olive` / `Olive` |
| --olive-dark | #5D6B34 | `OliveDark` |
| --red | #D12B2B | `EliteBrand.Red` |
| --olive-glow | rgba(163,181,101,.24) | `Olive.copy(alpha = 0.24f)` (brilho da splash; hoje 0,18 a 0,27) |
| --olive-rule | rgba(163,181,101,.45) | `Olive.copy(alpha = 0.45f)` (novo: filetes da tagline) |
| --icon-a | #262B1A | cor inicial do fundo do ícone (já usada em `SettingsComponents.kt`) |
| --line | rgba(236,232,218,.10) | `Line` |

## 4. Mapa de componentes
| data-id | Composable | Arquivo | Novo? |
|---|---|---|---|
| `screen` | prancha de referência (não vira tela do app) | - | não |
| `logo.hero.lockup` | `EliteLogo` (reescrito: wordmark + tagline) | ui/components/EliteComponents.kt | não |
| `logo.hero.wordmark` | `EliteWordmark` (Canvas, 190x48) | ui/components/EliteWordmark.kt | sim |
| `logo.hero.tagline` | linha com filetes + texto, dentro de `EliteLogo` | ui/components/EliteComponents.kt | sim |
| `logo.hero.glow` | brilho radial da splash | ui/components/EliteSplash.kt | não |
| `logo.versions.icon` | ícone do launcher (sem alteração) | res/drawable/ic_launcher_foreground.xml | não |
| `logo.versions.mono` | `EliteWordmark(bone = c, red = c)` | ui/components/EliteWordmark.kt | sim |
| `logo.versions.light` | `EliteWordmark(bone = Ink)` | ui/components/EliteWordmark.kt | sim |
| `logo.compare.before` | só comparação, não implementar | - | não |
| `logo.compare.after` | só comparação, não implementar | - | não |

## 5. Regras de layout
- Proporção do wordmark: 190 : 48 (largura : altura). A largura define a escala; a altura é `largura * 48 / 190`. No protótipo: 304 x 76,8 dp.
- Tagline: mesma largura do wordmark (304 dp), 20 dp abaixo; filetes de 1 dp com `weight(1f)` de cada lado, texto no meio com 10 dp de espaço.
- Elástico: `logo.hero` ocupa o espaço restante da prancha (`weight(1f)`), com o logotipo centralizado. No app, o logotipo fica centralizado na tela (splash) ou no topo do conteúdo (boas-vindas).
- Largura mínima do wordmark: 72 dp (altura 18 dp). Abaixo disso use só o símbolo "E". Única exceção: a marca d'água da miniatura do resumo do treino (30 dp).
- Telas com altura < 760dp: a prancha não se aplica; na splash e na boas-vindas nada é escondido.
- Rolagem: não.

## 6. Estados
| Estado | Como disparar (states.json) | O que muda |
|---|---|---|
| final | `final` | logotipo completo, brilho em respiração |
| entrada | `entrada` | animação de montagem do logotipo (seção 7), quadros 0 a 2000 ms |

## 7. Motion
Uma animação de repouso: o brilho (`glow-breath`). As demais são só de entrada e valem para a **splash** (a implementação está no patch 02, com uma linha do tempo única `tv`, e não com um `Animatable` por peça). Na **boas-vindas** o logotipo NÃO usa essa montagem: ele continua com o `AnimatedVisibility` que já existe na tela (fade de 300ms + slide vertical; só fade de 100ms com "reduzir animação"), porque o patch 04 troca apenas o conteúdo de dentro dele.
| data-id | Gatilho | Propriedade | De -> Para | Duração | Atraso | Easing | Loop | Reduzir animação |
|---|---|---|---|---|---|---|---|---|
| `logo.hero.wordmark.e1.spine` (`mk-spine`) | entrada | alpha + translateY | 0 -> 1, -24dp -> 0 | 450ms | 200ms | cubic-bezier(.2,.8,.2,1) | não | já no final |
| `logo.hero.wordmark.e1.top` (`mk-bar`) | entrada | alpha + translateX | 0 -> 1, -18dp -> 0 | 400ms | 350ms | cubic-bezier(.2,.8,.2,1) | não | já no final |
| `logo.hero.wordmark.e1.bottom` (`mk-bar`) | entrada | alpha + translateX | 0 -> 1, -18dp -> 0 | 400ms | 450ms | cubic-bezier(.2,.8,.2,1) | não | já no final |
| `logo.hero.wordmark.e1.red` (`mk-red`) | entrada | scaleX (origem à esquerda) | 0 -> 1 | 450ms | 750ms | cubic-bezier(.4,0,.2,1) | não | já no final |
| `logo.hero.wordmark.l` (`mk-letter`) | entrada | alpha + translateX | 0 -> 1, -14dp -> 0 | 450ms | 900ms | cubic-bezier(.2,.8,.2,1) | não | já no final |
| `logo.hero.wordmark.i` (`mk-letter`) | entrada | alpha + translateX | 0 -> 1, -14dp -> 0 | 450ms | 1000ms | cubic-bezier(.2,.8,.2,1) | não | já no final |
| `logo.hero.wordmark.t` (`mk-letter`) | entrada | alpha + translateX | 0 -> 1, -14dp -> 0 | 450ms | 1100ms | cubic-bezier(.2,.8,.2,1) | não | já no final |
| `logo.hero.wordmark.e2` (`mk-letter`) | entrada | alpha + translateX | 0 -> 1, -14dp -> 0 | 450ms | 1200ms | cubic-bezier(.2,.8,.2,1) | não | já no final |
| `logo.hero.tagline.text` (`mk-fade`) | entrada | alpha + translateY | 0 -> 1, 6dp -> 0 | 500ms | 1450ms | cubic-bezier(.4,0,.2,1) | não | já no final |
| `logo.hero.tagline.ruleleft` (`mk-rule`) | entrada | alpha + scaleX (origem à direita) | 0 -> 1 | 500ms | 1450ms | cubic-bezier(.4,0,.2,1) | não | já no final |
| `logo.hero.tagline.ruleright` (`mk-rule`) | entrada | alpha + scaleX (origem à esquerda) | 0 -> 1 | 500ms | 1450ms | cubic-bezier(.4,0,.2,1) | não | já no final |
| `logo.hero.glow` (`glow-breath`) | repouso, depois da entrada | alpha | 0,7 -> 1 -> 0,7 | 3200ms | 1200ms | ease-in-out | infinito | parado em 1 |

Notas: a barra de carregamento e o corredor da splash atual (`EliteSplash.kt`) continuam como estão; só o bloco do logotipo muda. A montagem do "E" (haste, barras, barra vermelha) segue a mesma ideia do `SplashMark` atual, agora dentro do wordmark. A splash completa (com a barra 0 a 100%) está em `../splash/HANDOFF.md`. Reduzir animação = `ANIMATOR_DURATION_SCALE == 0`, como já faz a splash.

## 8. Assets
Novos, em `../assets/` e `../novos-arquivos/` (copiar para o projeto):
- `ic_elite_wordmark.xml` e `ic_elite_wordmark_dark.xml` -> `res/drawable/` (190 x 48, osso/vermelho e tinta/vermelho). Versão monocromática: `ColorFilter.tint` no primeiro.
- `EliteWordmark.kt` e `ShareCardWordmark.kt` -> `ui/components/` (geometria + Composable estático + desenho em `android.graphics.Canvas`; as coordenadas já têm a inclinação, não aplique skew). Não foram compilados por mim.
- `ic_stat_elite.xml` (opcional) -> ícone pequeno da notificação, no lugar do `ic_app_logo` (um "A" antigo).
- `elite-wordmark.svg`, `elite-wordmark-dark.svg`, `elite-wordmark-mono-bone.svg` -> para o site (elitesch.web.app), README e GitHub Releases.
Sem alteração: `ic_elite_mark.xml`, `ic_elite_blade.xml`, `ic_launcher_foreground.xml`, `ic_launcher_background.xml`, `ic_app_logo.xml`.
Fontes: Inter (`inter_semibold.otf`) para a tagline. `saira_stencil_one_regular.ttf` fica até a fase 2.

## 9. Mudanças
Cada linha tem um patch pronto em `../patches/` (aplicado e testado em cópia limpa do `src.zip`; não compilado).
| Arquivo / Componente | Hoje | Alvo | Observação |
|---|---|---|---|
| `res/drawable/ic_elite_wordmark.xml`, `ic_elite_wordmark_dark.xml`, `ui/components/EliteWordmark.kt`, `ui/components/ShareCardWordmark.kt` | não existem | copiados de `../novos-arquivos/` | Primeiro. Compile antes de seguir |
| `ui/components/EliteComponents.kt` > `EliteLogo` (patch 03) | `EliteSymbol` 46dp + espaço 12dp + "ELITE" 26sp Saira Stencil (ls 6,24sp) + tagline 8sp | `EliteWordmark` com largura `symbolSize * 5` e tagline abaixo (>= 260dp: 9sp com filetes oliva; senão 8sp sem filetes) | Assinatura mantida: `EliteLogo(modifier, symbolSize, showTagline)`. Chamadores (`GoalScreen` 36dp, `LoginScreen` 34dp, `CompetitionBrand` 34dp) não mudam |
| `ui/components/EliteSplash.kt` (patch 02) | `SplashMark` 104dp + "ELITE" 40sp + tagline 9sp | wordmark 304 x 76,8dp + tagline com filetes, animação da seção 7 | Detalhes e barra 0 a 100% em `../splash/HANDOFF.md` |
| `ui/screens/WelcomeScreen.kt` ~139 (patch 04) | símbolo 72x82 + "ELITE" 38sp ls 9,12sp + tagline 9sp, gap 10dp | `EliteLogo(Modifier.fillMaxWidth(), symbolSize = 52.dp)`: wordmark 260 x 65,7dp + tagline larga | O espaço de 18dp depois do logotipo continua |
| `ui/screens/PrivacyDataScreen.kt` ~240 (patch 05) | símbolo 44dp + "ELITE" 26sp Stencil | `EliteWordmark` com 160dp de largura (altura 40,4dp) | Dentro do `Column` centralizado do card |
| `ui/screens/ShareCardPreviewScreen.kt` ~185 (patch 06) | símbolo 26x30 + "ELITE" 18sp Stencil | `EliteWordmark` com `87.dp * scale` de largura (altura 22dp * scale) | Cabeçalho de 30dp * scale, alinhado ao centro na vertical |
| `ui/screens/WorkoutSummaryScreen.kt` ~586 (patch 07) | texto "ELITE" 6sp Stencil na miniatura | `EliteWordmark` 30dp de largura, `align(TopStart)` | Exceção à largura mínima (marca d'água) |
| `ui/components/ShareCardGenerator.kt` 251 e 464 (patch 08) | símbolo oliva 82px + `drawText("ELITE")` 60px / só texto 56px | `ShareCardWordmark.draw`: 260px de largura em (75, 72) no cartão 1; 152px em (80, 72) no cartão 2 | Cor osso + barra vermelha (o símbolo antigo era oliva) |
| `ui/components/CompetitionShareCardGenerator.kt` 42 a 43 (patch 09) | `mark(...)` 64px + `text("ELITE")` 44px | `ShareCardWordmark.draw(c, 72f, 80f, 190f, bone, red)` | A marca d'água grande de fundo (`mark(... 700f ...)`) continua |
| `ui/screens/competition/CompetitionFlowScreen.kt` 730 | texto pequeno "ELITE" 10sp olive | sem alteração | Rótulo de seção, não é logotipo |
| `RunTrackingService.kt` 1137 (patch 10, OPCIONAL) | `ic_app_logo` (um "A" antigo) na notificação | `ic_stat_elite` (silhueta do "E") | Veja `../guias/06-icone-e-simbolo-nao-mudam.md` |
| `RunnaBottomNav.kt`, `SettingsComponents.kt` 162, `res/mipmap-*`, `ic_launcher_*` | símbolo "E" | sem alteração | Não tocar |
| `ui/theme/Type.kt` > `EliteLogoFont`, `EliteSplash.kt` > `EliteStencilFont` | usados no logotipo | remover só quando nenhum arquivo usar | Última tarefa; rode `grep` antes |

## 10. Armadilhas
- O wordmark é um `Canvas` com `Path`, não texto e não `Image` com `tint` (o tint apagaria a barra vermelha). Mono é a mesma cor passada nos dois parâmetros.
- A inclinação já está nas coordenadas. Não use `skewX`, `rotate` nem `graphicsLayer`.
- Animação (só na splash): cada peça tem seu atraso e duração (tabela Motion). O patch 02 já resolve isso com `seg(tv, atraso, duração, easing)` numa linha do tempo única; não crie um `Animatable` por peça. O `scaleX` da barra vermelha tem origem à esquerda (`transformOrigin` ou desenhe o retângulo com largura animada); o `scaleX` dos filetes tem origem no lado do texto.
- Use `E1_SPINE`, `E1_TOP`, `E1_BOTTOM` e `E1_RED` na animação e `E1_BODY` no estático; não misture, para não escurecer a borda onde as peças se sobrepõem.
- `aspectRatio(190f / 48f)` com largura definida; não defina largura e altura juntas.
- `Text` da tagline sem `maxLines` e `softWrap = false`: em 304dp o texto ocupa cerca de 206dp com ls 1,6sp.
- Brilho: `Brush.radialGradient(center, radius = 240.dp.toPx())`, desenhado em tela cheia, atrás do logotipo.
- Splash antiga: `SplashMark` usava um deslocamento horizontal fixo (6,8) para centralizar; o wordmark novo é centralizado pelo `Column`.
- Fontes continuam como arquivos `.otf`/`.ttf` em `res/font`; cores ARGB em Kotlin (`0xFF...`).

## 11. Aceitação
- diff médio <= 3.0 e pior célula <= 10.0 nos estados `final` e nos quadros de `entrada` (0, 300, 600, 900, 1200, 1500, 2000 ms), medidos com o logotipo isolado.
- compare_bounds: wordmark 304 x 76,8dp, tagline 304 x 11dp, ±2dp.
- Cada linha da tabela Motion implementada e conferida na folha de movimento.
- Splash: o app não pode demorar mais para abrir (T_HOLD continua 2800 ms).
- Desvios aceitos: fonte do protótipo é a Inter do Google Fonts, o app usa `inter_semibold.otf`; o glow de repouso é só uma pulsação de alpha.
- Não verificado por mim: o lado Compose (sem emulador aqui). O laço de verificação do Claude Code é quem garante.

## 12. Perguntas em aberto
- As fases 5 e 6 (cabeçalhos e cartões de compartilhamento) entram na mesma atualização do app ou depois? As fases 1 a 4 (splash e boas-vindas) já resolvem o que aparece primeiro.
- Os SVG/PNG de `../assets/` podem ir para as páginas do site (elitesch.web.app)? Não vi o HTML do site, só os links no app.
- Os cartões de compartilhamento têm tamanho fixo em pixels (Android `Canvas`); confirme os nomes dos arquivos se a estrutura do projeto for diferente do `src.zip`.

## Changelog
- v1.1: a animação de montagem vale só para a splash; a boas-vindas mantém o fade + slide existente. `EliteLogo` mantém `symbolSize` (largura = symbolSize * 5) em vez de trocar a assinatura; boas-vindas passa a usar `EliteLogo`; larguras de cabeçalhos (160, 87 * scale, 30) e dos cartões (260, 152, 190) definidas; patches e `ShareCardWordmark.kt` adicionados; splash completa separada em `../splash/`.
