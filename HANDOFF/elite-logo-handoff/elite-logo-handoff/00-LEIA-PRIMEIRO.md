# Elite - pacote de handoff do logotipo v2

O "E" inclinado com a barra vermelha não mudou. Ele agora é a primeira letra da palavra ELITE, e as letras L, I, T, E foram redesenhadas com a mesma construção (inclinação de 12°, haste de 10,2, barras de 9, tudo em vetor). Acabou o "E" do símbolo mais o "ELITE" em fonte Stencil: é um logotipo só.

## O que tem em cada pasta
| Pasta / arquivo | Para quê |
|---|---|
| `guias/01` a `guias/07` | Um guia por logotipo: o que é, onde fica no app, como colocar, antes e depois, como conferir |
| `logo/` | Pacote layout-handoff da prancha do logotipo (`screen.html`, `HANDOFF.md`, `states.json`, prompt do Claude Code) |
| `splash/` | Pacote layout-handoff da splash inteira, com a barra de 0 a 100% e o corredor (que NÃO mudam) |
| `patches/` | 9 arquivos: 8 patches (02 a 09) e 1 opcional (10), um por arquivo do app. Aplicados e testados em cópia limpa do seu `src.zip` |
| `novos-arquivos/app/` | Arquivos novos, já na estrutura do projeto: `EliteWordmark.kt`, `ShareCardWordmark.kt`, 2 drawables do wordmark e `ic_stat_elite.xml` (opcional) |
| `assets/` | SVG (site, README) e PNG 1520 x 384 (osso, tinta, monocromático) |
| `previews/` | Imagens de referência: construção, tamanhos, quadros da splash, prancha |

## Todos os logotipos e o que acontece com cada um
| # | Onde aparece | Arquivo no app | Muda? | Patch | Guia |
|---|---|---|---|---|---|
| 1 | Logotipo principal (definição) | `EliteWordmark.kt` (novo) | novo | cópia | 01 |
| 2 | Splash (com barra 0 a 100%) | `ui/components/EliteSplash.kt` | só o bloco do logotipo | 02 | 02 |
| 3 | `EliteLogo`: Login, Meta (`GoalScreen`), `CompetitionBrand` | `ui/components/EliteComponents.kt` | sim | 03 | 03 |
| 4 | Boas-vindas | `ui/screens/WelcomeScreen.kt` | sim | 04 | 03 |
| 5 | Privacidade e dados | `ui/screens/PrivacyDataScreen.kt` | sim | 05 | 04 |
| 6 | Pré-visualização do cartão | `ui/screens/ShareCardPreviewScreen.kt` | sim | 06 | 04 |
| 7 | Miniatura do resumo do treino | `ui/screens/WorkoutSummaryScreen.kt` | sim | 07 | 04 |
| 8 | Cartões de compartilhamento (2) | `ui/components/ShareCardGenerator.kt` | sim | 08 | 05 |
| 9 | Cartão da competição | `ui/components/CompetitionShareCardGenerator.kt` | sim | 09 | 05 |
| 10 | Ícone do app, barra inferior, Perfil, "E" pequeno | launcher, `RunnaBottomNav.kt`, `SettingsComponents.kt` | NÃO | nenhum | 06 |
| 11 | Ícone da notificação de corrida | `service/RunTrackingService.kt` | opcional | 10 | 06 |
| 12 | Site e README | `assets/` | arquivos prontos | nenhum | 07 |

## Ordem de execução (fases)
1. **Preflight e arquivos novos.** Copie `novos-arquivos/app/` para a raiz do projeto (mantendo as pastas) e compile. Nada muda na tela ainda.
2. **`EliteLogo`** (patch 03). Compile e abra Login, Meta e Competição para ver o logotipo novo.
3. **Splash** (patch 02). Leia `guias/02-splash.md` antes: a barra 0 a 100% e o corredor não podem mudar.
4. **Boas-vindas** (patch 04).
5. **Cabeçalhos dentro do app** (patches 05, 06, 07).
6. **Cartões de compartilhamento** (patches 08, 09). Gere um cartão de cada tipo e confira.
7. **Limpeza e opcional.** Patch 10 (notificação). Remover `EliteLogoFont`/`EliteStencilFont` só se `grep` não achar mais usos.

## Como aplicar os patches (PowerShell, na raiz do repositório)
```powershell
# 1) arquivos novos
Copy-Item -Recurse -Force .\elite-logo-handoff\novos-arquivos\app\* .\app\

# 2) conferir antes de aplicar (não altera nada)
git apply --check --ignore-whitespace .\elite-logo-handoff\patches\03-EliteLogo-em-EliteComponents.patch

# 3) aplicar
git apply --ignore-whitespace .\elite-logo-handoff\patches\03-EliteLogo-em-EliteComponents.patch
```
Repita para cada patch. Se o `git apply` reclamar (final de linha CRLF do Windows ou arquivo que você já mexeu), não force: faça à mão seguindo o "Depois" do guia daquele logotipo.
Os caminhos dentro dos patches começam em `app/src/main/...`. Se o seu módulo tiver outro nome, use `git apply -p1 --directory=<seu-modulo>` ou ajuste à mão.

## Regras que valem em todo o pacote
- Não redesenhar o "E". Não aplicar `skew`, `rotate` nem `graphicsLayer` no logotipo: a inclinação já está nas coordenadas.
- A barra vermelha só é vermelha. Versão monocromática = a mesma cor nos dois parâmetros (`bone` e `red`).
- Largura mínima do wordmark: 72dp. Abaixo disso, use só o símbolo "E". Exceção: a miniatura do resumo do treino (30dp).
- Não mexer na barra de carregamento, no corredor, na porcentagem, em `T_HOLD`, em `isReady` nem na saída da splash.
- Não misturar versões antiga e nova na mesma tela.

## O que foi verificado e o que não foi
Verificado: a geometria (desenhada por código e renderizada), os protótipos HTML (renderizados, quadros da splash conferidos: 22%, 51%, 77% e 100% da barra em 600, 1200, 1800 e 2500ms), o linter da skill (0 erros nos dois pacotes) e os patches (aplicados em cópia limpa do `src.zip`; o resultado é idêntico aos arquivos modificados; chaves e parênteses balanceados).
NÃO verificado: compilação e execução no Android (não há SDK nem emulador neste ambiente). O Kotlin novo pode precisar de pequenos ajustes de import ou nome. O Claude Code, com o `CLAUDE-CODE-PROMPT.md` de cada pasta, faz o laço de compilar e comparar.
