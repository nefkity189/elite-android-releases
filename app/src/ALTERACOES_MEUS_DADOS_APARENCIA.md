# Alterações: Meus dados e Aparência

Protótipo aprovado: https://claude.ai/artifact/Poh3kGAZQYfuyX1zHAySg6

**Estado da verificação:** o código não foi compilado nem rodado em aparelho. Chaves e parênteses foram conferidos,
mas falta compilar, rodar os testes (`ProfileAppearanceTest`, `AccountDeletionRequestTest`) e olhar as telas no celular.

## O que mudou para o usuário

1. **Perfil:** o cartão da conta (foto/iniciais, nome, e-mail, "Conectado") agora tem uma seta e abre **Dados da conta**.
   Quando falta o estado, o cartão mostra uma linha âmbar "Escolha seu estado para entrar no ranking".
   O resto do Perfil continua igual. Sem conta, o Perfil continua com o cabeçalho "Elite" e o cartão de login de antes.
2. **Dados da conta (tela nova):** foto (Trocar foto), "Como devemos te chamar?", e-mail e "Você entra com" (só leitura,
   sem trocar e-mail), data de nascimento, estado, "Sair da conta", "Excluir conta e dados" e **Salvar**.
   Salvar grava nome, nascimento e foto de uma vez, e fica apagado até haver alteração.
3. **Aparência (tela nova, linha nova no Perfil):** 20 cores de destaque (a primeira é o verde musgo de hoje, inclui branco)
   e fundo Padrão ou Preto puro. A escolha vale ao vivo no app inteiro; **Aplicar** grava, sair sem aplicar desfaz.
4. **Foto:** a foto escolhida aparece também no cartão do Perfil.

## O que NÃO mudou

- Sair da conta, Excluir conta e dados (mesmo diálogo e mesmo fluxo), folha de estados e confirmação de estado.
- Redirecionamentos da competição ("Escolher meu estado", "Entrar na conta"): continuam abrindo o **Perfil** com a folha
  `AccountDialog.UfSheet`, porque o `AccountCard` do Perfil continua hospedando a folha. Tags `acct.in.uf`, `uf.*`, `uf.confirm` preservadas.
- Tags de teste `acct.in.signout` e `acct.in.delete.request` continuam existindo, agora em `AccountDataScreen`.
- O vermelho de Começar/Parar, os avisos (âmbar) e o verde "GPS ativo" continuam fixos, mesmo com outra cor de destaque.

## Arquivos

Novos:
- `ui/theme/AccentPalette.kt`: paleta de 20 cores e `EliteAppearance` (estado global da aparência).
- `ui/theme/AppearanceStore.kt`: guarda cor e fundo no aparelho (DataStore `appearance_store`). Não é apagado ao sair da conta.
- `account/ProfileExtrasStore.kt`: guarda foto (arquivo em `filesDir`, 512 px) e data de nascimento (DataStore `profile_extras`). Só neste aparelho.
- `ui/components/account/ProfileAvatar.kt`, `ui/components/SubScreenTopBar.kt`.
- `ui/screens/AccountDataScreen.kt`, `ui/screens/AppearanceScreen.kt`.
- `test/.../ProfileAppearanceTest.kt`.

Alterados:
- `ui/theme/Color.kt`: `Background`, `Surface`, `Card`, `CardElevated`, `Field`, `Olive`, `OliveDark`, `OliveSoft`, `OnOlive` e **todos os aliases que dependem deles** viraram getters (`val X get() = ...`).
  Assim nenhuma tela precisou ser editada para acompanhar a cor.
- `ui/theme/Theme.kt`: o esquema do Material é recalculado a cada recomposição (`eliteDarkColorScheme()`).
- `ui/components/account/AccountCard.kt`: com conta, mostra `AccountSummaryCard`; diálogos extraídos para `AccountDialogs`.
- `ui/screens/ProfileScreen.kt`: novos parâmetros (`accountPhotoPath`, `onOpenAccountData`, `onOpenAppearance`), linha Aparência, cabeçalho "Elite" só sem conta.
- `workspace/WorkspaceState.kt`: `AppScreen.AccountData` e `AppScreen.Appearance`.
- `workspace/WorkspaceManager.kt`: as duas telas entram na lista de telas preservadas na restauração.
- `MainActivity.kt`: restaura a aparência antes de desenhar, navegação das duas telas, `ProfileExtras`.
- `test/.../AccountDeletionRequestTest.kt`: agora exercita `AccountDataScreen` (o botão de excluir mudou de lugar).

## Pontos para decidir ou conferir

- **Dados só no aparelho:** foto e data de nascimento não vão para a nuvem e não são apagados ao sair da conta. Se devem
  ir para o Firestore, é uma mudança à parte.
- **Estado:** continua sendo gravado na hora pela folha de estados (chamada de rede existente), não pelo botão Salvar.
- **Nome:** "Como devemos te chamar?" continua sendo o nome local (`setUserName`), usado na saudação. O nome do cartão é o da conta.
- **Vermelho como cor de destaque** fica parecido com o botão Começar/Parar. Se atrapalhar, tirar `vermelho` de `ElitePalettes`.
- **Leitura da aparência na abertura** usa `runBlocking` em `MainActivity.onCreate` (arquivo pequeno do DataStore).
- Valores fixos fora de `Color.kt` (por exemplo `EliteSplash` e cores lidas uma única vez em objetos) não acompanham a cor até reabrir o app.
- Se o seletor `GetContent("image/*")` for substituído por `PickVisualMedia`, não é preciso permissão em nenhum dos dois casos.
