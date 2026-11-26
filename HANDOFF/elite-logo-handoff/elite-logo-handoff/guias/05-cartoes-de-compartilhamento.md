# 05 - Cartões de compartilhamento (imagens geradas em `android.graphics.Canvas`)

São três desenhos de cabeçalho em dois arquivos. Nenhum usa Compose: desenham pixels em um `Bitmap`. Por isso existe o arquivo novo `ShareCardWordmark.kt`, que desenha o logotipo com `android.graphics.Path`/`Paint`.
Arquivo novo: `novos-arquivos/.../ui/components/ShareCardWordmark.kt` (depende de `EliteWordmarkGeometry`, do guia 01). Altura do logotipo = largura x 48 / 190.

## Cartão 1 - `ShareCardGenerator.kt` ~251 (patch 08)
Antes: `drawEliteMark(canvas, 75f, 64f, 82f)` (símbolo oliva de 82px) + `drawText("ELITE", 170f, 125f)` com a fonte Stencil, 60px, `letterSpacing = 0.24f`, cor `ShareCardColors.TEXT`.
Depois: `ShareCardWordmark.draw(canvas, 75f, 72f, 260f, ShareCardColors.TEXT.toInt(), ShareCardColors.RED.toInt())`.
- Ocupa x de 75 a 335 e y de 72 a 137,7 (o símbolo antigo ocupava y de 74,2 a 135,7). O selo oliva à direita (x de 825 a 1130, y de 82 a 143) não é afetado.
- Cor: o símbolo antigo era oliva; agora é osso com a barra vermelha (igual ao app).

## Cartão 2 - `ShareCardGenerator.kt` ~464 (patch 08)
Antes: só texto "ELITE" 56px em (80, 110), Stencil, `letterSpacing = 0.24f`, dentro da faixa superior (`GRADIENT_BANNER`).
Depois: `ShareCardWordmark.draw(canvas, 80f, 72f, 152f, TEXT, RED)`: 152 x 38,4px, ocupando y de 72 a 110,4 (a linha de base do texto antigo era 110). A data à direita (36px, linha de base 110) continua.

## Cartão da competição - `CompetitionShareCardGenerator.kt` 42 a 43 (patch 09)
Antes: `mark(c, 72f, 72f, 64f, bone, false)` + `text(c, "ELITE", 160f, 120f, 44f, bone, f.logo)`.
Depois: `ShareCardWordmark.draw(c, 72f, 80f, 190f, bone, red)`: 190 x 48px, y de 80 a 128 (o símbolo antigo ocupava y de 80 a 128). O rótulo à direita (alinhado em x = 1008) e a marca d'água grande de fundo (`mark(c, ..., 700f, ...)`, alpha 14) continuam.
Observação: este arquivo tem finais de linha CRLF; o patch 09 já respeita isso. Se aplicar à mão, não converta o arquivo inteiro para LF.

## Como colocar
1. Copie `ShareCardWordmark.kt` (e `EliteWordmark.kt`, se ainda não copiou) e compile.
2. Aplique os patches 08 e 09 (ou faça à mão: apague o bloco "Antes" e coloque a linha "Depois").
3. `fonts.logo` e `drawEliteMark` deixam de ser usados nesses pontos; não remova agora (podem ser usados em outro lugar).

## Como conferir
Gere um cartão de cada tipo (treino 1, treino 2 e competição: corrida, prova, conquista, ranking, convite) e abra a imagem em tamanho real: o logotipo não pode encostar na borda, na data nem no selo; a barra vermelha só aparece no primeiro "E". Compare o cartão 1 com a pré-visualização do app (guia 04): as proporções devem ser as mesmas.

## Erros comuns
- Passar `Color` do Compose onde o `draw` espera `Int` (ARGB do `android.graphics`): use `.toInt()` em `ShareCardColors`.
- Confundir `android.graphics.Path` com o `Path` do Compose: `ShareCardWordmark.kt` usa só o do `android.graphics`.
