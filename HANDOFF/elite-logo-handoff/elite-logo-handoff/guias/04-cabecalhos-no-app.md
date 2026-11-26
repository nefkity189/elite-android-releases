# 04 - Cabeçalhos e miniatura dentro do app

Três lugares onde um símbolo + texto "ELITE" aparecem lado a lado hoje. Todos passam a usar `EliteWordmark` (arquivo novo, guia 01). Cada patch também adiciona o import de `EliteWordmark` (e de `layout.width`, quando falta).

## 1. Privacidade e dados - `ui/screens/PrivacyDataScreen.kt` ~240 (patch 05)
Antes: `Row` com `Image(ic_elite_mark)` 44dp e `Text("ELITE", EliteLogoFont, 26sp, ls 6,24sp)`, dentro do card "Sobre o app" (`testTag("card_about_app")`).
Depois: `EliteWordmark(modifier = Modifier.width(160.dp))` (160 x 40,4dp). O `Column` do card já centraliza.

## 2. Pré-visualização do cartão - `ui/screens/ShareCardPreviewScreen.kt` ~185 (patch 06)
Antes: `Row` com `Image(ic_elite_mark)` 26dp x 30dp (x `scale`) e `Text("ELITE", 18sp x scale, ls 4,32sp x scale)`.
Depois: `EliteWordmark(modifier = Modifier.width(87.dp * scale))` (altura 22dp x `scale`). O cabeçalho continua com `height(30.dp * scale)` e `SpaceBetween`; o selo "TREINO CONCLUÍDO" não muda.
Este desenho precisa casar com o cartão gerado (guia 05): no cartão grande o wordmark tem 260px de largura.

## 3. Miniatura do resumo do treino - `ui/screens/WorkoutSummaryScreen.kt` ~586 (patch 07)
Antes: `Text("ELITE", EliteLogoFont, 6sp, ls 1,4sp)` com `align(Alignment.TopStart)` dentro da miniatura de 88 x 110dp.
Depois: `EliteWordmark(modifier = Modifier.width(30.dp).align(Alignment.TopStart))` (30 x 7,6dp). É a única exceção à largura mínima de 72dp (marca d'água de miniatura).

## Como colocar e conferir
Aplique os patches 05, 06 e 07 e compile. Abra: Privacidade e dados; Compartilhar um treino (pré-visualização); Resumo do treino (miniatura). O logotipo deve ficar alinhado ao centro na vertical do cabeçalho e não deve cortar nas bordas.
