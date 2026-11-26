# 07 - Site, README e redes

O app abre páginas do site (`https://elitesch.web.app/`, `termos.html`, `privacidade.html`). Eu não vi o HTML dessas páginas, só os links no app, então este guia só entrega os arquivos.

| Arquivo | Uso |
|---|---|
| `assets/elite-wordmark.svg` | cabeçalho do site e README em fundo escuro (osso + barra vermelha) |
| `assets/elite-wordmark-dark.svg` | fundo claro (tinta + barra vermelha) |
| `assets/elite-wordmark-mono-bone.svg` | uma cor só (osso); recolora via CSS se precisar |
| `assets/png/elite-wordmark-1520x384.png` (+ `-dark`, `-mono-bone`) | redes sociais, apresentações; fundo transparente |

## Como colocar
- HTML: `<img src="elite-wordmark.svg" alt="Elite" height="48">`. Para um logotipo de 48px de altura use largura 190px.
- Favicon: use o símbolo "E" sozinho (não o wordmark): exporte `ic_elite_mark` com fundo `#0A0B09`. O wordmark ilegível em 32px não serve de favicon.
- README do GitHub: `<p align="center"><img src="docs/elite-wordmark.svg" width="320" alt="Elite"></p>`.
- Fundo: o wordmark osso só em fundo escuro (`#0A0B09` a `#161911`); em fundo claro use o `-dark`.

## Respeite
Área de respiro de 37,5% da altura e largura mínima de 72px. Nada de esticar, trocar o vermelho ou aplicar sombra.
