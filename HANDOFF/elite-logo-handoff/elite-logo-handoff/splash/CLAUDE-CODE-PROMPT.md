Use a skill **html-to-compose**.

Pasta do layout: `splash/` (contém `screen.html`, `HANDOFF.md`, `states.json`). Arquivos novos em `../novos-arquivos/`, patches em `../patches/`.
Projeto Android: a raiz do projeto Elite (`com.elite.sch.app`). Tela: `EliteSplash` (`app/src/main/java/com/elite/sch/app/ui/components/EliteSplash.kt`).

1. Rode o preflight da skill e me diga se faltar algo (Chromium, emulador, fontes). Não escreva código antes de resolver.
2. Renderize o HTML com `--fonts-dir app/src/main/res/font` e **abra os PNGs**; meça com `inspect_dom.py`.
3. Copie `EliteWordmark.kt` de `../novos-arquivos/` para `ui/components/` e compile. Depois aplique `../patches/02-EliteSplash.patch` (`git apply --ignore-whitespace`; se falhar, faça à mão seguindo a tabela **Mudanças**) e compile de novo (o Kotlin não foi compilado pelo designer).
4. Siga a tabela **Motion**, linha por linha.
5. **A barra de carregamento de 0 a 100%, o corredor CORRENDO (ciclo de 0,6s, não deslizando), a porcentagem, `T_HOLD`, `isReady` e a saída NÃO podem mudar.** Confira que o diff do arquivo não toca em `loadPct`, `SmallRunner` (nem `kf4`, `swing`, `THIGH`, `SHIN`, `rot`), no `cycle` (`rememberInfiniteTransition`) nem no bloco da barra. No aparelho, as pernas e os braços do corredor têm que alternar durante todo o carregamento (veja `../previews/corredor-ciclo.png`).
6. Compile, rode no emulador (393dp), capture os quadros de `states.json`, compare com `diff_images.py` e `compare_bounds.py`; repita até a seção **Aceitação**. Confira 22%, 51%, 77% e 100% em 600, 1200, 1800 e 2500ms.
7. Entregue o relatório com prints antes/depois, números do diff, checklist de animações e **desvios conhecidos**.

Não altere o design nem adicione elementos que não estejam no HTML. Se algo estiver ambíguo, pergunte antes de codar.
