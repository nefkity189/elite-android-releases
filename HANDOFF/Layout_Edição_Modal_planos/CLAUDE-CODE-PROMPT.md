Use a skill **html-to-compose**.

Pasta do layout: `modal-detalhe-treino/` (contém `screen.html`, `HANDOFF.md`, `states.json`).
Projeto Android: o projeto Elite (`com.elite.sch.app`). Tela: modal "Detalhe do treino" (`WorkoutDetailsDialog` em `ui/screens/plan/WorkoutRow.kt`, aberto de `FullPlanScreen.kt`).

1. Rode o preflight da skill e me diga se faltar algo (Chromium, emulador, fontes). Não escreva código antes de resolver.
2. Renderize o HTML com `--fonts-dir app/src/main/res/font` e **abra os PNGs**; meça com `inspect_dom.py`. Atenção: as fontes do projeto são Barlow Condensed e Inter (`.otf`), não Barlow Semi Condensed.
3. Siga a tabela **Mudanças** do HANDOFF.md na ordem (1 a 7). Animações: tabela **Motion**, linha por linha. Leia a seção **5** (regra de agrupamento `groupSteps`) antes de mexer na lista.
4. Compile, rode os testes (`FullPlanScreenTest`, mais o novo `StepGroupingTest`), rode no emulador (393dp) nos estados de `states.json`, capture, compare com `diff_images.py` e `compare_bounds.py`; repita até a seção **Aceitação**.
5. Entregue o relatório com prints antes/depois, números do diff, checklist de animações e **desvios conhecidos**.

Não altere o design nem adicione elementos que não estejam no HTML. Não altere `EliteDialog` (outras telas usam). Se algo estiver ambíguo ou faltar arquivo, pergunte antes de codar (veja a seção 12 do HANDOFF).
