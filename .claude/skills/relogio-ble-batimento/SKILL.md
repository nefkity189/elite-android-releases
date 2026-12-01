---
name: relogio-ble-batimento
description: Roteiro fechado para adicionar ao app ELITE a leitura de batimentos de um novo relógio ou pulseira, a partir do APK do app oficial que conecta nele (HryFine, Garmin Connect, Mi Fitness, etc.). O usuário só informa o caminho do APK. A skill decompila com a skill reverse-engineer-anything (REA) ou JADX, documenta protocolos e modelos, implementa o canal novo SEM alterar os relógios que já funcionam, valida checksum e data das amostras e entrega um relatório. Use sempre que o usuário disser "adicionar relógio", "conectar relógio/pulseira no ELITE", "ler batimentos de outro relógio", "decompilar o app do relógio" ou informar o caminho de um APK de relógio, mesmo sem citar esta skill.
---

# Relógio BLE → batimentos no ELITE

Este roteiro repete, sem o usuário precisar explicar nada, o fluxo que funcionou
com o HryFine / TF2 Pro: decompilar o app oficial do relógio, entender o
protocolo e implementar a leitura de batimentos no ELITE.

**Entrada do usuário:** o caminho do APK do app que conecta no relógio.
Se não vier, pergunte uma única vez e só isso. O projeto ELITE é o diretório
de trabalho atual; só pergunte se não achar `HeartRateSensor.kt`.

## Regras travadas (valem durante todo o roteiro)

1. **Faça só o que está neste roteiro.** Sem melhorias, refatorações, correções
   de outros assuntos, atualização do app, backup, UI ou qualquer outra coisa.
   Se notar outro problema, anote em "Observações (não corrigidas)" no
   relatório final e siga em frente.
2. **Não quebre o que funciona.** O canal padrão `0x180D` e o canal HryFine
   (`HryFineProtocol.kt`) não podem mudar de comportamento. Mudanças são
   **aditivas**: arquivo novo para o protocolo novo e o mínimo de linhas no
   `HeartRateSensor.kt` para registrá-lo. Nunca remova nem afrouxe um filtro
   de scan existente; só acrescente condições.
3. **Não edite testes existentes.** Só adicione testes novos. Os testes que já
   existiam precisam continuar passando sem modificação.
4. **Não pergunte nem peça testes com relógio real.** O resultado vale pela
   análise estática e pelos testes unitários. O relatório diz isso com clareza
   (veja "Honestidade do relatório").
5. **Sem subagentes e sem delegar tarefas.** Trabalhe sozinho, em ordem.
6. **Se o usuário disser "pare", pare** e não faça mais nenhuma chamada.
7. **Não invente.** Campo, comando ou modelo que não aparece no código
   decompilado fica como "não encontrado". Nunca preencha por palpite.
8. **Reescreva, não copie.** Implemente o protocolo observado com código
   próprio; não cole código decompilado no ELITE.
9. **Pare e avise** se o protocolo exigir autenticação, chave secreta ou
   criptografia de pareamento que só o app oficial tem. Não tente contorná-la.
   Entregue o que foi documentado até ali e explique o bloqueio.

## Roteiro

### Passo 1: Preparar (sem alterar nada)
- Confirme que o APK existe e que `git status` está limpo. Se houver mudanças
  não commitadas do usuário, **pare e peça para commitar**. Crie uma branch
  `relogio/<nome-do-app>`.
- Leia `HeartRateSensor.kt` e os arquivos `*Protocol.kt` da pasta `service`.
  Anote: como o scan decide aceitar um dispositivo, como o canal é escolhido
  em `onServicesDiscovered` e como `HryFineProtocol` valida quadros.
- Rode os testes existentes da pasta `service` e guarde o resultado como
  **linha de base**. Se não for possível rodar (sem Gradle/JDK), registre isso
  no relatório e continue.

### Passo 2: Decompilar
- Use a skill `reverse-engineer-anything` (ferramentas
  `inspect_android_package`, `search_android_classes`,
  `inspect_android_class`, `inspect_android_method`,
  `trace_android_references`). Se o servidor REA não estiver disponível,
  use JADX (GUI ou headless) sobre o mesmo APK.
- Busque, nesta ordem: UUIDs de serviço e características GATT; classes que
  montam comandos (`byte[]`); classe que recebe notificações; cálculo de
  checksum/CRC; campo de batimento e de data/hora; comandos de medição manual
  e automática; lista de modelos ou prefixos de nome que o app aceita.
- Para cada achado, guarde a **evidência** (classe e método).

### Passo 3: Documentar
Crie `docs/protocolos/<nome-do-app>.md` com o modelo em
[references/modelo-protocolo.md](references/modelo-protocolo.md): serviços e
características, formato do quadro, checksum, data/hora, comandos, ACK, modo
de leitura (contínuo, por solicitação ou automático por ciclo), **tabela de
modelos** e itens não encontrados.

### Passo 4: Implementar (aditivo)
- Arquivo novo `service/<Nome>Protocol.kt`, no molde de `HryFineProtocol.kt`:
  remontagem de quadros, checksum, validação de data e faixa de bpm.
- Registro mínimo no `HeartRateSensor.kt`: reconhecer o serviço novo no scan
  e em `onServicesDiscovered`, **depois** dos canais já existentes, para que
  um relógio que já funciona continue indo pelo mesmo caminho de antes.
- Validação obrigatória em toda amostra: checksum correto; data da medição
  dentro da janela já usada no HryFine (até 10 s no futuro e até 60 s no
  passado, e mais nova que a amostra anterior) para descartar histórico
  antigo; bpm entre 30 e 250.
- Logs só com `BuildConfig.DEBUG` e tag `HryFine`. Nenhum byte de saúde em
  log de release.
- Se o app oficial mostra um nome de relógio com prefixo conhecido, aceite o
  prefixo **como condição adicional** no scan, nunca como único critério.

### Passo 5: Testar (só unitário)
- Crie `<Nome>ProtocolTest.kt` com quadros construídos a partir do protocolo
  documentado: quadro válido, checksum errado, amostra antiga, amostra no
  futuro, bpm fora da faixa, quadro fragmentado.
- Rode toda a pasta de testes `service`. Compare com a linha de base: os
  testes antigos devem passar **iguais**. Se algum falhar por causa das suas
  mudanças, desfaça o que causou e refaça de forma aditiva.

### Passo 6: Conferir o escopo
Rode `python scripts/verificar_escopo.py` na raiz do projeto. Ele lista os
arquivos alterados e falha se algum estiver fora do permitido ou se um teste
ou protocolo existente foi modificado. Corrija até passar. Sem Python, faça a
mesma conferência com `git status` e `git diff --stat`.

### Passo 7: Relatório final
Use o formato de [references/modelo-protocolo.md](references/modelo-protocolo.md),
seção "Relatório". Curto: o que foi analisado, modelos cobertos, arquivos
criados e alterados, resultado dos testes (antes e depois), observações não
corrigidas. Depois do relatório, **encerre**. Não proponha nem inicie outras
tarefas.

## Honestidade do relatório
Sem relógio real, a compatibilidade é "implementada pela análise estática e
validada por testes unitários". Nunca escreva "testado no relógio" ou
"compatível" como fato para modelos que não foram usados de verdade. O
protocolo do TF2 Pro funcionar não prova que outros modelos funcionam: o
relatório lista cada modelo com o status "estático" ou "confirmado em relógio
real" (esse último só se o usuário informar).
