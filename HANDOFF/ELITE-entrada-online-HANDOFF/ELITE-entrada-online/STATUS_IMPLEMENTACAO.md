# Entrada online: andamento

## Implementado nesta etapa

- Classificação dos impedimentos da transação de entrada e das verificações de treino, sala e prova ativa, mantendo as condições e a ordem existentes.
- Recursos de texto do handoff e folha inferior para explicar o motivo quando a tentativa falha. O cartão permite repetir a entrada após falhas de rede ou permissão e tentar abrir a sala atual quando há outra inscrição.
- Falhas de conexão e autorização são classificadas pela exceção do Firestore. Erros desconhecidos recebem um motivo genérico.
- Quando os participantes carregados indicam abandono do usuário, a lista mostra o estado e abre o cartão correspondente. Falhas gerais da lista deixam de expor a mensagem técnica do servidor.
- Aviso global para treino ativo, outra sala ou prova aberta, calculado a partir dos dados locais; o aviso não impede por si só a entrada.
- Sinalização de sala sem corredores e entrada encerrada quando os dados locais permitem identificá-las; a transação continua responsável pela decisão de entrada.
- Avisos ao abrir a competição sem login ou sem UF, com acesso ao perfil e à escolha de estado. Aviso de rede no hub e retomada da consulta quando a rede volta.
- Ações para voltar ao treino e tentar abrir a sala da prova ativa.
- Indicação de sala lotada a partir do limite da missão; ação para atualizar uma sala inválida ou retornar à lista; aviso de sessão iniciada em outro aparelho na largada.
- Dados disponíveis nos cartões: prova e horário de abandono, largada e limite da entrada, horário e corredores da sala vazia, sala atual, vagas restantes e código de falha quando fornecido.
- Resultado encerrado tem prioridade sobre abandono. Avisos de permissões usam estado separado, pré-checagens são conservadoras, textos têm referências diretas e as ações de perfil, retomada e lista foram conectadas.
- Dados disponíveis de UF, treino em andamento e prova ativa aparecem nos cartões quando há informação para exibí-los.

## Ainda pendente

- Conferir os dados dinâmicos e a apresentação visual integral conforme o handoff em todos os estados.
- Verificar o conflito com outro aparelho, os erros dos listeners e o retorno à prova ou à sala em situações reais.
- Comparar todas as telas com o protótipo, validar acessibilidade e estados de tela pequena, testar os fluxos com contas reais e conferir recuperação após mudança de estado.
- Executar testes de regressão antes de distribuir o aplicativo.

A compilação Kotlin e os testes unitários `JoinBlockPrecheckTest`, `LateJoinWindowTest` e `CompetitionResumeTest` passaram. O APK debug mais recente foi compilado e instalado no emulador; a comparação visual dos cartões não foi concluída. Testes de ponta a ponta com contas reais não foram concluídos.

As correções posteriores à versão 1.0.51 não foram publicadas. O servidor continua sendo a autoridade final sobre a entrada.
