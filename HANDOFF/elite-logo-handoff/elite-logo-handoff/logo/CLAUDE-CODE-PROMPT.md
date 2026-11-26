Use a skill **html-to-compose**.

Pasta do layout: `logo/` (contém `screen.html`, `HANDOFF.md`, `states.json`; arquivos novos em `../novos-arquivos/`, patches em `../patches/`).
Projeto Android: a raiz do projeto Elite (`com.elite.sch.app`). Telas: splash (`EliteSplash.kt`), boas-vindas (`WelcomeScreen.kt`) e o componente `EliteLogo` (`EliteComponents.kt`). As fases 5 e 6 (cabeçalhos e cartões) só depois que as fases 1 a 4 estiverem aprovadas.

1. Rode o preflight da skill e me diga se faltar algo (Chromium, emulador, fontes). Não escreva código antes de resolver.
2. Renderize o HTML com `--fonts-dir app/src/main/res/font` e **abra os PNGs**; meça com `inspect_dom.py`.
3. Copie os arquivos de `../novos-arquivos/app/` para o projeto (drawables em `res/drawable/`, Kotlin em `ui/components/`). Compile antes de seguir (o Kotlin não foi compilado pelo designer).
4. Siga a tabela **Mudanças** do HANDOFF.md na ordem. Animações: tabela **Motion**, linha por linha.
5. Compile, rode no emulador (393dp), capture, compare com `diff_images.py` e `compare_bounds.py`; repita até a seção **Aceitação**.
6. Entregue o relatório com prints antes/depois, números do diff, checklist de animações e **desvios conhecidos**.

Não altere o desenho do "E" (símbolo, ícone do app, barra inferior). Não altere o design nem adicione elementos que não estejam no HTML. Se algo estiver ambíguo ou faltar arquivo, pergunte antes de codar.
