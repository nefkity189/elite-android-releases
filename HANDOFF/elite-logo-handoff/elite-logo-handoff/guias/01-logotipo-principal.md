# 01 - Logotipo principal (a definição)

Imagens: `../previews/construcao.png`, `../previews/tamanhos.png`, `../previews/logotipo-prancha.png`.

## O que é
A palavra ELITE em letras inclinadas 12°, todas com a mesma construção. A primeira letra é o "E" do símbolo antigo (haste, barra de cima, barra de baixo em osso e a barra do meio em vermelho). As outras quatro letras são osso; o último "E" tem a barra do meio em osso.

## Geometria (grade 190 x 48; a inclinação já está nas coordenadas)
| Item | Valor |
|---|---|
| Altura das letras | 48 |
| Inclinação | 12° (topo deslocado para a direita em 0,2126 por unidade de altura) |
| Haste vertical | 10,2 |
| Barras horizontais | 9 de altura |
| Larguras (antes da inclinação) | E 36 · L 30 · I 10,2 · T 38 · E 36 |
| Espaços entre letras | E→L 8 · L→I 8 · I→T 6 · T→E 6 |
| Barra vermelha do primeiro E | x de 10,2 a 30, y de 19 a 28 (encosta na haste) |
| Largura total | 188,4 (a grade tem 190) |
| Proporção | 190 : 48. Altura = largura x 48 / 190 |

## Cores
| Versão | Letras | Barra do primeiro E | Fundo recomendado |
|---|---|---|---|
| Principal | osso `#ECE8DA` | vermelho `#D12B2B` | tinta `#0A0B09` |
| Sobre claro | tinta `#0A0B09` | vermelho `#D12B2B` | osso `#ECE8DA` |
| Monocromática | uma cor só (osso, por exemplo) | a mesma cor | qualquer fundo com contraste |

## Tamanhos
| Largura | Uso | Altura |
|---|---|---|
| 304 dp | splash | 76,8 |
| 260 dp | boas-vindas (`EliteLogo` com `symbolSize = 52.dp`) | 65,7 |
| 230 dp | padrão do `EliteLogo` (46.dp) | 58,1 |
| 160 dp | Privacidade e dados | 40,4 |
| 87 dp (x scale) | cabeçalho do cartão na pré-visualização | 22 (x scale) |
| 72 dp | MÍNIMO | 18 |
| 30 dp | só a marca d'água da miniatura do resumo do treino | 7,6 |

Área de respiro: 18 unidades da grade (37,5% da altura do logotipo) em todos os lados. Nada de texto, borda de cartão ou ícone dentro dessa área.

## Proibido
Esticar ou comprimir; mudar a inclinação; aplicar `skew`/`rotate`; pintar a barra vermelha com `tint`; trocar o vermelho; usar a fonte Stencil no lugar do wordmark; usar contorno ou sombra; colocar sobre foto sem escurecer o fundo; abaixo de 72dp (use o símbolo "E").

## Como usar em Compose (3 formas)
1. **Composable (recomendado)**: `EliteWordmark(modifier = Modifier.width(160.dp))`. Mono: `EliteWordmark(bone = c, red = c)`. Sobre claro: `EliteWordmark(bone = EliteBrand.Ink)`. Acessibilidade: o logotipo é decorativo para o leitor de tela quando o nome do app já está na tela; se estiver sozinho, adicione `Modifier.semantics { contentDescription = "Elite" }`.
2. **Drawable**: `Image(painterResource(R.drawable.ic_elite_wordmark), contentDescription = "Elite", modifier = Modifier.width(160.dp))`. Use `ic_elite_wordmark_dark` em fundo claro. Para mono use `colorFilter = ColorFilter.tint(cor)` (a barra vermelha fica da mesma cor).
3. **`android.graphics.Canvas`** (cartões de compartilhamento): `ShareCardWordmark.draw(canvas, left, top, width, boneColor, redColor)`.

## Arquivos
| Arquivo | Onde colocar |
|---|---|
| `novos-arquivos/app/src/main/java/com/elite/sch/app/ui/components/EliteWordmark.kt` | `ui/components/` (geometria `EliteWordmarkGeometry`, `drawPoly`, `EliteWordmark`) |
| `novos-arquivos/app/src/main/java/com/elite/sch/app/ui/components/ShareCardWordmark.kt` | `ui/components/` |
| `novos-arquivos/app/src/main/res/drawable/ic_elite_wordmark.xml` e `ic_elite_wordmark_dark.xml` | `res/drawable/` |
| `assets/elite-wordmark.svg`, `-dark.svg`, `-mono-bone.svg`, `assets/png/*.png` | site, README, redes |

## Como colocar
1. `Copy-Item -Recurse -Force .\elite-logo-handoff\novos-arquivos\app\* .\app\`
2. Compile (`.\gradlew assembleDebug`). Se houver erro, ele é de import ou de nome no Kotlin novo (não foi compilado pelo designer): corrija sem mudar os números.
3. Para ver na tela antes de aplicar qualquer patch, coloque temporariamente `EliteWordmark(Modifier.width(230.dp))` em um `@Preview`.

## Como conferir
Compare com `previews/logotipo-prancha.png`: proporções, barra vermelha só no primeiro "E", espaços iguais entre as letras.
