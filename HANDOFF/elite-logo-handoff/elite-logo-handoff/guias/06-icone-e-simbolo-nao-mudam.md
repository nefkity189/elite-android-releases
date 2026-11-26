# 06 - Ícone do app e símbolo "E" sozinho (NÃO mudam) + ícone da notificação (opcional)

O desenho do "E" foi mantido. Onde o símbolo aparece sozinho (ícones pequenos, onde uma palavra inteira não cabe), ele continua igual. Não aplique patch aqui.

## Não mudam
| Onde | Arquivo | Detalhe |
|---|---|---|
| Ícone do launcher (adaptativo) | `res/mipmap-anydpi-v26/ic_launcher.xml` e `ic_launcher_round.xml` | fundo `ic_launcher_background` (radial `#262B1A` para `#0A0B09`) + `ic_launcher_foreground` ("E" osso `#ECE8DA` + barra vermelha `#D12B2B`, 108dp) |
| Ícone temático (monocromático, Android 13+) | mesmo XML, tag `<monochrome>` | usa `ic_launcher_foreground` |
| PNGs antigos do launcher | `res/mipmap-*/` | sem alteração |
| Barra de navegação inferior (item central) | `ui/components/RunnaBottomNav.kt` ~270 | `ic_elite_blade` 26dp, sem tint, sobre fundo radial |
| Perfil / Configurações | `ui/components/SettingsComponents.kt` ~162 | `ic_elite_mark` sobre o quadrado de fundo radial |
| Rótulo pequeno da competição | `ui/screens/competition/CompetitionFlowScreen.kt` 729 | `EliteSymbol` 14dp (`useBlade = true`) |
| `MainActivity.kt` 1245 | `EliteSymbol(...)` | sem alteração |
| Splash do sistema (Android 12+) | `res/values/themes.xml` > `ic_splash_empty` | vazia de propósito; a splash do app assume |
| Componente `EliteSymbol` | `ui/components/EliteComponents.kt` ~337 | continua existindo; só o `EliteLogo` deixou de usá-lo |

Regra: o símbolo "E" sozinho vale para tamanhos em que o wordmark ficaria abaixo de 72dp de largura. Nunca coloque o símbolo ao lado do wordmark (o "E" apareceria duas vezes).

## Opcional: ícone da notificação de corrida (patch 10)
Hoje: `RunTrackingService.kt` ~1137 usa `.setSmallIcon(R.drawable.ic_app_logo)`, e `ic_app_logo.xml` desenha um "A" aberto (um traço em V invertido com travessa), de um logotipo antigo; não tem relação com o "E".
Proposta: `ic_stat_elite.xml` (arquivo novo, silhueta do "E" em uma cor só, 24dp; o Android pinta de branco/cinza) e a troca de uma linha: `.setSmallIcon(R.drawable.ic_stat_elite)`.
Como: copie `novos-arquivos/app/src/main/res/drawable/ic_stat_elite.xml` (já veio no passo 1 do `00-LEIA-PRIMEIRO.md`) e aplique `patches/10-OPCIONAL-RunTrackingService-icone-notificacao.patch` (o arquivo é CRLF; o patch respeita). Se não quiser mudar a notificação, apague o `ic_stat_elite.xml` e ignore o patch.
Conferir: inicie uma corrida e puxe a barra de notificações: o ícone pequeno deve ser a silhueta do "E", sem quadrado cinza.

## Drawables antigos
`ic_elite_symbol.xml`, `ic_elite_shield.xml`, `ic_elite_clock.xml`, `ic_elite_trend.xml` não têm uso no código que vi. Deixe como estão; remova depois, com `grep`, se quiser enxugar.
