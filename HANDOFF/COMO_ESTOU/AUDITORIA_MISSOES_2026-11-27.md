# ELITE — revisão das missões online, 27/11/2026

## 1. Alcance e entrega

Revisão dos relatos de abandono por inatividade, execução com tela bloqueada, retomada da corrida e inscrição às 21h em MS. Foram examinados o serviço Android, persistência da sessão, navegação, presença, relógio, filtros GPS, chegada, regras publicadas, índices, dados recentes de MS e integração do robô de ranking.

O projeto é `aisler-runner`, banco `(default)`, região `southamerica-east1`. O plano Blaze está ativo. O Firebase CLI não encontrou Cloud Functions implantadas na consulta desta revisão. Ativar o plano não publica as funções do repositório.

- **Publicado:** correção das regras do Firestore.
- **Corrigido no Android:** inatividade, retomada, serviço com tela apagada, notificação, preservação da sessão e proteção da troca de UF.
- **Validação:** APK de depuração compilado e testes locais aprovados. Nenhuma release de produção foi publicada nesta revisão.
- **Histórico:** nenhuma chegada, desistência ou pontuação foi reescrita.
- O foco foi competição online. Este documento não certifica ausência de bugs em todas as funções do aplicativo.

## 2. Causas e correções

| Problema | Evidência encontrada | Correção |
|---|---|---|
| Expulsão de um corredor que pode estar em movimento | O serviço media tempo desde o último movimento GPS aceito e abandonava após 10 minutos, sem diferenciar falta de sinal de imobilidade | Exigir 15 minutos de leituras confiáveis, contínuas e estacionárias; lacuna maior que 30s ou leitura inválida interrompe a evidência |
| Retorno bloqueado sem colegas presentes | O botão reutilizava os requisitos de nova largada | Quem já iniciou, não concluiu e não desistiu pode solicitar retomada sem renovar a presença dos outros atletas |
| Retorno pela notificação não recuperava a prova | A largada elimina as preferências da sala de espera, mas a navegação dependia delas | Recuperar também pela sessão persistida da corrida, conferindo o UID |
| GPS não retomava após recriação do processo | O sinalizador de GPS vinha de estado em memória | Sessão restaurada de competição solicita GPS e reinstala o monitor e listener |
| Relógio dependente da tela aberta | A renovação periódica estava no ViewModel | O serviço também renova a amostra do servidor e repete após timeout |
| Sala MS 21h negada | A regra publicada excluía 01h UTC, correspondente às 21h de MS | Validar a faixa local de 02h a 21h conforme a UF |
| AL ausente | O mapeamento do app e a regra não incluíam AL | Incluir AL com `America/Maceio` nos dois lugares |
| Sala desaparecia antes do limite do servidor | Status usava 60s, enquanto o servidor aceita cinco minutos | Alinhar o status à janela de cinco minutos |
| Sessão podia desaparecer ao mudar a autenticação | Reset visual apagava também preferências persistidas | Separar desconexão dos listeners da exclusão da sessão; outra conta não pode retomar a prova |
| Risco de reiniciar corrida concluída | Restauração genérica de registros Room | Conferir o treino associado à sessão e descartar o registro ativo quando a chegada já foi confirmada |
| Registro ativo podia sobreviver ao encerramento | Limpeza assíncrona podia ser cancelada junto com o serviço | Concluir limpeza local mesmo durante o encerramento, limitada ao ID do treino encerrado |
| Pausa pela notificação interrompia a competição | A notificação comum disponibilizava pausa | Retirar pausa da competição, cujo relógio oficial não pausa; restaurar sem pausa as sessões antigas |
| Troca de UF durante a prova | As regras exigem UF do perfil igual à da participação | Pedir conclusão ou saída da competição antes de mudar a UF, explicando o motivo |

### Execução com tela bloqueada

O serviço já declara tipo de serviço de localização, permissões e notificação permanente. Foi adicionada uma trava parcial de CPU durante a competição, limitada a três horas e liberada no encerramento ou destruição do serviço. Ela ajuda o ticker e a sincronização com a tela apagada, com consumo adicional de bateria.

O Android ainda pode encerrar o processo, principalmente por ação do usuário ou restrição do fabricante. A restauração aproveita os dados persistidos. Não é possível reconstruir fielmente coordenadas que o aparelho deixou de coletar.

### Política de inatividade

[CompetitionInactivity.kt](../../app/src/main/java/com/elite/sch/app/tracker/CompetitionInactivity.kt) recebe o resultado do filtro GPS:

1. Movimento aceito interrompe o período parado.
2. Deslocamento abaixo do limiar do filtro, com fix confiável, contribui para o período estacionário.
3. GPS ruim, ponto inválido ou lacuna na coleta deixam de comprovar imobilidade.
4. Quinze minutos de evidência estacionária, com fix recente, encerram a prova pelo fluxo comum de parada e preservam a tentativa de envio de desistência.

A política é conservadora: oscilação do GPS pode atrasar o abandono de alguém realmente parado. Ausência de sinal, sozinha, não causa abandono.

## 3. Firebase de produção

### Regras

Publicação concluída em **27/11/2026 às 21:07:54 UTC**, ou **17:07:54 em MS**. Ruleset: `19512f2b-b5db-4649-90cd-52a4eb2c5c5b`.

Uma nova leitura da API confirmou igualdade entre o conteúdo ativo e o [arquivo local](../../firestore.rules). Foram preservados ajustes já existentes em produção: entrada até cinco minutos após largada, presença válida por 90 segundos e testemunha de largada que já iniciou a prova.

### Amostra de dados

Foram examinados **33 documentos de missão de MS nos três dias anteriores à consulta**, com **36 participações**:

- 2 chegadas concluídas;
- 31 desistências registradas;
- 3 participações sem chegada/desistência;
- nenhum desacordo entre `playerCount` e quantidade de documentos de participantes nessa amostra;
- 5 desistências entre 10 e 11 minutos após o início individual.

Esses horários são compatíveis com o temporizador antigo, mas não comprovam que o atleta estava correndo. Os documentos não registram o motivo da desistência nem toda a sequência de GPS. Portanto não houve reversão em massa nem criação de resultados presumidos.

`playerCount` conserva as participações após a largada: não representa somente atletas ainda correndo ou conectados. `readyAt` indica presença de sala; `lastUpdatedAt` indica envio de progresso. Nenhum deles comprova sozinho movimento físico.

As salas consultadas usam UF MS, `America/Campo_Grande` e timestamp absoluto. **21h de MS corresponde a 01h UTC do dia seguinte.**

### Índices e ranking

O índice de missões por `state`, `distanceKm`, `startsAt` está `READY`. Também foram observados índices de ranking disponíveis. Não foi necessário apagar dados ou recriar índices para corrigir a sala de 21h.

O [robô no GitHub](https://github.com/nefkity189/elite-ranking-robot/actions) apresentou execuções agendadas concluídas com sucesso, e há missões com `rankingProcessedAt`. O [workflow publicado](https://github.com/nefkity189/elite-ranking-robot/blob/main/.github/workflows/ranking.yml) declara `*/5 * * * *`. Isso não comprova pontualidade: a lista consultada mostrou somente 14 execuções acumuladas desde 23/11.

A [cópia local do processador](../ranking-robot/ranking-robot/ranking-robot/scripts/update-ranking.mjs) espera a conclusão/desistência dos participantes ou aproximadamente 3h10 após a largada para fechar uma missão. Parte da demora pode vir dessa política. A cópia local não foi tratada como prova de igualdade com todo o código remoto.

## 4. Fluxo esperado

1. Login Google fornece o UID; o perfil fornece a UF.
2. O app consulta missões da UF e apresenta os horários no fuso configurado.
3. A inscrição altera participante e contador em transação.
4. A largada exige presença e autorização das regras do servidor.
5. O serviço coleta GPS, persiste andamento para recuperação e envia progresso ao Firestore.
6. Bloquear a tela ou perder conexão não comprova inatividade física.
7. Ao voltar, a sessão e seu treino são recuperados sem criar uma nova distância inicial para a mesma prova.
8. A chegada persiste uma tentativa, envia a transação e aguarda confirmação; uma chegada confirmada encerra o rastreamento.
9. A premiação usa histórico por missão para impedir pontos duplicados.

O relógio de autorização permanece `request.time` no Firestore. O aplicativo apresenta uma estimativa baseada no timestamp do servidor e relógio monotônico. Alterar manualmente a hora do celular não altera as regras de autorização.

## 5. Testes realizados

- Reproduzida rejeição da sala MS 21h antes da alteração.
- **324 verificações de agenda aprovadas:** 27 UFs × três distâncias × quatro horários; 02h/21h permitidos e 01h/22h negados.
- **17 verificações de regras aprovadas:** relógio, largada, sessão, desistência, evidência da chegada, privacidade da rota e preservação do vencedor.
- Testes Android de GPS, inatividade, retomada, janela de entrada e relógio monotônico, mais compilação de depuração: **BUILD SUCCESSFUL**.
- `node --check functions/index.js` aprovado.
- `adb devices -l` não encontrou aparelho ou emulador conectado. Não houve teste físico com tela bloqueada nesta sessão.

As regressões estão em [agenda](../../functions/tests/competition.schedule.test.mjs), [inatividade](../../app/src/test/java/com/elite/sch/app/tracker/CompetitionInactivityTest.kt) e [retomada](../../app/src/test/java/com/elite/sch/app/ui/competition/CompetitionResumeTest.kt).

## 6. Cloud Functions

Foi removido do [código local](../../functions/index.js) o agendador inativo `removeInactiveRunners`. Ele considerava um timestamp antigo de movimento sem comprovar coleta contínua, podia atingir participantes concluídos, decrementava o contador e usava lote sem limite por quantidade de jogadores. Como não estava implantado, não é a causa dos abandonos atuais. A remoção evita implantar esse comportamento futuramente.

Nenhuma função foi publicada nesta revisão. **Não implantar todas as funções locais indiscriminadamente:** a limpeza antiga de missões ainda requer revisão de preservação do histórico e ordem de processamento do ranking. Há risco de sobrescrever campos com valores padrão e remover evidências antes de auditoria. Essas rotinas permaneceram inativas.

Com Blaze, é possível migrar a pontuação para processamento por evento de chegada no Firebase. Essa migração precisa manter o mesmo histórico/transação de premiação e coordenar app e robô para impedir prêmios duplicados; não foi incluída nesta correção dos incidentes principais.

## 7. Limites e riscos restantes

- As regras limitam progresso e chegada a três horas após a largada. Uma chegada pendente enviada somente depois disso pode ser rejeitada; esta revisão não removeu esse limite.
- Recuperação depende da mesma instalação. Reinstalação ou outro aparelho não recuperam a rota local nem autorizam substituir a sessão anterior.
- A rota completa continua em Room. A nuvem recebe uma janela privada de até cinco pontos, não o percurso integral; não há recuperação integral da rota em caso de perda do aparelho.
- Filtros e limites de velocidade/progresso não constituem validação completa contra APK adulterado. O release examinado não instala um provedor de App Check de produção; ativar enforcement sem preparar o APK pode bloquear usuários.
- Cada UF usa um fuso representativo. Municípios em outro fuso dentro do mesmo estado não têm seleção própria nessa modelagem.
- A proteção de execução precisa de teste em aparelhos reais, incluindo restrições de bateria dos fabricantes.
- Não foram auditados nesta etapa todos os treinos, pagamentos, site, backups, retenção de dados ou recuperação de conta.

## 8. Teste de campo para liberar uma versão

Com dois aparelhos reais, contas distintas e APK contendo estas correções:

1. Inscrever ambos em MS às 21h e confirmar os documentos no servidor.
2. Iniciar, bloquear as telas por mais de 15 minutos e continuar em movimento; verificar envio de progresso e ausência de desistência automática.
3. Desligar a internet por alguns minutos, continuar correndo e reconectar; verificar distância preservada e retomada do envio.
4. Encerrar o processo e voltar na mesma instalação/conta; retomar pela notificação ou sala.
5. Parar fisicamente por 15 minutos com GPS confiável e contínuo; verificar o abandono esperado.
6. Concluir, conferir chegada no servidor e encerramento da notificação/GPS.
7. Conferir exatamente uma premiação no histórico e nos pontos da temporada.

Registrar versão do APK, aparelho, missão e horários em cada falha. Os históricos antigos sem motivo de abandono não permitem determinar a causa individual de todos os relatos.
