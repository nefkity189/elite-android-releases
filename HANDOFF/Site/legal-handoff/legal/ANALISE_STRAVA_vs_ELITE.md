# Análise: Termos do Strava x site do ELITE

Fonte do Strava: https://www.strava.com/legal/terms (Terms of Service 2026, vigência 28/09/2026, 30 seções) e documentos ligados a ele.
Fonte do ELITE: `termos.html` e `privacidade.html` de 21/11/2026, `index.html`, README do site e o código do app (`src.zip`).
Isto não é parecer jurídico. Peça revisão de um advogado antes de publicar.

## 1. O que o Strava tem e o ELITE não tinha

| Strava | ELITE antes | ELITE agora | Observação |
|---|---|---|---|
| Central de documentos (Terms, Privacy, Cookie, AUP, API, Community Standards) | 2 páginas soltas | `legal.html` + 5 documentos | API não se aplica ao ELITE |
| Aceite, quem é a empresa, contrato | Ausente | Termos 1 e 2 | Falta identificar o responsável (ver pendências) |
| Idade mínima 13 e responsável | Ausente | Termos 3, Privacidade 12 | Decisão sua: 13+ com responsável até 18 |
| Contas, segurança, login de terceiros | Ausente | Termos 3 | Google e e-mail/senha |
| Pagamento, renovação, cancelamento, teste grátis | Ausente | Termos 6 | Genérico, porque o app não cobra hoje |
| Beta | Ausente | Termos 12 | |
| Propriedade do conteúdo e licença | Ausente | Termos 7 | Mais restrita que a do Strava: sem publicidade |
| Responsabilidade e conduta | Ausente | Termos 5, Uso aceitável | |
| Uso responsável de geolocalização | Ausente | Termos 8, Privacidade 4 | |
| Controles de privacidade e visibilidade | Ausente | Termos 9, Privacidade 6 | |
| Clubes, atletas verificados | n/a | n/a | O ELITE não tem |
| Direitos autorais (DMCA) | Ausente | Não incluído | Só faz sentido com conteúdo público de usuários |
| Garantias, limitação de responsabilidade | Ausente | Termos 13 e 14 | Ajustado ao CDC |
| Inteligência artificial | n/a | n/a | O plano adaptativo é por regras. Se um dia usar IA, acrescente |
| Indenização | Ausente | Não incluído | No consumo brasileiro costuma ser abusiva |
| Resolução de disputas | n/a | Termos 17 | Strava usa arbitragem JAMS e foro na Califórnia. Aqui: foro do consumidor |
| Rescisão, alterações, contato | Ausente | Termos 15, 16, 19 | |
| Política de privacidade completa | 3 parágrafos | Privacidade (13 seções) | LGPD |
| Política de cookies | Ausente | `cookies.html` | |
| Políticas de uso aceitável | Ausente | `uso-aceitavel.html` | |
| Histórico de versões | Ausente | `legal.html#historico` | |

## 2. Itens que só o ELITE precisa (do código do app)

- Competição: mínimo de 2, resultado provisório, integridade do GPS, desclassificação, temporadas (Termos 5).
- GPS: serviço em primeiro plano, filtro de precisão 20 m, localização simulada, janela privada de até 10 pontos (Privacidade 4).
- Distribuição por APK fora da Play Store, chave de assinatura, SHA-256 (Termos 4).
- Mapas OpenFreeMap/OpenStreetMap com atribuição ODbL (Licenças).
- Aviso de saúde, que já existe no app (Termos 8).

## 3. Inconsistências encontradas (corrigidas ou a corrigir)

1. `privacidade.html` dizia que o site grava um contador no Firestore. No `index.html` atual `quotaOk()` retorna sempre `true` e `dailyMax` é 999999, então nada é gravado. Texto corrigido. Se reativar o contador, atualize a política.
2. `index.html` mostrava versão 1.0.1 e 63,1 MiB; `latest-release.json` diz 1.0.9 e 63,8 MiB. Ajustado no fallback.
3. "Ranking calculado no servidor" e "O servidor calcula o resultado". Os docs do app (`REVISAO_INTEGRIDADE_COMPETICAO.md`, `FIREBASE_SPARK_RASTREAMENTO.md`) dizem que o cliente envia distância e tempo, as regras só limitam valores, não há Cloud Functions e a classificação é provisória pela ordem de recebimento. Trocado por "registrados no servidor". Propaganda mais forte que a realidade é risco no CDC.
4. O botão "Apagar todos os meus dados" apaga só o aparelho. `AccountRepository.deleteAccount()` apenas chama `signOut()`. A política não promete exclusão automática e manda pedir por e-mail. Para resolver de vez, implemente exclusão no app (ver SPEC, seção de app).
5. A tela de login só linka "Termos". Falta "Privacidade" e frase de aceite.
6. Endereços diferentes: README fala em `aisler-runner.web.app`, o app abre `elitesch.web.app`. Os documentos usam `elitesch.web.app`. Confirme que os dois domínios servem o mesmo conteúdo ou redirecione.

## 4. Pendências que só você pode preencher

- `{{RESPONSAVEL}}`: seu nome completo ou razão social e CNPJ (se tiver). Aparece nos Termos, Privacidade e rodapé.
- `{{EMAIL_CONTATO}}`: e-mail real para privacidade e suporte. A LGPD exige canal do encarregado.
- Confirmar que não há analytics, Crashlytics ou FCM no `build.gradle` (o código-fonte enviado não tem; o arquivo de build não veio).
- Confirmar nas `firestore.rules` quem lê `users` e `players` (os documentos dizem "usuários autenticados"; não recebi o arquivo).
- Confirmar o prazo de resposta (15 dias) e a idade mínima (13) que você quer assumir.
- Como será a cobrança Premium, quando existir. Hoje o texto é genérico.
