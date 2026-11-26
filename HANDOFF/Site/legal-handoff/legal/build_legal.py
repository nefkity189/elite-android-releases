# -*- coding: utf-8 -*-
import os, html
OUT = 'site'
os.makedirs(OUT, exist_ok=True)
VIG = '23 de novembro de 2026'
VER = '1.0'
RESP = '{{RESPONSAVEL}}'
MAIL = '{{EMAIL_CONTATO}}'
ISSUES = 'https://github.com/nefkity189/elite-android-releases/issues'

DOCS = [
 ('termos.html', 'Termos de uso'),
 ('privacidade.html', 'Privacidade'),
 ('cookies.html', 'Cookies e armazenamento'),
 ('uso-aceitavel.html', 'Uso aceitável'),
 ('licencas.html', 'Licenças e créditos'),
]

SYMS = '''<svg width="0" height="0" style="position:absolute" aria-hidden="true"><symbol id="mark" viewBox="0 0 64 64"><path fill="#ECE8DA" d="M19.1 8H55.1L53.2 17H27.2L20.8 47H46.8L44.9 56H8.9Z"/><path fill="#D12B2B" d="M25.1 27H45.1L43.1 36H23.1Z"/></symbol></svg>'''

def top(current):
    tabs = '<a href="legal.html"%s>Central legal</a>' % (' aria-current="page"' if current == 'legal.html' else '')
    for f, n in DOCS:
        tabs += '<a href="%s"%s>%s</a>' % (f, ' aria-current="page"' if f == current else '', n)
    return f'''<header class="top" data-component="LegalTopBar"><div class="w">
 <div class="bar"><a class="logo st" href="index.html" aria-label="ELITE, página inicial"><svg aria-hidden="true"><use href="#mark"/></svg>ELITE</a>
 <a class="back" href="index.html"><svg viewBox="0 0 24 24" aria-hidden="true"><path d="M15 18l-6-6 6-6"/></svg>Voltar ao site</a></div>
 <nav class="tabs" aria-label="Documentos legais">{tabs}</nav>
</div></header>'''

def footer():
    items = ''.join('<li><a href="%s">%s</a></li>' % (f, n) for f, n in DOCS)
    return f'''<footer data-component="LegalFooter"><div class="w">
 <div><span class="st" style="color:var(--tx)">ELITE</span><p style="margin-top:8px;max-width:320px">Foco, missão dada, missão cumprida.</p><p style="margin-top:12px">© 2026 ELITE. Responsável: {RESP}.</p></div>
 <div class="cols">
  <div><h4>Documentos</h4><ul><li><a href="legal.html">Central legal</a></li>{items}</ul></div>
  <div><h4>Aplicativo</h4><ul><li><a href="index.html#baixar">Baixar o APK</a></li><li><a href="index.html#faq">Dúvidas frequentes</a></li><li><a href="{ISSUES}" rel="noopener">Relatar um problema</a></li></ul></div>
  <div><h4>Contato</h4><ul><li><a href="mailto:{MAIL}">{MAIL}</a></li><li>Privacidade e dados: mesmo e-mail</li></ul></div>
 </div>
</div></footer>'''

def page(fname, title, lead, sections, extra_meta=''):
    toc = ''.join('<li><a href="#%s">%s</a></li>' % (s[0], html.escape(s[1])) for s in sections)
    body = ''
    for i, (sid, st, content) in enumerate(sections, 1):
        body += f'<section id="{sid}"><h2><span class="n">{i}</span>{html.escape(st)}</h2>\n{content}\n</section>\n'
    return f'''<!doctype html>
<html lang="pt-BR">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1, viewport-fit=cover">
<title>{html.escape(title)} | ELITE</title>
<meta name="description" content="{html.escape(lead)}">
<meta name="theme-color" content="#0A0B09">
<link rel="icon" href="assets/icon-192.png">
<link rel="stylesheet" href="legal.css">
</head>
<body data-screen="legal-{fname[:-5]}">
{SYMS}
{top(fname)}
<main>
<div class="head"><div class="w">
 <h1 class="d" data-component="LegalTitle">{html.escape(title)}</h1>
 <p class="lead">{html.escape(lead)}</p>
 <div class="meta"><span>Vigência a partir de <b>{VIG}</b></span><span>Versão <b>{VER}</b></span>{extra_meta}<span><a href="legal.html#historico">Histórico de alterações</a></span></div>
</div></div>
<div class="w body">
 <details class="toc" data-component="LegalToc"><summary>Nesta página<svg viewBox="0 0 24 24" aria-hidden="true"><path d="M6 9l6 6 6-6"/></svg></summary><nav aria-label="Sumário"><ol>{toc}</ol></nav></details>
 <article class="doc">
{body}
 </article>
</div>
</main>
{footer()}
<script src="legal.js" defer></script>
</body>
</html>
'''

def co(t, b, warn=False):
    return f'<div class="callout{" warn" if warn else ""}"><p><b>{t}</b>{b}</p></div>'

# ---------------------------------------------------------------- TERMOS
termos = [
('acordo','Acordo e aceite','''
<p>Estes Termos de uso regem o seu acesso ao site <strong>elitesch.web.app</strong> e ao aplicativo Android <strong>ELITE</strong> (pacote <code>com.elite.sch.app</code>), em conjunto chamados de "Serviços". Ao instalar o aplicativo, criar uma conta ou usar o site, você declara que leu e aceita estes Termos, a <a href="privacidade.html">Política de privacidade</a>, a <a href="uso-aceitavel.html">Política de uso aceitável</a> e a <a href="cookies.html">Política de cookies e armazenamento</a>.</p>
<p>Se você não concorda com algum desses documentos, não use os Serviços. Você pode apagar os dados do aparelho e desinstalar o aplicativo a qualquer momento.</p>
'''),
('quem-somos','Quem oferece o ELITE','''
<p>Os Serviços são oferecidos por <strong>%s</strong>, responsável pelo ELITE e controlador dos dados pessoais descritos na Política de privacidade. Contato: <a href="mailto:%s">%s</a>.</p>
<p>O ELITE é um projeto independente. Não é afiliado, patrocinado ou endossado por Google, GitHub, Strava ou qualquer outra empresa citada nestes documentos.</p>
''' % (RESP, MAIL, MAIL)),
('conta','Contas','''
<h3>Idade mínima</h3>
<p>Você precisa ter pelo menos 13 anos para criar uma conta. Se tiver menos de 18 anos, use o ELITE somente com ciência e consentimento de um responsável legal, que responde pelo uso. Detalhes sobre dados de menores estão na <a href="privacidade.html#menores">Política de privacidade</a>.</p>
<h3>Cadastro</h3>
<p>Você pode entrar com sua conta Google ou com e-mail e senha, por meio do Firebase Authentication. Informe dados verdadeiros, mantenha uma conta pessoal e não compartilhe seu acesso. O nome de exibição vem da sua conta Google ou do cadastro e aparece para outros participantes nas salas e nos rankings.</p>
<h3>Segurança</h3>
<p>Você é responsável por manter a senha e o aparelho protegidos e por avisar o contato acima se suspeitar de acesso indevido.</p>
<h3>Sem conta</h3>
<p>Planos de treino, corridas livres, histórico e backups funcionam sem conta, apenas no aparelho. A competição online exige conta.</p>
'''),
('app','O aplicativo e a instalação','''
<p>Concedemos a você uma licença pessoal, limitada, revogável, não exclusiva e intransferível para instalar e usar o aplicativo em aparelhos Android que você controla, para uso não comercial.</p>
<p>O aplicativo é distribuído como arquivo APK pelo <strong>GitHub Releases</strong> do projeto, e não pela Google Play. O Android pede sua autorização para instalar apps de fontes externas. Instale somente o arquivo obtido a partir deste site ou do repositório oficial indicado nele. Cada release publica o tamanho e o código SHA-256 do arquivo para conferência.</p>
<p>Uma atualização só substitui a versão instalada quando é assinada com a mesma chave. Se a chave for diferente, o Android exigirá desinstalar antes, e os dados locais podem ser perdidos. Por isso, <strong>exporte um backup</strong> antes de desinstalar (Perfil, Privacidade e dados).</p>
<p>O aplicativo consulta o GitHub ao abrir (no máximo uma vez a cada seis horas) para avisar sobre versões novas. A instalação sempre depende da sua confirmação.</p>
'''),
('competicao','Competição online e ranking','''
<p>A competição online reúne participantes em salas por distância (2,5K, 5K e 10K). Uma missão só começa com pelo menos 2 participantes, depois da contagem regressiva. Vence quem conclui a distância primeiro. Pontos de ranking, ligas e divisões são calculados por temporada, e ao final de cada temporada os pontos sofrem reset parcial.</p>
<h3>Como os resultados são medidos</h3>
<p>Distância, tempo e ritmo são medidos pelo GPS do seu aparelho e enviados por ele. O aplicativo descarta leituras com baixa precisão, valores inválidos e localização marcada como simulada pelo Android. Mesmo assim, <strong>a medição por GPS tem margem de erro</strong> e o resultado exibido logo após a chegada pode ser provisório até a sincronização com o servidor.</p>
<h3>Integridade e desclassificação</h3>
<p>Podemos recusar, corrigir ou remover resultados, pontos, conquistas e posições que pareçam fabricados, adulterados ou obtidos fora das regras da <a href="uso-aceitavel.html#competicao-justa">Política de uso aceitável</a>, e podemos suspender a conta de quem faz isso. Decisões sobre resultados duvidosos consideram os dados disponíveis e a nossa avaliação de boa-fé.</p>
<h3>Sem garantia de prêmio</h3>
<p>Posições, insígnias, bordas e cards de temporada são reconhecimentos dentro do aplicativo e não têm valor em dinheiro. Qualquer premiação futura será regulada por regras próprias, divulgadas antes.</p>
'''),
('premium','Recursos Premium','''
<p>Alguns recursos, incluindo a competição online, aparecem no aplicativo com o selo Premium. As condições de acesso (gratuito, período de teste ou pago) são exibidas dentro do aplicativo antes de você usar o recurso.</p>
<p>Se houver cobrança, ela será informada de forma clara, com valor, periodicidade, forma de cancelamento e prazo de arrependimento conforme o Código de Defesa do Consumidor. Não cobramos nada por meio do site. Podemos alterar ou encerrar recursos gratuitos ou pagos, avisando com antecedência razoável quando houver impacto relevante.</p>
'''),
('conteudo','Seu conteúdo e a licença que nos dá','''
<p>Os dados que você gera (rotas, tempos, treinos, anotações, resultados e nome de exibição) continuam sendo seus. Para operar os Serviços, você nos concede uma licença não exclusiva, gratuita e mundial para armazenar, processar e exibir esse conteúdo <strong>apenas na medida necessária para</strong> manter sua conta, montar salas e rankings, gerar o card de compartilhamento que você pedir e prestar suporte.</p>
<p>Não usamos seu nome, imagem ou resultados em publicidade. Os cards de compartilhamento são gerados no seu aparelho e só saem dele se você os compartilhar. Você garante que tem direito sobre o conteúdo que fornece.</p>
'''),
('seguranca','Segurança física, localização e saúde','''
'''+co('Correr envolve risco.','Você corre por sua conta e risco. Escolha locais seguros, respeite o trânsito e a sinalização e não olhe para a tela enquanto se move. Nenhum resultado vale uma lesão.',True)+'''
<p>O ELITE é uma ferramenta de treino e competição recreativa. Os planos e ajustes são gerados por regras do aplicativo e <strong>não substituem avaliação, diagnóstico ou orientação de médico ou educador físico</strong>. Em caso de dor, tontura, falta de ar ou outro sintoma, pare e procure atendimento. Se tiver dúvida sobre sua saúde, consulte um médico antes de começar. O mesmo aviso está em Perfil, Privacidade e dados, no aplicativo.</p>
<p>O aplicativo usa a localização do aparelho durante a corrida. Em competições, seu progresso (distância, tempo e ritmo) fica visível para os demais participantes da sala. Você decide se participa. Veja <a href="privacidade.html#localizacao">como tratamos a localização</a>.</p>
'''),
('visibilidade','Visibilidade e controles','''
<p>Treinos livres, plano, histórico, rotas e anotações ficam <strong>somente no seu aparelho</strong>. Só dados da competição online são enviados ao servidor: nome de exibição, estado (UF), pontuação, e resultados de missões em que você entra. Esses dados podem ser vistos por outros usuários autenticados nas salas e nos rankings (Global, Meu estado, Temporada atual e Geral histórico).</p>
<p>Você controla o que envia ao decidir entrar ou não em missões, e pode sair da sala, exportar seus dados locais, apagar tudo do aparelho e pedir a exclusão da conta. Veja <a href="privacidade.html#direitos">Seus direitos</a>.</p>
'''),
('terceiros','Serviços de terceiros','''
<p>O ELITE depende de serviços de terceiros, cada um com termos próprios: <strong>Google Firebase</strong> (login, banco de dados da competição e hospedagem do site), <strong>GitHub</strong> (distribuição e verificação de versões), <strong>OpenFreeMap e OpenStreetMap</strong> (mapas) e o mecanismo de voz do Android (avisos falados durante a corrida). Não controlamos esses serviços e não respondemos por falhas ou condutas deles, sem prejuízo dos nossos deveres legais. Lista completa em <a href="licencas.html">Licenças e créditos</a>.</p>
'''),
('propriedade','Propriedade intelectual','''
<p>O nome ELITE, a marca, o design, o código e o conteúdo dos Serviços pertencem a %s ou a seus licenciantes. Fontes e bibliotecas abertas seguem suas próprias licenças, descritas em <a href="licencas.html">Licenças e créditos</a>. Marcas de terceiros citadas pertencem aos seus titulares. Você não pode copiar, descompilar, revender, automatizar o acesso em massa ou criar obras derivadas dos Serviços, salvo quando a lei permitir.</p>
''' % RESP),
('beta','Versões em evolução','''
<p>O ELITE está em desenvolvimento ativo. Funções podem mudar, ser corrigidas ou removidas, e temporadas, ligas e regras de pontuação podem ser ajustadas. Fazemos o possível para preservar seus dados locais entre versões, mas recomendamos manter backup.</p>
'''),
('garantias','Disponibilidade e garantias','''
<p>Os Serviços são fornecidos "como estão" e conforme disponíveis, na medida permitida pela lei. A competição online depende de internet, GPS, do Firebase e do GitHub, e pode ficar indisponível, atrasada ou imprecisa. Não garantimos funcionamento ininterrupto, ausência de erros, nem que o GPS registre exatamente o percurso. Nada nestes Termos exclui direitos que a lei brasileira, incluindo o Código de Defesa do Consumidor, assegura a você.</p>
'''),
('responsabilidade','Limitação de responsabilidade','''
<p>Na medida permitida em lei, não respondemos por danos indiretos, lucros cessantes ou perda de dados decorrentes do uso ou da impossibilidade de uso dos Serviços, nem por lesões ou acidentes ocorridos durante atividades físicas, que são responsabilidade de quem as pratica. Essa limitação não se aplica a dolo, culpa grave ou a danos que a lei não permita limitar.</p>
'''),
('encerramento','Suspensão e encerramento','''
<p>Você pode parar de usar os Serviços quando quiser e pedir a exclusão da conta. Podemos suspender ou encerrar contas que violem estes Termos ou a Política de uso aceitável, que coloquem outras pessoas em risco ou que exijam isso por determinação legal, informando o motivo sempre que possível. Depois do encerramento, as cláusulas que por natureza devam continuar (propriedade intelectual, limitação de responsabilidade e foro) permanecem em vigor.</p>
'''),
('alteracoes','Alterações destes Termos','''
<p>Podemos atualizar estes Termos. Mudanças relevantes serão avisadas no aplicativo e nesta página, com a data de vigência atualizada e registro no <a href="legal.html#historico">histórico de alterações</a>. Continuar usando os Serviços depois da vigência significa aceitar a nova versão. Se você não concordar, pode encerrar a conta.</p>
'''),
('lei','Lei aplicável e foro','''
<p>Estes Termos seguem as leis do Brasil. Antes de qualquer medida judicial, procure o contato abaixo para tentarmos resolver o assunto. Se não houver solução, o foro é o do <strong>domicílio do consumidor</strong>, conforme o Código de Defesa do Consumidor. Não exigimos arbitragem nem renúncia a ações coletivas.</p>
'''),
('gerais','Disposições gerais','''
<p>Estes Termos e os documentos citados formam o acordo completo entre você e %s sobre os Serviços. Se uma cláusula for considerada inválida, as demais continuam valendo. A omissão em exercer um direito não significa renúncia a ele. Você não pode transferir sua posição neste acordo sem autorização.</p>
''' % RESP),
('contato','Contato','''
<p>Dúvidas, pedidos e denúncias: <a href="mailto:%s">%s</a>. Problemas técnicos também podem ser relatados no <a href="%s" rel="noopener">repositório público do projeto</a>. Não envie senhas nem dados sensíveis nesse repositório.</p>
''' % (MAIL, MAIL, ISSUES)),
]

# ---------------------------------------------------------------- PRIVACIDADE
priv = [
('resumo','Resumo em uma tabela','''
<p>Esta política explica, em linguagem direta, quais dados o ELITE usa, para quê, onde ficam e quem pode vê-los, conforme a Lei Geral de Proteção de Dados (LGPD, Lei 13.709/2018).</p>
<div class="tw"><table>
<thead><tr><th>Dado</th><th>Para quê</th><th>Onde fica</th><th>Quem vê</th></tr></thead>
<tbody>
<tr><td>Nome, e-mail, foto e identificador da conta</td><td>Login e perfil</td><td>Firebase Authentication</td><td>Só você e nós. Outros veem apenas nome de exibição</td></tr>
<tr><td>Estado (UF), pontuação, temporada, selo Premium</td><td>Rankings e ligas</td><td>Firestore (São Paulo)</td><td>Usuários autenticados</td></tr>
<tr><td>Distância, tempo, ritmo e chegada nas missões</td><td>Competição</td><td>Firestore</td><td>Participantes da sala</td></tr>
<tr><td>Últimos pontos de GPS da missão (até 10)</td><td>Validar a prova</td><td>Firestore, área privada</td><td>Só você e nós</td></tr>
<tr><td>Rota completa, histórico, plano, anotações</td><td>Seu treino</td><td>Somente no seu aparelho</td><td>Só você</td></tr>
<tr><td>Endereço IP e dados técnicos de conexão</td><td>Entregar mapas, site e APK</td><td>Servidores de terceiros</td><td>O terceiro, conforme a política dele</td></tr>
</tbody></table></div>
<p><strong>Não vendemos dados pessoais, não exibimos publicidade e não usamos analytics, rastreadores de marketing ou relatórios de falha de terceiros.</strong></p>
'''),
('controlador','Quem é o controlador','''
<p>O controlador dos dados é <strong>%s</strong>. Para qualquer assunto de privacidade, inclusive exercer direitos, fale com o encarregado pelo tratamento de dados pelo e-mail <a href="mailto:%s">%s</a>.</p>
''' % (RESP, MAIL, MAIL)),
('dados','Dados que tratamos','''
<h3>Que você fornece</h3>
<ul><li><strong>Conta:</strong> nome de exibição, e-mail e foto (quando você entra com Google), ou e-mail e senha. A senha é tratada pelo Firebase Authentication e não é visível para nós.</li>
<li><strong>Perfil:</strong> estado (UF), que você escolhe para o ranking regional.</li>
<li><strong>Treino:</strong> objetivo, dias disponíveis, respostas dos questionários, feedback pós-treino e anotações. Ficam no aparelho.</li></ul>
<h3>Gerados pelo uso</h3>
<ul><li><strong>Localização e métricas de corrida:</strong> posição, distância, tempo, ritmo, parciais por quilômetro e rota.</li>
<li><strong>Competição:</strong> entrada e saída de salas, progresso, chegada, resultado, pontos e conquistas.</li>
<li><strong>Dados técnicos:</strong> versão do app, e a consulta de versão no GitHub.</li></ul>
<h3>No site</h3>
<p>O site é estático e não pede cadastro, e-mail nem localização. Veja a <a href="cookies.html">política de cookies e armazenamento</a>.</p>
'''),
('localizacao','Localização em detalhe','''
<ul><li>O aplicativo pede permissão de <strong>localização precisa durante o uso</strong> e a usa enquanto você grava uma corrida. Para continuar com a tela apagada, roda um serviço em primeiro plano com notificação visível. <strong>Não pedimos localização em segundo plano</strong> quando o app está fechado.</li>
<li>Leituras com precisão pior que 20 m, valores inválidos e localização simulada são descartados.</li>
<li>A <strong>rota completa fica só no seu aparelho</strong>. Nas competições, o aplicativo envia a cada poucos segundos distância, tempo e ritmo, e uma janela com <strong>até 10 pontos recentes</strong> em área privada, que é sobrescrita continuamente e só você e o responsável pelo serviço podem ler.</li>
<li>Você pode revogar a permissão nas configurações do Android. Sem ela, corridas e competições com GPS não funcionam.</li></ul>
'''),
('finalidades','Para que usamos e em que base legal','''
<div class="tw"><table>
<thead><tr><th>Finalidade</th><th>Base legal (LGPD art. 7)</th></tr></thead>
<tbody>
<tr><td>Criar e manter sua conta, montar salas, medir e publicar resultados e rankings</td><td>Execução do contrato (inciso V)</td></tr>
<tr><td>Usar a localização durante a corrida</td><td>Consentimento, dado pela permissão do Android (inciso I)</td></tr>
<tr><td>Prevenir fraude e adulteração de resultados, manter a segurança</td><td>Legítimo interesse (inciso IX) e exercício regular de direitos (inciso VI)</td></tr>
<tr><td>Enviar lembretes de treino e avisos de missão</td><td>Consentimento, dado pela permissão de notificações (inciso I)</td></tr>
<tr><td>Cumprir obrigações legais e responder a autoridades</td><td>Obrigação legal (inciso II)</td></tr>
</tbody></table></div>
<p>Não tomamos decisões automatizadas com efeito jurídico sobre você. Pontuações e posições resultam de regras objetivas descritas nos <a href="termos.html#competicao">Termos</a>.</p>
'''),
('visivel','Quem vê o quê','''
<ul><li><strong>Nas salas e rankings:</strong> nome de exibição, estado, pontuação, divisão e resultados. Visíveis a outros usuários autenticados.</li>
<li><strong>Cards de compartilhamento:</strong> gerados no seu aparelho. Só saem se você compartilhar.</li>
<li><strong>Só você:</strong> histórico, rotas, plano, anotações, backups.</li>
<li><strong>Nós:</strong> dados da conta e da competição guardados no Firebase, apenas para operar e proteger o serviço.</li></ul>
'''+co('Escolha o nome que aparece.','Seu nome de exibição vem da conta Google ou do cadastro. Se não quiser aparecer com o nome completo, altere-o na sua conta antes de entrar em missões.')),
('operadores','Com quem compartilhamos','''
<p>Usamos operadores que tratam dados em nosso nome ou prestam serviços ao aplicativo:</p>
<div class="tw"><table>
<thead><tr><th>Serviço</th><th>Função</th><th>Dados</th></tr></thead>
<tbody>
<tr><td>Google Firebase (Authentication, Firestore, Hosting)</td><td>Login, banco da competição, site</td><td>Dados da conta e da competição; IP no acesso ao site</td></tr>
<tr><td>GitHub (Releases e API)</td><td>Entrega do APK e aviso de versão</td><td>IP e dados técnicos da requisição</td></tr>
<tr><td>OpenFreeMap (dados do OpenStreetMap)</td><td>Mapas e tiles</td><td>IP e a região do mapa pedida</td></tr>
<tr><td>Mecanismo de voz do Android</td><td>Avisos falados na corrida</td><td>Texto da frase. Depende do seu aparelho</td></tr>
</tbody></table></div>
<p>Também podemos compartilhar dados quando a lei ou ordem de autoridade exigir, ou para proteger direitos e a segurança de pessoas. Em fusão ou transferência do projeto, a política continuará valendo para seus dados.</p>
'''),
('transferencia','Transferência internacional','''
<p>O banco de dados da competição fica na região <strong>São Paulo (southamerica-east1)</strong>. Serviços como Firebase Authentication, GitHub e o mapa podem processar dados em outros países. Quando isso ocorre, contamos com as garantias contratuais e de segurança desses provedores, conforme os arts. 33 e seguintes da LGPD.</p>
'''),
('retencao','Por quanto tempo guardamos','''
<ul><li><strong>Dados no aparelho:</strong> até você apagar, desinstalar ou usar "Apagar todos os meus dados".</li>
<li><strong>Conta e perfil:</strong> enquanto a conta existir. Ao pedir exclusão, removemos a conta e o perfil.</li>
<li><strong>Resultados de missões:</strong> mantidos pelo tempo da temporada e do histórico de ranking, e removidos ou desvinculados do seu nome ao excluir a conta, salvo o que a lei ou a defesa de direitos exigir guardar.</li>
<li><strong>Janela de GPS da missão:</strong> sobrescrita a cada envio e removida com a sala ou a conta.</li></ul>
'''+co('Importante.','"Apagar todos os meus dados" no aplicativo remove os dados <strong>do aparelho</strong>. Dados já enviados à competição e a conta Firebase são removidos mediante pedido de exclusão pelo contato desta política até que a exclusão dentro do aplicativo esteja disponível.',True)),
('direitos','Seus direitos','''
<p>Pela LGPD (art. 18) você pode, a qualquer momento: confirmar que tratamos seus dados; acessá-los; corrigir dados incompletos ou desatualizados; pedir anonimização, bloqueio ou eliminação de dados desnecessários; pedir portabilidade; saber com quem compartilhamos; revogar consentimento; e se opor a tratamento feito com base em legítimo interesse.</p>
<p><strong>Como exercer:</strong> escreva para <a href="mailto:%s">%s</a> a partir do e-mail da conta, informando o que deseja. Responderemos em até 15 dias. Pelo aplicativo, em Perfil, Privacidade e dados, você pode exportar, compartilhar, restaurar e excluir backups e apagar todos os dados locais.</p>
<p>Você também pode reclamar à Autoridade Nacional de Proteção de Dados (ANPD) em gov.br/anpd.</p>
''' % (MAIL, MAIL)),
('seguranca','Segurança','''
<p>Usamos conexões criptografadas (HTTPS/TLS), autenticação do Firebase, regras de acesso no banco que limitam quem lê e grava cada documento, e guardamos dados sensíveis de localização em área privada. Nenhum sistema é totalmente seguro. Se ocorrer incidente que possa gerar risco relevante, comunicaremos você e a ANPD conforme a lei.</p>
'''),
('menores','Crianças e adolescentes','''
<p>O ELITE é indicado para maiores de 13 anos. Menores de 18 devem usar com ciência e consentimento de um responsável, que pode pedir acesso e exclusão dos dados. Não pedimos de forma deliberada dados de menores de 13 anos. Se identificarmos uma conta nessa faixa, ela será removida.</p>
'''),
('mudancas','Mudanças nesta política','''
<p>Se mudarmos o que coletamos ou como usamos, atualizaremos esta página e a data de vigência, registraremos no <a href="legal.html#historico">histórico</a> e avisaremos no aplicativo quando a mudança for relevante.</p>
'''),
]

# ---------------------------------------------------------------- COOKIES
cook = [
('resumo','Resumo','''
'''+co('O site do ELITE não usa cookies.','Não há cookies de publicidade, de análise ou de acompanhamento, e não gravamos dados no armazenamento do seu navegador (localStorage, sessionStorage ou IndexedDB). Por isso não mostramos aviso de cookies.')+'''
<p>Esta página existe para ser transparente sobre o que acontece no site e no aplicativo e para ficar pronta caso isso mude.</p>
'''),
('site','O que o site faz','''
<ul><li>Fontes e imagens vêm do próprio site. Não carregamos fontes, scripts ou pixels de terceiros.</li>
<li>O botão de download consulta a API pública do GitHub para mostrar a versão mais recente. O GitHub pode registrar IP e dados técnicos da requisição, segundo a política dele.</li>
<li>O Firebase Hosting entrega as páginas e pode manter registros de acesso (IP, data, navegador) por motivos de segurança e operação.</li></ul>
'''),
('app','Armazenamento no aplicativo','''
<p>O aplicativo não usa cookies. Ele guarda no aparelho, em área privada do Android: banco local (histórico, rotas, plano, anotações), preferências (ajustes, lembretes), sessão de login e arquivos de backup que você cria. Isso é apagado ao usar "Apagar todos os meus dados" ou ao desinstalar o app.</p>
'''),
('mudar','Se isso mudar','''
<p>Se um dia usarmos cookies ou ferramentas de análise, pediremos seu consentimento antes de qualquer uso não essencial, atualizaremos esta página e a Política de privacidade e registraremos no <a href="legal.html#historico">histórico</a>.</p>
'''),
('controle','Seu controle','''
<p>Você pode bloquear ou apagar dados de sites nas configurações do navegador. O site continua funcionando normalmente. No aplicativo, gerencie permissões em Configurações do Android, Apps, ELITE.</p>
'''),
]

# ---------------------------------------------------------------- USO ACEITAVEL
aup = [
('principio','Princípio','''
<p>O ELITE existe para você correr contra pessoas de verdade, com segurança e de forma justa. Esta política vale para o site, o aplicativo e as salas de competição, e complementa os <a href="termos.html">Termos de uso</a>.</p>
'''),
('competicao-justa','Competição justa','''
<p>Para que o ranking tenha valor, é proibido:</p>
<ul><li>usar localização falsa, aplicativos de simulação de GPS, emuladores ou aparelhos modificados para alterar o registro;</li>
<li>percorrer a distância de carro, moto, bicicleta, patinete, transporte público ou qualquer meio motorizado, ou encurtar o percurso;</li>
<li>criar mais de uma conta pessoal, combinar resultados com outros participantes ou usar contas de terceiros;</li>
<li>alterar, interceptar ou reproduzir os dados enviados ao servidor, ou tentar gravar resultados por fora do aplicativo;</li>
<li>explorar falhas para obter pontos, conquistas ou posições. Se encontrar uma, avise em vez de usar.</li></ul>
'''),
('conduta','Conduta e nomes','''
<p>Seu nome de exibição aparece para outros participantes. Não use nomes que ofendam, imitem outra pessoa ou marca, ou contenham dados de contato. Não assedie, ameace, discrimine ou exponha outros usuários. Não use os Serviços para atividades ilegais.</p>
'''),
('seguranca','Segurança nas corridas','''
<p>Não corra em vias abertas ao trânsito sem cuidado, não pare de prestar atenção ao ambiente para olhar a tela e não force o corpo além do seguro. Uma missão perdida pode ser refeita, uma lesão nem sempre.</p>
'''),
('sistemas','Respeito aos sistemas','''
<p>Não faça engenharia reversa para burlar regras do serviço, não faça raspagem ou acesso automatizado em massa ao banco de dados ou ao site, não tente sobrecarregar ou invadir os servidores, e não distribua versões modificadas do aplicativo como se fossem o ELITE oficial. Pesquisa de segurança de boa-fé é bem-vinda: relate pelo contato abaixo antes de divulgar.</p>
'''),
('consequencias','O que acontece em caso de violação','''
<p>Conforme a gravidade, podemos remover resultados e pontos, desclassificar de uma missão ou temporada, restringir recursos, suspender ou encerrar a conta, e, quando necessário, acionar as autoridades. Sempre que possível, informaremos o motivo e você poderá responder pelo contato abaixo.</p>
'''),
('denuncia','Como denunciar','''
<p>Viu um resultado suspeito, um nome impróprio ou uma falha? Escreva para <a href="mailto:%s">%s</a> com a missão, o horário e o nome exibido. Não publique acusações em canais públicos antes de nos avisar.</p>
''' % (MAIL, MAIL)),
]

# ---------------------------------------------------------------- LICENCAS
lic = [
('mapas','Mapas','''
<p>Os mapas do aplicativo usam o <strong>MapLibre</strong> para exibir tiles do <strong>OpenFreeMap</strong>, baseados em dados do <strong>OpenStreetMap</strong> e no esquema <strong>OpenMapTiles</strong>.</p>
<p>© colaboradores do OpenStreetMap, disponível sob a <a href="https://opendatacommons.org/licenses/odbl/" rel="noopener">Open Database License (ODbL)</a>. © OpenMapTiles. Hospedagem por <a href="https://openfreemap.org" rel="noopener">OpenFreeMap</a>.</p>
'''),
('fontes','Fontes','''
<div class="tw"><table>
<thead><tr><th>Fonte</th><th>Uso</th><th>Licença</th></tr></thead>
<tbody>
<tr><td>Barlow Condensed</td><td>Títulos e números</td><td>SIL Open Font License 1.1</td></tr>
<tr><td>Inter</td><td>Texto</td><td>SIL Open Font License 1.1</td></tr>
<tr><td>Saira Stencil One</td><td>Logotipo em texto</td><td>SIL Open Font License 1.1</td></tr>
</tbody></table></div>
<p>Os textos das licenças OFL acompanham os arquivos de fonte no site (pasta <code>fonts</code>).</p>
'''),
('bibliotecas','Bibliotecas do aplicativo','''
<p>O aplicativo Android usa, entre outras, as bibliotecas Jetpack Compose, Room e o SDK do Firebase (Authentication e Firestore), do Google, sob a licença Apache 2.0, além do MapLibre Native. Os avisos completos de licença de dependências são mantidos no repositório do projeto e podem ser exibidos no aplicativo.</p>
'''),
('terceiros','Serviços de terceiros','''
<ul><li><a href="https://firebase.google.com/terms" rel="noopener">Termos do Firebase</a></li>
<li><a href="https://docs.github.com/pt/site-policy/github-terms/github-terms-of-service" rel="noopener">Termos de serviço do GitHub</a></li>
<li><a href="https://openfreemap.org/tos/" rel="noopener">Termos do OpenFreeMap</a></li></ul>
<p>Google, Firebase, Android, GitHub, OpenStreetMap, Strava e outros nomes citados são marcas de seus titulares. O ELITE não tem afiliação com eles.</p>
'''),
]

# ---------------------------------------------------------------- HUB
def hub():
    cards = [
     ('termos.html','Termos de uso','Regras da conta, da competição online, do ranking, e responsabilidades de cada lado.','19 seções'),
     ('privacidade.html','Privacidade','Que dados coletamos, localização, quem vê o quê, retenção e seus direitos pela LGPD.','13 seções'),
     ('cookies.html','Cookies e armazenamento','O site não usa cookies. O que o site e o app guardam no seu aparelho.','5 seções'),
     ('uso-aceitavel.html','Uso aceitável','Competição justa, conduta, segurança nas corridas e como denunciar.','7 seções'),
     ('licencas.html','Licenças e créditos','OpenStreetMap, OpenFreeMap, fontes e bibliotecas abertas.','4 seções'),
    ]
    c = ''.join(f'<a class="lc" href="{h}" data-component="LegalCard"><h2 class="d">{t}</h2><p>{d}</p><small>{n}</small></a>' for h,t,d,n in cards)
    c += f'<a class="lc" href="mailto:{MAIL}" data-component="LegalCard"><h2 class="d">Fale com a gente</h2><p>Pedidos de dados, denúncias e dúvidas legais. Respondemos em até 15 dias.</p><small>{MAIL}</small></a>'
    return f'''<!doctype html>
<html lang="pt-BR">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1, viewport-fit=cover">
<title>Central legal | ELITE</title>
<meta name="description" content="Termos de uso, privacidade, cookies, uso aceitável e licenças do ELITE em um só lugar.">
<meta name="theme-color" content="#0A0B09">
<link rel="icon" href="assets/icon-192.png">
<link rel="stylesheet" href="legal.css">
</head>
<body data-screen="legal-hub">
{SYMS}
{top('legal.html')}
<main>
<div class="head"><div class="w">
 <h1 class="d" data-component="LegalTitle">Central legal</h1>
 <p class="lead">Tudo o que rege o uso do ELITE, escrito para ser lido. Se algo não estiver claro, escreva para a gente.</p>
 <div class="meta"><span>Vigência a partir de <b>{VIG}</b></span><span>Versão <b>{VER}</b></span></div>
</div></div>
<div class="w">
 <div class="cards">{c}</div>
 <section class="hist" id="historico"><h2>Histórico de alterações</h2>
 <ul style="padding:0">
  <li><b>{VIG}</b><span>Versão {VER}. Termos reescritos com regras de competição, ranking e Premium. Privacidade conforme a LGPD, com localização, retenção e direitos. Novas políticas de cookies, uso aceitável e licenças.</span></li>
  <li><b>21 de novembro de 2026</b><span>Versão anterior. Termos e privacidade resumidos, apenas sobre o site e o download.</span></li>
 </ul></section>
</div>
</main>
{footer()}
</body>
</html>
'''

pages = [
 ('termos.html','Termos de uso','As regras para usar o site e o aplicativo ELITE: conta, competição online, ranking, segurança e responsabilidades.',termos),
 ('privacidade.html','Política de privacidade','Quais dados o ELITE coleta, por quê, onde ficam, quem vê e como você exerce seus direitos pela LGPD.',priv),
 ('cookies.html','Cookies e armazenamento','O site do ELITE não usa cookies. Veja o que o site e o aplicativo guardam e com quem falam.',cook),
 ('uso-aceitavel.html','Uso aceitável','O que é esperado e o que é proibido ao usar o ELITE, principalmente nas competições.',aup),
 ('licencas.html','Licenças e créditos','Mapas, fontes e bibliotecas abertas usadas pelo ELITE e as licenças de cada uma.',lic),
]
for f,t,l,s in pages:
    open(os.path.join(OUT,f),'w',encoding='utf-8').write(page(f,t,l,s))
open(os.path.join(OUT,'legal.html'),'w',encoding='utf-8').write(hub())
import shutil
for f in ('legal.css','legal.js'): shutil.copy(f,os.path.join(OUT,f))
print('ok',[(f,len(s)) for f,_,_,s in pages])
