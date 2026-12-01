# Revisão de Coach, Bluetooth e Health Connect — 28/11/2026

Entrega: [ELITE 1.0.47](https://github.com/nefkity189/elite-android-releases/releases/tag/v1.0.47), código Android 46.

SHA-256 do APK: `da763669fbdef176f4c36f761cef3bc6ec8c582a2ad6c4e27913aa4c6518d553`.

## Apontamentos e correções

| Apontamento | Resultado da revisão |
|---|---|
| Acentos corrompidos | Confirmado e corrigido. Arquivos lidos e gravados em UTF-8; verificação sem palavras danificadas nos três arquivos revisados. |
| Limite Bluetooth consumido mesmo após sucesso | Confirmado. O contador agora zera no sucesso da assinatura e no recebimento de batimento válido; seis falhas consecutivas encerram as tentativas. |
| Estado BLE entre threads | Mutações públicas e callbacks usam o mesmo monitor de sincronização. |
| Timers de busca acumulados | O timer anterior é removido ao parar ou reiniciar a busca. Timer de reconexão é cancelado ao conectar ou desconectar. |
| Localização desligada no Android 11 ou anterior | A busca verifica o estado da localização e informa que é necessário ligá-la. |
| Pulseira após encerrar corrida | Desconectada ao parar a corrida e no encerramento do serviço. O aparelho escolhido é preservado para o próximo treino; desconexão manual remove a escolha. |
| Worker de histórico bloqueante | Substituído `result.get()` por `Operation.await()` suspenso, já disponível no WorkManager instalado. |
| Estado de saúde desatualizado | Disponibilidade e permissões são consultadas no `ON_RESUME`. Consulta anterior é cancelada antes de iniciar outra. |
| Histórico sem consentimento | A confirmação gera uma tarefa explicitamente autorizada. Trabalhos antigos sem essa autorização são encerrados sem envio. Dados locais continuam preservados. |
| Perfil com chaves duplicadas | Chaves de voz e distância removidas do Perfil. Configurações antigas aparecem na tela do Coach somente quando ele está desligado. |
| Prévia fixa | Corrigida. Hero e botão usam uma amostra montada com os tópicos, intervalo e ritmo atuais. Reprodução aplica a voz e a velocidade escolhidas e permite parar. |
| Coach sem o layout proposto | Refeito com hero, onda, tópicos, grupos, intervalos, vozes em bolhas, ritmo e rodapé fixo. Chaves desligadas não usam mais a cor roxa padrão do tema. |
| MAC visível e coração como caractere | MAC retirado do rótulo do dispositivo; coração substituído por ícone vetorial. |
| Início da sessão no Health Connect | Início e fim reais são capturados pelo serviço, preservados no resumo, no log e no backup. O registro de sessão é enviado ao concluir e salvar o treino. |
| Privacidade | Tela explicativa interna funciona sem navegador. Política web inclui Health Connect, batimentos locais, consentimento, histórico, revogação e exclusão. |

## Decisões de comportamento

1. **Coach desligado:** segue as configurações do Perfil, conforme pedido anterior. Desligar os avisos por distância silencia as marcas; os intervalos 500 m, 1 km e 2 km continuam disponíveis. O comportamento não é “sempre anunciar 1 km”.
2. **Mapa:** norte fixo, com direção no feixe do atleta. O modo antes chamado “Com direção” agora se chama “Direção no ponto”. Não gira a câmera.
3. **Competição:** usa somente a voz escolhida, em velocidade normal, com narração própria e sem Coach, conforme a orientação anterior de herdar apenas o tom da voz.

## Dados e migração

Os cinco bancos locais passaram da versão 14 para 15 com migração aditiva. Foram adicionados horários opcionais ao log e o início real à sessão ativa; nenhuma tabela foi apagada. Registros antigos mantêm horários desconhecidos como nulos. Ao exportá-los, o início é estimado com os dados disponíveis; não existe como recuperar retroativamente um horário que não foi registrado.

O Health Connect recebe sessões concluídas e distância. Não é mantido um registro de sessão aberto no Health Connect durante a corrida. Desativar o salvamento impede novos envios; registros já enviados são geridos no próprio Health Connect.

## Evidência executada

- **22 testes locais passaram:** reconexão e parser de batimentos; marcas de voz; progresso; prévia; horários; migração SQLite; backup.
- **6 testes instrumentados passaram:** três de interface e retorno das permissões; um de migração com validação real do Room nos cinco bancos; um de privacidade; um de bloqueio de tarefa antiga sem autorização.
- Os **3 testes de interface também passaram com fonte em 130%**.
- Debug e release compilados; debug instalado no emulador Android 16.
- SHA-256 publicado no GitHub confere com o APK local.
- Política em `elitesch.web.app` respondeu HTTP 200 e contém a seção nova. Manifesto web confirma versão 1.0.47 e o mesmo hash.
- Destino `elitesch` declarado explicitamente na configuração raiz do Hosting. O site padrão do projeto foi restaurado à publicação anterior após identificar o destino incorreto da primeira publicação.
- Uma consulta de login da CLI retornou credenciais no log da ferramenta. A sessão da CLI foi revogada após a publicação; o próximo deploy exigirá nova autenticação. Nenhuma credencial foi incluída neste relatório.

Logs: [execução instrumentada final](../../work/coach-health-final-instrumentation.log), [validação dos bancos](../../work/health-timing-room-validation.log), [fonte ampliada](../../work/coach-health-large-font.log).

Capturas: [Coach](../../work/coach-health-review/final-coach-enabled.png), [Saúde](../../work/coach-health-review/final-health-settings.png), [comparação visual](../../work/coach-health-review/visual-diff.png).

### Limite da comparação visual

O comparativo de viewport indicou **10,01% de pixels diferentes**, incluindo textos dinâmicos, estados diferentes das chaves, ícones/controles nativos e altura variável do hero. Isso não atende a um critério de igualdade pixel a pixel inferior a 1%; não foi declarado layout idêntico. A estrutura visual foi refeita e inspecionada. Quatro vozes e velocidade em bolhas seguem os pedidos posteriores, que diferem do HTML estático original.

## Arquivos principais

- [HeartRateSensor](../../app/src/main/java/com/elite/sch/app/service/HeartRateSensor.kt)
- [CoachSettingsScreen](../../app/src/main/java/com/elite/sch/app/ui/screens/CoachSettingsScreen.kt)
- [HealthSettingsScreen](../../app/src/main/java/com/elite/sch/app/ui/screens/HealthSettingsScreen.kt)
- [HealthHistoryWorker](../../app/src/main/java/com/elite/sch/app/worker/HealthHistoryWorker.kt)
- [HealthSyncWorker](../../app/src/main/java/com/elite/sch/app/worker/HealthSyncWorker.kt)
- [HealthPrivacyActivity](../../app/src/main/java/com/elite/sch/app/HealthPrivacyActivity.kt)
- [Migrações](../../app/src/main/java/com/elite/sch/app/data/local/BaseMigrations.kt)
- [Política web](../Site/site/privacidade.html)
- [Configuração do Hosting](../../firebase.json)

## O que não foi validado ou não está incluído

Sem teste físico de reconexão numa corrida longa, timbres de cada fabricante ou bússola no POCO. Os testes de emulador não substituem essa validação. Exportação de batimentos e trajeto, e leitura dos resumos dos relógios pelo Health Connect, continuam fora desta entrega; não devem ser anunciadas como prontas.

## Segunda revisão: frases, voz padrão e backup

Correções posteriores à release 1.0.47, ainda sem nova publicação:

- [CoachPhrases](../../app/src/main/java/com/elite/sch/app/tracker/CoachPhrases.kt) concentra frases de ritmo, GPS, incentivo, progresso e montagem dos avisos de tempo/distância. Serviço e prévia usam essa fonte; etapas e avisos antigos reutilizam os recursos de texto existentes. A prévia usa números ilustrativos, enquanto o serviço continua usando as métricas reais.
- Abrir a tela não grava voz. A primeira opção é a voz padrão do aparelho; a escolha salva é preservada mesmo fora das quatro primeiras sugestões. Uma voz indisponível recebe explicação e usa a padrão como alternativa, sem sobrescrever a preferência.
- Testar voz funciona também com o Coach desligado, usando voz padrão e velocidade normal. A seleção e a velocidade do Coach continuam restritas ao Coach, com a exceção já definida da voz na competição, sempre em velocidade normal.
- Ligar o Coach pelo leque reativa o áudio da sessão. Se o usuário silenciar depois, o leque mostra “Coach sem som”; a tela de configuração também explica o silêncio quando recebe áudio desativado.
- Apenas “Ritmo fora da meta” controla a preferência de ritmo. O segundo interruptor foi removido.
- A lista Bluetooth mostra somente os quatro caracteres finais do endereço ao lado do nome para distinguir sensores iguais.
- [BackupManager](../../app/src/main/java/com/elite/sch/app/backup/BackupManager.kt) exporta/restaura frequência máxima, Salvar treinos e marcas de envio válidas. Não exporta permissões ou endereço Bluetooth. Backups antigos continuam opcionais para esses campos e não apagam preferências de saúde existentes.
- O serviço informa explicitamente se a sessão é competição; o leque usa esse estado para esconder o Coach. Foram removidos os separadores tipográficos apontados nos textos do Coach, Perfil e direção do mapa.

Validação desta revisão:

- Compilação debug e APK de testes concluídos.
- 18 testes locais passaram: frases/prévia, validação de preferências de saúde, backup completo, marcos de avisos, progresso, parser BLE e reconexão.
- 6 testes de interface passaram no emulador: controles do Coach, preservação da voz salva e escolha da padrão, saúde/ajuda, atualização de permissões ao retomar, leque silenciado e leque online sem Coach.
- Emulador configurado em 360 dp durante a conferência. Capturas inspecionadas sem corte dos controles do leque. APK debug instalado.
- Não houve alteração de banco Room, publicação no GitHub ou implantação Firebase nesta revisão. Permanecem os limites de hardware físico indicados acima.
