# Prompt para o Claude Code (cole inteiro)

Stack: Kotlin + Jetpack Compose, app com.elite.sch.app, device 393x851 dp. Implemente "apagar corrida segurando e arrastando para o lado" nos dois históricos (FreeRunHomeScreen "Seu histórico" e ProgressScreen "Histórico de Corridas"), para todas as modalidades.

Ordem: 1) leia SPEC.md, LOGICA_APAGAR.md, screens/*.png e spec/*.md. 2) DAO deleteById + transação por modalidade + decisão do treino de plano (item 1 da LOGICA). 3) ViewModel com pendingDeletes/undo/commit. 4) componente SwipeToDeleteRow (use codigo/SwipeToDeleteRow.kt como esqueleto; não está compilado). 5) barra Desfazer e dialog de confirmação (alternativa TalkBack). 6) ligar nas duas telas sem mudar o card. 7) Health Connect e estatísticas (item 3).

Verifique em loop: compile, rode no aparelho, tire screenshot de cada estado de screens/, compare com o protótipo, corrija. Rode os testes sugeridos.

NÃO mude: layout do card, ordenação, keys, testTags, clique atual do card, regras de competição online. Em dúvida sobre o treino de plano, pergunte ao dono antes de apagar o treino do calendário.
