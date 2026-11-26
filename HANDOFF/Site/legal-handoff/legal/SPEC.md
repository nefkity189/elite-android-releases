# SPEC: Central legal do ELITE (web, responsiva)

Os números abaixo vêm de `spec/termos.md` e do CSS em `site-novo/legal.css`. Copie, não recalcule.

## 1. Intenção
Páginas legais legíveis, no mesmo mundo visual do site (fundo quase preto esverdeado, oliva, vermelho só em ações). O texto é o herói: coluna de leitura de 720px, sumário lateral fixo no desktop e recolhível no celular. Nada anima em repouso.
Observação: o prompt do skill assume tela de celular. Aqui o alvo é página web com rolagem vertical, então não há `.phone` de 393dp. O mobile é medido em 393 de largura.

## 2. Arquivos (pasta `site-novo/`, vão para a raiz pública do Hosting)
`legal.html` (hub e histórico), `termos.html`, `privacidade.html`, `cookies.html`, `uso-aceitavel.html`, `licencas.html`, `legal.css`, `legal.js`, `index.html` (rodapé e 3 textos alterados). Fontes e `assets/` já existem no site, não duplicar.
`build_legal.py` gera as páginas a partir do texto. Se editar o texto, edite no script e rode `python3 build_legal.py` na pasta que contém `legal.css`, `legal.js` e uma pasta `site/` de saída; ou edite os HTML direto e ignore o script.

## 3. Tokens (iguais ao `index.html`)
bg #0A0B09, sf #10120D, card #161911, el #1D2116, tx #ECE8DA, mut #A4A697 (mais claro que o #8F9384 do index, por contraste em texto longo), dim #6F7366, ol #A3B565, red #D12B2B, brass #C9A24B, linha rgba(236,232,218,.10).
Tipos: EliteDisplay (Barlow Condensed 600/700) só no H1 e nos cartões do hub, em caixa alta. EliteBody (Inter variável) em todo o resto. EliteStencil só no logotipo. H2 em Inter 24/1.3 peso 650, sem caixa alta. Corpo 16/1.7. Tabelas 14/1.5.
Raios: cartão 18, callout 12, tabela 14, sumário 14. Espaçamento: gutter 20, seção 36 de espaço inferior.

## 4. Camadas e estrutura
1. Barra superior fixa `.top` (altura 60 + abas de 44): logo, "Voltar ao site", abas dos 6 documentos com rolagem horizontal própria no mobile. Aba atual com `aria-current="page"` e sublinhado oliva 2px.
2. `.head`: H1 (clamp 44 a 80), lead 18px, meta (vigência, versão, histórico).
3. `.body`: grid. Desktop (≥900): 260px de sumário fixo + coluna 720px, gap 64. Mobile: sumário em `<details>` "Nesta página" acima do texto, 48px de altura.
4. `.doc`: seções `<section id>` com `h2` numerado (número em oliva). Callouts, tabelas (rolagem própria, min 560px) e listas.
5. Rodapé com 3 colunas (documentos, aplicativo, contato). Alvos de 44px.

## 5. Componentes
LegalTopBar, LegalTitle, LegalToc (scrollspy em `legal.js`, sem storage), LegalCard (hub, 3 colunas no desktop), Callout (borda esquerda 3px oliva; `.warn` usa brass), tabela, LegalFooter.

## 6. Animações
Somente `transition` de 180ms (`cubic-bezier(.2,.8,.2,1)`) em hover do cartão (translateY -2px, borda oliva) e giro do ícone do sumário. Nada em loop. `prefers-reduced-motion` desliga tudo.

## 7. Estados com PNG
`screens/termos.png` (mobile 393, página inteira), `screens/termos--sumario-aberto.png` (sumário aberto), `screens/termos--reduced-motion.png`. Desktop 1280 foi conferido por captura mas não está no pacote.

## 8. Aproximações e limites
- A medição de `spec/termos.md` marca EliteDisplay como não carregada, mas a captura visual mostra Barlow aplicada. Confirme no navegador real.
- O lint reportou 9 erros "texto coberto" nos links do sumário recolhido no mobile. São falsos positivos: o conteúdo de um `<details>` fechado não é desenhado. Avisos de alvo de toque são links dentro de parágrafos.
- Textos jurídicos são minha redação a partir do que o app faz. Não passaram por advogado.

## 9. Mudanças no `index.html` (já aplicadas em `site-novo/index.html`)
1. Rodapé com os 6 links legais.
2. "Ranking calculado no servidor" (2 vezes) virou "Resultados registrados no servidor".
3. "O servidor calcula o resultado" virou "O servidor registra o resultado".
4. Fallback `REL` de 1.0.1/63,1 MiB para 1.0.9/63,8 MiB. Prefira ler `latest-release.json` em vez de fixar no código.
Não mexa no resto do design.

## 10. Mudanças no app Android (não feitas, precisam de Claude Code)
1. `PrivacyDataScreen.kt`: adicionar linhas "Termos de uso", "Política de privacidade" e "Central legal" no mesmo padrão de `PrivacyActionRow` (abrindo `https://elitesch.web.app/termos.html`, `/privacidade.html`, `/legal.html`, como `MainActivity.kt` já faz nas linhas 258 e 261).
2. `LoginScreen.kt`: ao lado de "Termos" (linha 75) incluir "Privacidade" e a frase "Ao continuar, você aceita os Termos e a Política de privacidade."
3. `AccountRepository.deleteAccount()` hoje só faz `signOut()`. Implementar exclusão real: reautenticar, apagar `users/{uid}`, os `players/{uid}` e `gpsPrivate/{uid}` do usuário e então `firebaseAuth.currentUser.delete()`. No Spark não há Cloud Functions, então é feito pelo cliente e exige que as `firestore.rules` permitam ao dono apagar seus documentos. Ao concluir, atualizar `privacidade.html` seção 9 e remover o aviso de exclusão por e-mail.
4. Texto do app em `PrivacyDataScreen`: o diálogo "Apagar todos os dados" deve dizer que apaga só o aparelho, e oferecer "Excluir minha conta" separado.

## 11. Do NOT
Não alterar cores, fontes ou o resto do `index.html`. Não carregar fontes ou scripts externos. Não usar cookies, localStorage ou analytics. Não deixar `{{...}}` em produção. Não prometer no texto algo que o app ainda não faz. Não adicionar emojis, brilhos ou gradientes.
