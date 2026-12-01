# SPEC - Tela inicial "Escolha seu plano" (home-plans)   (dp = CSS px; números conferem com spec/home-plans.md)

Stack assumida: Jetpack Compose (Kotlin), app Elite. Referência 393x851 dp (faixa 360-430 de largura).
Referência do card original: `screens/REFERENCIA-original-cards.png` (print do app do usuário). O card "COMPETIÇÃO ONLINE" do protótipo é a recriação dele; se o app já tem esse card, MANTENHA o código existente e só reposicione na tela.

## 1. Intenção
O vazio do topo vira um vídeo curto, em loop e sem som, que mostra o app em 5 capítulos de 4 s (20 s): Corrida livre, Planos de treino, Corrida online (missão e sala), Ranking e ligas, Conquistas. Conteúdo baseado no site elitesch.web.app. Abaixo, os 4 cards atuais e o card Competição online do app original. O vídeo é o único elemento que se move em repouso.

## 2. Moldura
Status bar 28 dp (usar inset real). Sem scroll. Único elemento flexível: HeroVideo (`weight(1f)`), 393x492 dp no aparelho de referência. Bloco inferior fixo = 359 dp (6 + título 30 + 12 + cards 80 / gap 14 / 80 / gap 14 / margem 6 / online 93 + 24 + inset inferior).

## 3. Tokens
bg #0A0A0A | surface #1A1A1A | border #2C2C2C | cream #EDE3CF | on-card #F6F0E0 | muted #A8A294 | green #A5B867 | gold #CBA650 | red #D22B2B | online-dark #2B2415 -> #17140D | online-deco #2E2514
pad 14 | gap 14 | radius-card 16 | card-h 80
Fonte: Barlow Semi Condensed (500, 600, 700) em res/font. O protótipo foi renderizado com fonte substituta (Liberation Sans Narrow): larguras podem variar um pouco.
Tipos: título 26/30 w600 | rótulo do card 19/22 w600 | legenda 32/34 w600 + sub 16/20 w500 muted.

## 4. Camadas do HeroVideo (trás para frente)
1. Vídeo `assets/home_hero.mp4`: 1180x1476 px (= 393x492 dp @3x), 24 fps, 20 s, H.264, sem áudio, ~0,5 MB. Só as cenas, sem UI.
2. Scrim: gradiente vertical rgba(10,10,10,0) -> #0A0A0A, 150 dp embaixo, sem toque.
3. Legenda (left 20, bottom 26, right 84): título + sub, troca com fade de 0,32 s. Capítulo = (posição do player / 4000 ms) mod 5.
4. Segmentos de progresso: topo, left/right 14, top = statusBar + 12, 5 segmentos de 3 dp, gap 6, trilha branca 22%, preenchimento cream linear. Derivar da posição do player.
5. Botão pausar/reproduzir: 48x48, círculo, borda 1 dp branca 20%, fundo rgba(10,10,10,.6), right 14, bottom 30.

Legendas: "Corrida livre" / "Distância, ritmo e percurso em tempo real"; "Planos de treino" / "Treinos de 2.5k, 5k e 10k por semana"; "Corrida online" / "Entre na sala e espere a contagem da largada"; "Ranking e ligas" / "Cada corrida vale pontos na temporada"; "Conquistas" / "Medalhas e pódio estadual".

## 5. Componentes
- PlanGrid: padding 6 14 (24 + inset inferior); título margin-bottom 12; grade 2 colunas, gap 14.
- PlanCard x4 (Corrida livre green, 2.5k gold, 5k red, 10k gold): altura 80, radius 16, padding 12 14, ícone 26 no topo, rótulo embaixo. NÃO alterar: são os cards atuais.
- OnlineCard "Competição online" (largura total, altura 93, margin-top 6 sobre o gap, radius 16, borda 1,5 dp gold, fundo gradiente horizontal #2B2415 -> #17140D):
  - decoração: círculo 150 dp cor #2E2514, right -44, top -56, recortado pelo card.
  - tag "NOVO": pílula red, altura 18, padding 0 9, texto branco 11 w700 espaçamento 0,6, left 21, top -11 (metade para fora da borda).
  - círculo do troféu: 43 dp gold, left 15, top 19, troféu #2B2415 24 dp.
  - selo "PREMIUM": pílula gold altura 15, texto #2B2415 10,5 w700 com ícone de medalha 10 dp; left 69, top 14.
  - título "COMPETIÇÃO ONLINE" (texto já em caixa alta, não usar uppercase automático): 23/26 w700 cream, 3 dp abaixo do selo.
  - chips: "Toda hora, 02h–21h" (ícone relógio) e "Ranking e ligas" (ícone barras): altura 19, padding 0 8, fundo branco 8%, texto 11 w500 cream, gap 6, 3 dp abaixo do título.
  - botão seta: círculo 28 dp, borda 1,5 gold, chevron gold 14 dp, right 15, top 33.
  - toque abre a tela de competições online existente (lista de missões); não criar rota.
a11y: cards são botões; o online tem rótulo "Competição online, Premium, toda hora, 02h às 21h, ranking e ligas"; botão do vídeo "Pausar vídeo"/"Reproduzir vídeo".

## 6. Animações
ÚNICO animado em repouso: o vídeo (e o que deriva da posição dele: segmentos e legenda).
| elemento | gatilho | propriedade | de -> para | duração | easing | loop | reduced-motion |
|---|---|---|---|---|---|---|---|
| vídeo | repouso | reprodução | 0 -> 20 s | 20 s | linear | sim, mudo | mostrar `home_hero_poster.png`, legenda "Corrida livre", segmento 1 cheio, sem botão |
| segmento i | repouso | scaleX | 0 -> 1 no capítulo i | 4 s | linear | acompanha o vídeo | idem |
| legenda | troca de capítulo | alpha | 0 -> 1 | 0,32 s | linear | idem | idem |
| botão | toque | pausa/retoma o player e troca o ícone | - | - | - | - | - |
Já embutido no vídeo (não recriar): rota desenhando com ponto correndo, contagem da distância, barras dos planos, contagem regressiva 18:42 -> 18:38, linhas subindo, barra da liga, medalha do pódio.

## 7. Estados (PNG em screens/)
home-plans (inicial), cap-livre, cap-planos, cap-online, cap-ranking, cap-conquistas, pausado, reduced-motion, REFERENCIA-original-cards.

## 8. Aproximações conhecidas
- O MP4 é ilustrativo, gerado do protótipo; nomes e números (Rafael M., Camila S., Bruno A., pontos, semanas) são exemplos do site e fictícios. Pode ser trocado por gravações reais do app mantendo o nome e a regra de 5 capítulos de 4 s.
- Ícones do protótipo são traços aproximados; usar os ícones já existentes no app (cards e card online).
- Gradiente do card online e decoração circular: aproximação do print; comparar com a referência e ajustar cores.
- Se a proporção do vídeo diferir da altura flexível: ContentScale.Crop alinhado ao topo (cenas ancoradas no topo, de 56 a ~396 dp).

## 9. NÃO fazer
Não mexer em lógica, banco, rotas nem nos 4 cards. Sem emojis. Sem glow. Nada além do vídeo animando em repouso. Sem controles de vídeo além do botão pausar. Sem áudio.
