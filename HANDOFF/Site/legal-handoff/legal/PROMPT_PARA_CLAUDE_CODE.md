Pasta: `HANDOFF/legal/` (leia `SPEC.md`, `ANALISE_STRAVA_vs_ELITE.md` e veja `screens/*.png`). Stack: site estático no Firebase Hosting (projeto `aisler-runner`, plano Spark, domínio `elitesch.web.app`) e app Android Kotlin/Compose (`com.elite.sch.app`).

Tarefa em 3 partes, nesta ordem.

Parte 1, site
1. Copie tudo de `site-novo/` para a pasta pública `site/`, sobrescrevendo `index.html`. Não copie `build_legal.py`.
2. Substitua `{{RESPONSAVEL}}` e `{{EMAIL_CONTATO}}` pelos valores que eu informar. Se eu ainda não tiver informado, pare e pergunte. Depois rode `grep -rn "{{" site/` e confirme que não sobra nada.
3. Confira `firebase.json` (cabeçalhos, `ignore`, `cleanUrls`) para que os 7 arquivos novos sejam servidos e `termos.html` e `privacidade.html` continuem nos mesmos endereços, pois o app os abre.
4. Renderize cada página em 393x851 e 1280x900, abra os PNGs, confira overflow horizontal, o sumário no mobile e o rodapé do `index.html`. Compare com `screens/`.
5. Pergunte antes de `firebase deploy --only hosting --project aisler-runner`.

Parte 2, app (mudanças pequenas)
Siga a seção 10 do `SPEC.md`, itens 1, 2 e 4. Reaproveite componentes existentes (`PrivacyActionRow`, `EliteDialog`, tema `Olive/Line/Card`). Não altere lógica de competição, backup, rotas nem banco. Rode `./gradlew testDebugUnitTest` e `assembleDebug`, instale e tire screenshot da tela Privacidade e da tela de login para comparar.

Parte 3, exclusão de conta (só depois de eu aprovar o plano)
Item 3 da seção 10. Mostre antes o plano e as mudanças necessárias em `firestore.rules`. Não habilite Blaze, Functions ou Storage.

Não mude o design do site, não leia nem imprima `google-services.json`, não adicione analytics. No fim, entregue relatório do que foi verificado em aparelho real e do que não foi.
