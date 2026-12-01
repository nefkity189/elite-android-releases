# ELITE: telas Coach por voz e Saúde e sensores

Alvo: 393 x 851 dp (aceita 360 a 430 de largura). Tema escuro do ELITE, sem emojis, rótulos em minúsculas, alvos de toque de 48 dp ou mais.
Este documento é só o LAYOUT. A lógica (voz, gatilhos, Bluetooth, Health Connect) está em `LOGICA_COACH.md`. Em conflito, `LOGICA_COACH.md` manda na lógica e este documento manda no visual.

## 1. Onde fica no app
| O que | Onde | Mudança |
|---|---|---|
| Linha "Coach por voz" | ProfileScreen, seção "Durante a corrida" (hoje linhas ~255 a 290) | SUBSTITUI as chaves "Voz do treinador" e "Avisos por distância" e o seletor de intervalo (`DistanceIntervalRow`). É um `NavRow`. "Vibração" e "Mostrar mapa" continuam como estão. |
| Linha "Health Connect e pulseira" | ProfileScreen, nova seção "Saúde e sensores", logo depois de "Durante a corrida" | Novo `NavRow` dentro de um `SettingsGroup`. |
| Tela CoachSettingsScreen | Nova rota `AppScreen.CoachSettings` (WorkspaceState.kt, ao lado de `PlanAdjustments`) | Abre por `viewModel.navigateTo(...)`, volta por `navigateBack()`, igual a PlanAdjustmentsScreen. |
| Tela HealthSettingsScreen | Nova rota `AppScreen.HealthSettings` | Idem. |
Em MainActivity.kt, adicionar dois blocos `is AppScreen.X -> ...` ao lado do de `PlanAdjustments` (~linha 866), e dois callbacks novos em ProfileScreen (`onOpenCoach`, `onOpenHealth`) ligados nas duas chamadas (~linhas 680 e 821).
Descrição da linha Coach: "Ligado, avisos a cada 1 km" ou "Desligado". Descrição da linha Saúde: "Conectado, Polar H10 pareada", "Sem permissão" ou "Health Connect não encontrado".

## 2. Tokens (iguais ao Color.kt existente, não criar cores novas)
bg 0A0B09, surface 10120D, card 161911, cardElevated 1D2116, field 0D0F0A, line 10% osso, lineStrong 18% osso, text ECE8DA, muted 8F9384, dim 5E6255, olive A3B565, oliveDark 5D6B34, oliveSoft 14%, onOlive 0E1306, red D12B2B, amber E0A93A, ok 7FB069, stepRest 4A4E40.
Tipografia: Barlow Condensed 600 para números e títulos de hero (28/32, 64/64 bpm, 48/52 ritmo, 22/26 valores); Inter para o resto (15/20 título de linha, 13/18 descrição, 14/20 título de seção em muted, 16/22 botão).
Espaços: gutter 16, intervalo entre seções 20, raio card 16, raio hero 20, raio botão 28, altura mínima de linha 68, ícone da linha 40 (círculo cardElevated, ícone 22 olive).
Botão `Testar voz`: 56 de altura, olive, no rodapé fixo (surface, borda superior line, padding 12/16/16).

## 3. Tela Coach por voz (`data-screen="coach"`)
Estrutura, de cima para baixo, dentro de uma coluna rolável (`weight(1f)`) com rodapé fixo:
1. Barra: seta voltar (48x48) e título "Coach por voz" 18/24 semibold.
2. Hero (`CoachHero`): onda de 7 barras (4 dp de largura, 6 dp de altura em repouso, centradas), caixa "Você vai ouvir" com a frase de exemplo CENTRALIZADA (16/23, máx. 3 frases), e uma linha inferior com "Coach ligado" + chave (descrição "Fala com a tela bloqueada").
3. Banner âmbar `VoiceMissingBanner`, só se `TextToSpeech` não tem pt-BR: "Sem voz em português neste aparelho" + botão "Instalar voz em português" (abre `TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA`).
4. "O que o Coach fala": 6 linhas com ícone + chave (troca de etapa, ritmo fora da meta, distância percorrida, metade e reta final, incentivo [desligado por padrão], GPS fraco).
5. "A cada quanto": segmentado 500 m / 1 km / 5 min (48 de altura) e dica centralizada embaixo. Mapeia para `avisoDistanciaMetros` (500, 1000) e um novo modo por tempo (5 min).
6. "Voz": 3 opções (vozes pt-BR do aparelho, nomeadas Voz 1, 2, 3) e controle de velocidade com 3 posições (0,85 / 1,0 / 1,2).
7. "Ritmo-alvo na corrida livre": stepper de 5 em 5 segundos (180 a 900 s/km) e chave "Avisar ao sair da faixa" (15 s).
8. Nota centralizada: "A música continua tocando e só abaixa o volume enquanto o Coach fala."
Estados: Coach desligado deixa as seções 4 a 7 com 40% de opacidade e sem toque, o botão Testar voz fica desativado e o hero mostra "Coach desligado. A corrida segue sem avisos por voz."
Frase de exemplo: montada a partir das chaves ligadas (ver `sample()` no protótipo). No app, gerar com a MESMA função que o serviço usa para falar, para o teste ser fiel.
Botão Testar voz: fala a frase com os ajustes atuais; durante a fala vira "Parar" (olive escuro) e a onda anima; ao terminar, volta.

## 4. Tela Saúde e sensores (`data-screen="saude"`, atributo `data-hc` = none | perm | ok)
1. Hero centralizado: ícone de coração em círculo de 64, título "Relógio e batimentos", texto por estado.
2. `none` (Health Connect ausente): banner âmbar com "Instalar Health Connect". Disponível nativamente no Android 14 ou superior.
3. `perm`: card "Health Connect" com selo "Sem permissão" e botão "Permitir acesso" (abre o pedido de permissões do Health Connect).
4. `ok`: linha "Conectado, último envio hoje às 06:12" com selo "Ativo", 3 chaves (Salvar treinos, Salvar o trajeto [pede confirmação a cada treino no Android], Ler frequência cardíaca) e botão "Gerenciar no Health Connect".
5. "Pulseira de batimentos": em `ok` com pulseira, número grande (64 dp), zona atual em olive e "Polar H10, bateria 87%"; sem pulseira, selo "Nenhuma pulseira". Botões "Procurar pulseira" (BLE) e "Como ativar no meu relógio" sempre visíveis. O segundo abre uma folha inferior (`WatchHowToSheet`, ver `telas/saude-como-ativar-full.png`): cabeçalho com título e fechar (48x48), texto introdutório e uma ficha por marca (nome, selo Ao vivo / Depois da corrida / Verificar, instrução). Toque fora ou no X fecha. Conteúdo e selos: `LOGICA_COACH.md`, seção 6.
6. "Zonas de batimento": frequência máxima com stepper de 1 bpm (140 a 220, padrão 220 menos a idade) e 5 faixas (50 a 60%, 60 a 70%, 70 a 80%, 80 a 90%, 90 a 100%). Cores: stepRest, oliveDark, olive, amber, red. O NOME da zona sempre aparece em texto, nunca só a cor.
7. Nota de privacidade centralizada no fim.
Observação: no protótipo a seção da pulseira só aparece conectada no estado `ok`; no app ela depende do pareamento, não do Health Connect (a pulseira funciona sem permissão).

## 5. Animações
| Elemento | Gatilho | De para | Duração | Easing | Reduzir movimento |
|---|---|---|---|---|---|
| Barras da onda | Testar voz tocando | altura 6 para 28 dp, defasadas 150 ms | 900 ms, em laço | ease-in-out | altura fixa de 18 dp |
| Chave | toque | trilho e bolinha | 150 ms | ease-out | sem animação |
| Halo do coração (ÚNICA animação em repouso) | estado ok | escala 1 para 1,5 e opacidade .9 para 0 | 1600 ms, em laço | ease-out | sem animação |

## 6. Responsividade
Uma coluna, largura total menos 32. Nada de altura fixa em texto: linhas crescem com a fonte do sistema (testar com fonte 130% e largura 360). Rodapé do Coach respeita a barra de navegação (`navigationBarsPadding`).

## 7. NÃO fazer
Não mudar a lógica de voz existente além de ler as novas preferências. Não pedir permissão de Bluetooth ou Health Connect antes de o usuário tocar em "Procurar pulseira" ou "Permitir acesso". Não usar vermelho para nada além da zona 5. Não adicionar emojis nem rótulos em caixa alta. Não criar cores fora do Color.kt.

## 8. Aceite
Compare cada tela do app com `telas/*.png` (largura 393) e corrija diferenças de espaço, tamanho de texto e posição. Estados obrigatórios: coach-voz, coach-sem-voz, saude-conectado, saude-sem-permissao, saude-ausente, perfil.
