# Modelos de documento

## docs/protocolos/<nome-do-app>.md

```
# Protocolo <nome do app>
APK analisado: <nome do pacote, versão, caminho>
Data da análise: <data>

## Transporte BLE
| Serviço | Característica | Função (escrita/notificação) | Evidência (classe.método) |

## Quadro
Cabeçalho, tamanho, tipo, payload, checksum (algoritmo), data/hora (formato),
campo de batimento (posição, unidade). Exemplo de quadro construído a partir
do código.

## Comandos
Medição manual, medição automática (ciclo, início/fim), parar, ACK.
Bytes e evidência. Não encontrado: <lista>

## Modo de leitura
Contínuo / por solicitação / automático por ciclo / não determinado.

## Modelos
| Modelo ou prefixo de nome | Serviço usado | Versão do protocolo | Evidência | Status |
Status: "estático" (análise + testes unitários) ou "confirmado em relógio real".

## Pontos em aberto
```

## Relatório final (máx. 1 página)

```
App analisado: ...
Modelos cobertos: <n> (todos "estático", salvo os confirmados pelo usuário)
Arquivos criados: ...
Arquivos alterados: ... (linhas adicionadas/removidas)
Testes: antes <x passam> / depois <y passam>; novos: <n>
Escopo: verificar_escopo.py = OK
Observações (não corrigidas): ...
Pendências / bloqueios: ... (ex.: autenticação exigida pelo app oficial)
```
