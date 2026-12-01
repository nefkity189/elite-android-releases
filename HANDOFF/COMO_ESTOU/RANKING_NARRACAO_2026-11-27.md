# Ranking e narração — 27/11/2026

## Publicado

Firebase aisler-runner: função scoreCompetitionFinish ativa em southamerica-east1, geração 2, Node.js 22. Dispara na criação de missions/{missionId}/finishRequests/{uid}, sem executar a cada envio de GPS. Configuração: mínimo zero, máximo cinco instâncias, concorrência 40, 256 MiB, timeout 60 segundos. Limite de instâncias não estabelece teto de gastos.

Regras publicadas bloqueiam autopremiação pelo celular. Solicitações de chegada correspondem à conclusão e evidência GPS gravadas atomicamente. Seis índices de ranking por temporada, distância e estado estão prontos.

O robô GitHub permanece ativo com cron */5 * * * *. Seu agendamento pode atrasar. Recebeu o mesmo validador da função no commit 6a465a1a5dc474f4190ce3aadba80dfb46cf1dda. [Simulação 15 aprovada](https://github.com/nefkity189/elite-ranking-robot/actions/runs/46074244326), sem modificar pontos.

## Política e escala

Rankings separados usam elo25, elo5 e elo10. Elo agregado permanece para compatibilidade. Consultas globais e estaduais mostram até 30 atletas com pontos positivos por categoria/temporada. Não atribuem posição inventada fora dessa lista.

[Validador compartilhado](../../functions/score-finish.js): verifica missão, conclusão, tempo, distância, temporada, sessão, estado, GPS e outro participante que iniciou. Vencedor recebe 30 pontos; demais concluintes válidos, 20. Histórico único por usuário/missão impede duplicação inclusive em concorrência com o robô. Premiação nova usa aproximadamente sete leituras e três gravações, além da solicitação; transações repetidas podem consumir mais. Evento já premiado encerra após leitura do histórico.

Consulta real: 2,5K retornou dois pontuados (80 e 30); 5K/10K sem pontuados. Nenhum prêmio foi fabricado. Evento real de chegada anteriormente premiada produziu already_scored na função implantada, sem crédito duplicado.

## Android — precisa instalar APK atualizado

Rankings, resultado e compartilhamento usam a categoria selecionada. Consultas de ranking param quando suas telas não estão visíveis.

Serviço recebe a missão na partida e inicia o placar que alimenta a voz. Manifesto permite descobrir TTS. Voz portuguesa local preferida quando disponível; não usa API paga. Cada 500 metros anuncia situação provisória, restante e diferença aproximada conforme dados recentes. Líder ouve diferença para segundo; chegada de adversários tem anúncio próprio. O segundo continua segundo após o vencedor concluir. Marcos somente são consumidos quando a fala é aceita.

Inscrição prepara serviço em primeiro plano e alarmes. Exige GPS preciso habilitado e autorização de alarme exato antes da confirmação. Serviço aguarda, acompanha presença, anuncia contagem e usa o mesmo iniciador da tela, validado pelo servidor, para começar em segundo plano. Alarmes monotônicos evitam depender de alterações no relógio do telefone. Vigília de CPU limitada à proximidade da largada e corrida; sem coleta antecipada do trajeto.

## Verificação

- Compilação debug aprovada; [APK debug](../../app/build/outputs/apk/debug/app-debug.apk).
- 48 testes Android passaram: ranking, comentários, retomada, inatividade, alarmes e relógio.
- 21 verificações de regras Firestore passaram no emulador.
- Testes de pontuação nas três distâncias, rejeições e concorrência função/robô passaram; seis eventos simultâneos não duplicaram prêmio.
- Índices e consultas conferidos na produção; função confirmou evento real; robô passou na simulação.
- Nenhuma nova release pública de APK nesta etapa.

## Limites

Sem aparelho Android conectado: falta teste real com dois celulares, tela bloqueada, Bluetooth, largada, 500 metros, vencedor, reconexão e encerramento do serviço. TTS português instalado e volume adequado são necessários. Forçar parada, revogar permissões ou restrições do fabricante podem impedir execução.

GPS enviado é uma janela de evidências, não auditoria completa de trajeto nem garantia contra fraude. Estado vem do perfil. Placar ainda observa participantes da sala: medir leituras antes de prometer salas ilimitadas. Blaze cobra por uso; máximo de instâncias não é teto financeiro. Outras funções antigas de limpeza/temporada não foram implantadas automaticamente.

## Correção posterior — APK 1.0.41

O bloqueio “Conclua ou abandone” podia sobreviver localmente mesmo após a desistência no servidor. Inscrição e largada agora conferem missão e participante no servidor e liberam sessões concluídas, retiradas, inexistentes ou expiradas. Evidências de chegada pendente são arquivadas localmente antes da liberação. Abandono idempotente e permitido para o proprietário após troca da UF.

Função closeExpiredCompetitions publicada: agenda de cinco minutos, máximo de uma instância, concorrência um, zero instâncias mínimas e até mil participantes por execução. Cursor em maintenance/competitionCleanup evita reler todo o histórico. Encerra inscrições sem chegada após o limite existente de três horas, sem excluir resultados nem pontos. Ausência de rede não equivale a imobilidade. Quinze minutos de imobilidade contínua confirmada por GPS continuam sendo tratados no serviço do aplicativo.

Dez testes Android e 22 verificações de regras passaram. Teste do encerramento preservou corrida no prazo, vencedor e pontos, validando repetição e cursor. Execução em produção confirmada. Das 27 participações auditadas da conta solicitada: três chegadas preservadas, 24 desistências/encerramentos e nenhuma aberta nesse conjunto.
