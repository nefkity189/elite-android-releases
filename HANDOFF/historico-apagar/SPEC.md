# Apagar corrida: segurar e arrastar para o lado (ELITE, Compose, 393x851 dp)

Telas afetadas: "Seu histórico" (FreeRunHomeScreen) e "Histórico de Corridas" (ProgressScreen). Mesmo componente nas duas. Vale para corrida livre e treinos de plano (2,5k, 5k, 10k).
Referências: `screens/*.png` (estados), `spec/*.md` (medidas em dp), `proto.html` (ao vivo; segure e arraste no navegador).

## Gesto
1. Segurar o card ~380 ms (use o longPressTimeout do sistema se preferir): o card "arma". Feedback: haptic LongPress, escala 1,02, sombra 0 8dp 20dp preto 50%, borda `--line-strong`. Rolar a lista continua normal se o dedo mexer antes de armar (>12 dp = cancela o armar).
2. Arrastar para QUALQUER lado: o card acompanha o dedo (1:1). Atrás aparece o fundo vermelho.
3. Soltar antes de 40% da largura: volta com spring (dampingRatio 0,6, StiffnessMedium). Fundo vai a 0.
4. Soltar depois de 40%: card sai pelo lado (220 ms, ease-in `cubic-bezier(.4,0,1,1)`, até 110% da largura), a linha colapsa (altura 96 → 0 e margem -12 em 200 ms), contador atualiza, aparece a barra Desfazer.
Ao cruzar 40% (para frente): haptic TextHandleMove e aparece o rótulo "Apagar" ao lado da lixeira (pop de scale 1,15 → 1 em 180 ms). Voltando abaixo de 40%, o rótulo some.

## Interpolação (p = min(|dx| / (0,4·largura), 1))
- Opacidade do fundo vermelho: 0 se dx=0; senão 0,25 + 0,75·p
- Opacidade do ícone: min(1, 1,6·p); escala do ícone: 0,7 + 0,45·p
- Lixeira alinhada ao lado oposto ao arraste (arrastou para a direita: lixeira à esquerda; para a esquerda: à direita), padding 24 dp.

## Medidas e tokens
| Item | Valor |
|---|---|
| Card | altura 96 dp, raio 16, borda 1 dp `--line`, fundo `--card`, padding 14/16 |
| Espaço entre cards | 12 dp |
| Fundo vermelho | `--red` #D12B2B, ícone/texto `--on-red` #FFF4F2 |
| Lixeira | 28 dp, traço 2, rótulo "Apagar" 15/20 semibold |
| Barra Desfazer | margem 16, min 56 dp, raio 16, fundo `--card-elevated`, borda `--line-strong`, botão min 48x48, texto `--olive` semibold 15 |
| Progresso da barra | 3 dp, `--olive`, 6000 ms linear, esvazia da direita para a esquerda |
| Dialog confirmar | raio 24, scrim 62% preto, botão Apagar `--red` 56 dp pill, Cancelar texto 48 dp |
Cores/fontes: as do app (Barlow Condensed nos números grandes, Inter no resto). Números do protótipo vêm de `spec/*.md`; copie de lá.

## Animações
| Quando | O quê | Duração/curva |
|---|---|---|
| Armar | escala 1→1,02, sombra, haptic | 160 ms ease-out |
| Arrastar | translateX 1:1, fundo/ícone por p | sem animação (segue o dedo) |
| Passou de 40% | rótulo "Apagar" + pop do ícone | 180 ms |
| Soltar < 40% | volta ao 0 | spring 0,6 / Medium |
| Soltar > 40% | sai pelo lado | 220 ms ease-in |
| Remoção | colapso da linha (`animateItem`/`AnimatedVisibility`) | 200 ms standard |
| Barra Desfazer | sobe 24 dp + fade | 260 ms decelerate |

## Estados (ver screens/)
lista, arrastando-22, pronto-direita, pronto-esquerda, desfazer-livre, desfazer-plano (com nota "O treino voltou para o plano."), confirmar (alternativa acessível), vazio, reduced-motion.

## Acessibilidade
- O gesto nunca é a única via: custom action do TalkBack "Apagar corrida" (semantics `customActions`) abre o dialog de confirmação. Sugestão: também menu de overflow, se o app já tiver.
- O card continua clicável normalmente (toque abre detalhes, como hoje). Descrição: "data, tipo, distância, tempo, ritmo. Ações: apagar corrida".
- Alvos >= 48 dp. Contraste do texto no vermelho: #FFF4F2 sobre #D12B2B (~4,9:1).
- Reduced motion (`rememberReducedMotion()`): sem escala, sem spring, sem pop; troca direta (fade 100 ms) e colapso sem animação. O arrasto 1:1 continua (é do usuário).

## Aproximações nativas
Sombra do card armado = `shadow(elevation=8.dp)`; haptics não aparecem no protótipo (só `navigator.vibrate`); fontes Barlow/Inter não carregaram no render do sandbox, medir larguras de texto no aparelho.

## NÃO faça
- Não apagar na hora sem dar chance de desfazer.
- Não usar `SwipeToDismissBox` com disparo automático pelo gesto sem segurar (rolar a lista não pode apagar).
- Não mexer em ordenação, chaves (`key = { it.id }`), testTags (`free_run_history_${id}`) nem no clique atual do card.
- Não mudar o layout do card.
- Não prometer apagar de apps externos (Strava etc.).
