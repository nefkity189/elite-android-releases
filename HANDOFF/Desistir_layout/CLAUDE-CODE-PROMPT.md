Use a skill **html-to-compose**.

Pasta do layout: `abandonar-missao/` (contém `screen.html`, `HANDOFF.md`, `states.json`).
Projeto Android: o projeto Elite (`com.elite.sch.app`). Componente: `HoldToAbandonButton` em `ui/screens/competition/CompetitionFlowScreen.kt` (tela da prova ao vivo, `MissionRaceScreen`).

1. Rode o preflight da skill e me diga se faltar algo (Chromium, emulador, fontes). Não escreva código antes de resolver.
2. Renderize o HTML com `--fonts-dir app/src/main/res/font` e **abra os PNGs**; meça com `inspect_dom.py`. As fontes do projeto são Barlow Condensed e Inter (`.otf`).
3. Siga a tabela **Mudanças** do HANDOFF.md na ordem (1 a 7). Só o botão `race.abandon` muda; o resto da tela (`race.*`) é contexto e **não deve ser alterado**. Leia a seção 5 (regra de toque) e a seção 10 (armadilhas) antes de escrever o gesto.
4. Compile, rode os testes (incluindo o novo `HoldToAbandonButtonTest`), rode no emulador (393dp) nos estados de `states.json` (use o placar com ao menos 4 corredores), capture, compare com `diff_images.py` e `compare_bounds.py`; repita até a seção **Aceitação**. Teste o gesto de verdade: segurar 1,5 s, soltar a 0,8 s, toque rápido, TalkBack.
5. Entregue o relatório com prints antes/depois, números do diff, checklist da tabela Motion e **desvios conhecidos**.

Não altere o design nem adicione elementos que não estejam no HTML. Não mexa em `ActionBar.kt`, `ActiveRunScreen.kt` nem no diálogo da sala de espera. Se algo estiver ambíguo, pergunte antes de codar (seção 12 do HANDOFF).
