# Layout spec (dp = CSS px)

Screen: 393 x 10855.1 dp

## Fonts used  (loaded=false means the browser fell back — install the real font files in the native app!)
- EliteBody  loaded=True
- EliteStencil  loaded=True
- EliteDisplay  loaded=False
- ui-monospace  loaded=False

## Animations / transitions running or defined
- none active in this state

## Element tree (indent = nesting; x,y relative to screen)
- body  @(0,0) 393x10855.1
    color:rgb(236, 232, 218); background-color:rgb(10, 11, 9); font-family:EliteBody, Inter, system-ui, sans-serif; line-height:27.2px; overflow:hidden auto
  - svg  @(0,0) 0x0
      position:absolute; overflow:hidden
      svg: <svg width="0" height="0" style="position:absolute" aria-hidden="true"><symbol id="mark" viewBox="0 0 64 64"><path fill="#ECE8DA" d="M19.1 8H55.1L53.2 17H27.2L20.8 47H46.8L44.9 56H8.9Z"></path><path fill="#D12B2B" d="M25.1 27H45.1L43.1 36H23.1Z"></path></symbol></svg>
  - header.top  @(0,0) 393x105
      position:sticky; background-color:rgb(10, 11, 9); z-index:20
    - div.w  @(0,0) 393x104
        padding:0px 20px
      - div.bar  @(20,0) 353x60
          display:flex; justify-content:space-between; align-items:center
        - a.logo.st "ELITE" aria="ELITE, página inicial"  @(20,13) 115.7x34
            display:flex; align-items:center; gap:10px; font-family:EliteStencil, "Saira Stencil One", sans-serif; font-size:20px; line-height:34px; letter-spacing:4.8px
          - svg  @(20,16) 28x28
              overflow:hidden
              svg: <svg aria-hidden="true"><use href="#mark"></use></svg>
        - a.back "Voltar ao site"  @(264.8,8) 108.3x44
            display:flex; align-items:center; gap:6px; color:rgb(164, 166, 151); font-size:14px; line-height:23.8px
          - svg  @(264.8,22) 16x16
              overflow:hidden
              svg: <svg viewBox="0 0 24 24" aria-hidden="true"><path d="M15 18l-6-6 6-6"></path></svg>
      - nav.tabs aria="Documentos legais"  @(0,60) 393x44
          display:flex; gap:4px; padding:0px 20px; margin:0px -20px
        - a "Central legal"  @(20,60) 112.2x44
            display:flex; align-items:center; flex-shrink:0; padding:0px 14px; color:rgb(164, 166, 151); font-size:14px; font-weight:500; line-height:23.8px
        - a "Termos de uso"  @(136.2,60) 127.1x44
            display:flex; align-items:center; flex-shrink:0; padding:0px 14px; font-size:14px; font-weight:500; line-height:23.8px
        - a "Privacidade"  @(267.2,60) 107x44
            display:flex; align-items:center; flex-shrink:0; padding:0px 14px; color:rgb(164, 166, 151); font-size:14px; font-weight:500; line-height:23.8px
        - a "Cookies e armazenamento"  @(378.3,60) 206.3x44
            display:flex; align-items:center; flex-shrink:0; padding:0px 14px; color:rgb(164, 166, 151); font-size:14px; font-weight:500; line-height:23.8px
        - a "Uso aceitável"  @(588.5,60) 118x44
            display:flex; align-items:center; flex-shrink:0; padding:0px 14px; color:rgb(164, 166, 151); font-size:14px; font-weight:500; line-height:23.8px
        - a "Licenças e créditos"  @(710.5,60) 157.8x44
            display:flex; align-items:center; flex-shrink:0; padding:0px 14px; color:rgb(164, 166, 151); font-size:14px; font-weight:500; line-height:23.8px
  - main  @(0,105) 393x10081.9
    - div.head  @(0,105) 393x298.8
        padding:36px 0px 40px
      - div.w  @(0,141) 393x221.8
          padding:0px 20px
        - h1.d "Termos de uso"  @(20,141) 353x41.8
            margin:0px 0px 16px; font-family:EliteDisplay, "Barlow Condensed", "Roboto Condensed", "Arial Narrow", sans-serif; font-size:44px; font-weight:700; line-height:41.8px; letter-spacing:1.32px; font-variant-numeric:tabular-nums; text-transform:uppercase
        - p.lead "As regras para usar o site e o aplicativo ELITE: conta, competição online, ranking, segurança e responsabilidades."  @(20,198.8) 353x86.4
            color:rgb(164, 166, 151); font-size:18px; line-height:28.8px
        - div.meta  @(20,307.2) 353x55.6
            display:flex; gap:8px 24px; margin:22px 0px 0px; color:rgb(164, 166, 151); font-size:14px; line-height:23.8px
          - span "Vigência a partir de"  @(20,307.2) 302.6x23.8
            - b "23 de novembro de 2026"  @(153,310.2) 169.6x17
                color:rgb(236, 232, 218); font-weight:600
          - span "Versão"  @(20,339) 69.2x23.8
            - b "1.0"  @(70,342) 19.2x17
                color:rgb(236, 232, 218); font-weight:600
          - span  @(113.2,339) 153x23.8
            - a "Histórico de alterações"  @(113.2,342) 153x17
                color:rgb(163, 181, 101)
    - div.w.body  @(0,403.8) 393x9783.1
        display:grid; gap:32px; padding:40px 20px 88px; grid-template-columns:353px
      - details.toc  @(20,443.8) 353x732.3
          font-size:14px; line-height:23.8px
        - summary "Nesta página"  @(20,443.8) 353x48
            display:flex; justify-content:space-between; align-items:center; padding:0px 16px; background-color:rgb(22, 25, 17); border:1px solid rgba(236, 232, 218, 0.1); border-radius:14px; font-weight:600
          - svg  @(338,458.8) 18x18
              transform:matrix(-1, 0, 0, -1, 0, 0); overflow:hidden; transition:transform 0.18s cubic-bezier(0.2, 0.8, 0.2, 1)
              svg: <svg viewBox="0 0 24 24" aria-hidden="true"><path d="M6 9l6 6 6-6"></path></svg>
        - nav aria="Sumário"  @(20,491.8) 353x684.3
          - ol  @(20,491.8) 353x684.3
              display:grid; padding:8px 0px 0px; grid-template-columns:353px
            - li  @(20,499.8) 353x35.6
                display:list-item
              - a "Acordo e aceite"  @(20,499.8) 353x35.6
                  padding:8px 16px; color:rgb(164, 166, 151); line-height:19.6px
            - li  @(20,535.4) 353x35.6
                display:list-item
              - a "Quem oferece o ELITE"  @(20,535.4) 353x35.6
                  padding:8px 16px; color:rgb(164, 166, 151); line-height:19.6px
            - li  @(20,571) 353x35.6
                display:list-item
              - a "Contas"  @(20,571) 353x35.6
                  padding:8px 16px; color:rgb(164, 166, 151); line-height:19.6px
            - li  @(20,606.6) 353x35.6
                display:list-item
              - a "O aplicativo e a instalação"  @(20,606.6) 353x35.6
                  padding:8px 16px; color:rgb(164, 166, 151); line-height:19.6px
            - li  @(20,642.2) 353x35.6
                display:list-item
              - a "Competição online e ranking"  @(20,642.2) 353x35.6
                  padding:8px 16px; color:rgb(164, 166, 151); line-height:19.6px
            - li  @(20,677.8) 353x35.6
                display:list-item
              - a "Recursos Premium"  @(20,677.8) 353x35.6
                  padding:8px 16px; color:rgb(164, 166, 151); line-height:19.6px
            - li  @(20,713.3) 353x35.6
                display:list-item
              - a "Seu conteúdo e a licença que nos dá"  @(20,713.3) 353x35.6
                  padding:8px 16px; color:rgb(164, 166, 151); line-height:19.6px
            - li  @(20,748.9) 353x35.6
                display:list-item
              - a "Segurança física, localização e saúde"  @(20,748.9) 353x35.6
                  padding:8px 16px; color:rgb(164, 166, 151); line-height:19.6px
            - li  @(20,784.5) 353x35.6
                display:list-item
              - a "Visibilidade e controles"  @(20,784.5) 353x35.6
                  padding:8px 16px; color:rgb(164, 166, 151); line-height:19.6px
            - li  @(20,820.1) 353x35.6
                display:list-item
              - a "Serviços de terceiros"  @(20,820.1) 353x35.6
                  padding:8px 16px; color:rgb(164, 166, 151); line-height:19.6px
            - li  @(20,855.7) 353x35.6
                display:list-item
              - a "Propriedade intelectual"  @(20,855.7) 353x35.6
                  padding:8px 16px; color:rgb(164, 166, 151); line-height:19.6px
            - li  @(20,891.3) 353x35.6
                display:list-item
              - a "Versões em evolução"  @(20,891.3) 353x35.6
                  padding:8px 16px; color:rgb(164, 166, 151); line-height:19.6px
            - li  @(20,926.9) 353x35.6
                display:list-item
              - a "Disponibilidade e garantias"  @(20,926.9) 353x35.6
                  padding:8px 16px; color:rgb(164, 166, 151); line-height:19.6px
            - li  @(20,962.5) 353x35.6
                display:list-item
              - a "Limitação de responsabilidade"  @(20,962.5) 353x35.6
                  padding:8px 16px; color:rgb(164, 166, 151); line-height:19.6px
            - li  @(20,998.1) 353x35.6
                display:list-item
              - a "Suspensão e encerramento"  @(20,998.1) 353x35.6
                  padding:8px 16px; color:rgb(164, 166, 151); line-height:19.6px
            - li  @(20,1033.7) 353x35.6
                display:list-item
              - a "Alterações destes Termos"  @(20,1033.7) 353x35.6
                  padding:8px 16px; color:rgb(164, 166, 151); line-height:19.6px
            - li  @(20,1069.3) 353x35.6
                display:list-item
              - a "Lei aplicável e foro"  @(20,1069.3) 353x35.6
                  padding:8px 16px; color:rgb(164, 166, 151); line-height:19.6px
            - li  @(20,1104.9) 353x35.6
                display:list-item
              - a "Disposições gerais"  @(20,1104.9) 353x35.6
                  padding:8px 16px; color:rgb(164, 166, 151); line-height:19.6px
            - li  @(20,1140.5) 353x35.6
                display:list-item
              - a "Contato"  @(20,1140.5) 353x35.6
                  padding:8px 16px; color:rgb(164, 166, 151); line-height:19.6px
      - article.doc  @(20,1208.1) 353x8890.9
        - section#acordo  @(20,1208.1) 353x444.6
            padding:0px 0px 36px
          - h2 "Acordo e aceite"  @(20,1208.1) 353x31.2
              margin:0px 0px 12px; font-size:24px; font-weight:650; line-height:31.2px; letter-spacing:-0.24px
            - span.n "1"  @(20,1209.1) 15.3x29
                margin:0px 10px 0px 0px; color:rgb(163, 181, 101); font-variant-numeric:tabular-nums
          - p "Estes Termos de uso regem o seu acesso ao site e ao aplicativo Android (pacote ), em conjunto chamados de "Serviços". Ao instalar o aplicativo, criar uma conta ou usar o site, você declara que leu e aceita estes Termos, a , a e a ."  @(20,1251.3) 353x244.7
              color:rgb(164, 166, 151)
            - strong "elitesch.web.app"  @(50.9,1281.4) 131.6x20
                color:rgb(236, 232, 218); font-weight:600
            - strong "ELITE"  @(20,1308.6) 43.3x20
                color:rgb(236, 232, 218); font-weight:600
            - code "com.elite.sch.app"  @(129.5,1311.6) 147.1x19
                padding:1px 6px; color:rgb(236, 232, 218); background-color:rgb(29, 33, 22); border:1px solid rgba(236, 232, 218, 0.1); border-radius:6px; font-family:ui-monospace, SFMono-Regular, Menlo, monospace; font-size:13px
            - a "Política de privacidade"  @(20,1417.4) 169.9x20
                color:rgb(163, 181, 101)
            - a "Política de uso aceitável"  @(20,1417.4) 301.6x47.2
                color:rgb(163, 181, 101)
            - a "Política de cookies e armazenamento"  @(20,1444.6) 252.1x47.2
                color:rgb(163, 181, 101)
          - p "Se você não concorda com algum desses documentos, não use os Serviços. Você pode apagar os dados do aparelho e desinstalar o aplicativo a qualquer momento."  @(20,1507.9) 353x108.8
              margin:12px 0px 0px; color:rgb(164, 166, 151)
        - section#quem-somos  @(20,1652.7) 353x335.9
            padding:0px 0px 36px
          - h2 "Quem oferece o ELITE"  @(20,1652.7) 353x31.2
              margin:0px 0px 12px; font-size:24px; font-weight:650; line-height:31.2px; letter-spacing:-0.24px
            - span.n "2"  @(20,1653.7) 15.3x29
                margin:0px 10px 0px 0px; color:rgb(163, 181, 101); font-variant-numeric:tabular-nums
          - p "Os Serviços são oferecidos por , responsável pelo ELITE e controlador dos dados pessoais descritos na Política de privacidade. Contato: ."  @(20,1695.9) 353x135.9
              color:rgb(164, 166, 151)
            - strong "{{RESPONSAVEL}}"  @(20,1726.1) 144.8x20
                color:rgb(236, 232, 218); font-weight:600
            - a "{{EMAIL_CONTATO}}"  @(20,1807.6) 158.1x20
                color:rgb(163, 181, 101)
          - p "O ELITE é um projeto independente. Não é afiliado, patrocinado ou endossado por Google, GitHub, Strava ou qualquer outra empresa citada nestes documentos."  @(20,1843.8) 353x108.8
              margin:12px 0px 0px; color:rgb(164, 166, 151)
        - section#conta  @(20,1988.6) 353x838.5
            padding:0px 0px 36px
          - h2 "Contas"  @(20,1988.6) 353x31.2
              margin:0px 0px 12px; font-size:24px; font-weight:650; line-height:31.2px; letter-spacing:-0.24px
            - span.n "3"  @(20,1989.6) 15.3x29
                margin:0px 10px 0px 0px; color:rgb(163, 181, 101); font-variant-numeric:tabular-nums
          - h3 "Idade mínima"  @(20,2041.8) 353x28.9
              margin:22px 0px 6px; font-size:17px; font-weight:600; line-height:28.9px
          - p "Você precisa ter pelo menos 13 anos para criar uma conta. Se tiver menos de 18 anos, use o ELITE somente com ciência e consentimento de um responsável legal, que responde pelo uso. Detalhes sobre dados de menores estão na ."  @(20,2076.6) 353x163.1
              color:rgb(164, 166, 151)
            - a "Política de privacidade"  @(42.7,2215.6) 169.9x20
                color:rgb(163, 181, 101)
          - h3 "Cadastro"  @(20,2261.8) 353x28.9
              margin:22px 0px 6px; font-size:17px; font-weight:600; line-height:28.9px
          - p "Você pode entrar com sua conta Google ou com e-mail e senha, por meio do Firebase Authentication. Informe dados verdadeiros, mantenha uma conta pessoal e não compartilhe seu acesso. O nome de exibição vem da sua conta Google ou do cadastro e aparece para outros participantes nas salas e nos rankings."  @(20,2296.7) 353x217.5
              color:rgb(164, 166, 151)
          - h3 "Segurança"  @(20,2536.2) 353x28.9
              margin:22px 0px 6px; font-size:17px; font-weight:600; line-height:28.9px
          - p "Você é responsável por manter a senha e o aparelho protegidos e por avisar o contato acima se suspeitar de acesso indevido."  @(20,2571) 353x81.6
              color:rgb(164, 166, 151)
          - h3 "Sem conta"  @(20,2674.6) 353x28.9
              margin:22px 0px 6px; font-size:17px; font-weight:600; line-height:28.9px
          - p "Planos de treino, corridas livres, histórico e backups funcionam sem conta, apenas no aparelho. A competição online exige conta."  @(20,2709.5) 353x81.6
              color:rgb(164, 166, 151)
        - section#app  @(20,2827.1) 353x767.7
            padding:0px 0px 36px
          - h2 "O aplicativo e a instalação"  @(20,2827.1) 353x31.2
              margin:0px 0px 12px; font-size:24px; font-weight:650; line-height:31.2px; letter-spacing:-0.24px
            - span.n "4"  @(20,2828.1) 15.3x29
                margin:0px 10px 0px 0px; color:rgb(163, 181, 101); font-variant-numeric:tabular-nums
          - p "Concedemos a você uma licença pessoal, limitada, revogável, não exclusiva e intransferível para instalar e usar o aplicativo em aparelhos Android que você controla, para uso não comercial."  @(20,2870.3) 353x135.9
              color:rgb(164, 166, 151)
          - p "O aplicativo é distribuído como arquivo APK pelo do projeto, e não pela Google Play. O Android pede sua autorização para instalar apps de fontes externas. Instale somente o arquivo obtido a partir deste site ou do repositório oficial indicado nele. Cada release publica o tamanho e o código SHA-256 do arquivo para conferência."  @(20,3018.2) 353x217.5
              margin:12px 0px 0px; color:rgb(164, 166, 151)
            - strong "GitHub Releases"  @(56.7,3048.4) 126.5x20
                color:rgb(236, 232, 218); font-weight:600
          - p "Uma atualização só substitui a versão instalada quando é assinada com a mesma chave. Se a chave for diferente, o Android exigirá desinstalar antes, e os dados locais podem ser perdidos. Por isso, antes de desinstalar (Perfil, Privacidade e dados)."  @(20,3247.7) 353x190.3
              margin:12px 0px 0px; color:rgb(164, 166, 151)
            - strong "exporte um backup"  @(20,3359.4) 315.3x47.2
                color:rgb(236, 232, 218); font-weight:600
          - p "O aplicativo consulta o GitHub ao abrir (no máximo uma vez a cada seis horas) para avisar sobre versões novas. A instalação sempre depende da sua confirmação."  @(20,3450) 353x108.8
              margin:12px 0px 0px; color:rgb(164, 166, 151)
        - section#competicao  @(20,3594.8) 353x1065.5
            padding:0px 0px 36px
          - h2 "Competição online e ranking"  @(20,3594.8) 353x31.2
              margin:0px 0px 12px; font-size:24px; font-weight:650; line-height:31.2px; letter-spacing:-0.24px
            - span.n "5"  @(20,3595.8) 15.3x29
                margin:0px 10px 0px 0px; color:rgb(163, 181, 101); font-variant-numeric:tabular-nums
          - p "A competição online reúne participantes em salas por distância (2,5K, 5K e 10K). Uma missão só começa com pelo menos 2 participantes, depois da contagem regressiva. Vence quem conclui a distância primeiro. Pontos de ranking, ligas e divisões são calculados por temporada, e ao final de cada temporada os pontos sofrem reset parcial."  @(20,3637.9) 353x217.5
              color:rgb(164, 166, 151)
          - h3 "Como os resultados são medidos"  @(20,3877.4) 353x28.9
              margin:22px 0px 6px; font-size:17px; font-weight:600; line-height:28.9px
          - p "Distância, tempo e ritmo são medidos pelo GPS do seu aparelho e enviados por ele. O aplicativo descarta leituras com baixa precisão, valores inválidos e localização marcada como simulada pelo Android. Mesmo assim, e o resultado exibido logo após a chegada pode ser provisório até a sincronização com o servidor."  @(20,3912.3) 353x244.7
              color:rgb(164, 166, 151)
            - strong "a medição por GPS tem margem de erro"  @(20,4051.3) 321.5x47.2
                color:rgb(236, 232, 218); font-weight:600
          - h3 "Integridade e desclassificação"  @(20,4179) 353x28.9
              margin:22px 0px 6px; font-size:17px; font-weight:600; line-height:28.9px
          - p "Podemos recusar, corrigir ou remover resultados, pontos, conquistas e posições que pareçam fabricados, adulterados ou obtidos fora das regras da , e podemos suspender a conta de quem faz isso. Decisões sobre resultados duvidosos consideram os dados disponíveis e a nossa avaliação de boa-fé."  @(20,4213.9) 353x217.5
              color:rgb(164, 166, 151)
            - a "Política de uso aceitável"  @(160.9,4298.5) 180.5x20
                color:rgb(163, 181, 101)
          - h3 "Sem garantia de prêmio"  @(20,4453.4) 353x28.9
              margin:22px 0px 6px; font-size:17px; font-weight:600; line-height:28.9px
          - p "Posições, insígnias, bordas e cards de temporada são reconhecimentos dentro do aplicativo e não têm valor em dinheiro. Qualquer premiação futura será regulada por regras próprias, divulgadas antes."  @(20,4488.3) 353x135.9
              color:rgb(164, 166, 151)
        - section#premium  @(20,4660.2) 353x471.8
            padding:0px 0px 36px
          - h2 "Recursos Premium"  @(20,4660.2) 353x31.2
              margin:0px 0px 12px; font-size:24px; font-weight:650; line-height:31.2px; letter-spacing:-0.24px
            - span.n "6"  @(20,4661.2) 15.3x29
                margin:0px 10px 0px 0px; color:rgb(163, 181, 101); font-variant-numeric:tabular-nums
          - p "Alguns recursos, incluindo a competição online, aparecem no aplicativo com o selo Premium. As condições de acesso (gratuito, período de teste ou pago) são exibidas dentro do aplicativo antes de você usar o recurso."  @(20,4703.4) 353x135.9
              color:rgb(164, 166, 151)
          - p "Se houver cobrança, ela será informada de forma clara, com valor, periodicidade, forma de cancelamento e prazo de arrependimento conforme o Código de Defesa do Consumidor. Não cobramos nada por meio do site. Podemos alterar ou encerrar recursos gratuitos ou pagos, avisando com antecedência razoável quando houver impacto relevante."  @(20,4851.4) 353x244.7
              margin:12px 0px 0px; color:rgb(164, 166, 151)
        - section#conteudo  @(20,5132) 353x557.4
            padding:0px 0px 36px
          - h2 "Seu conteúdo e a licença que nos dá"  @(20,5132) 353x62.4
              margin:0px 0px 12px; font-size:24px; font-weight:650; line-height:31.2px; letter-spacing:-0.24px
            - span.n "7"  @(20,5133) 15.3x29
                margin:0px 10px 0px 0px; color:rgb(163, 181, 101); font-variant-numeric:tabular-nums
          - p "Os dados que você gera (rotas, tempos, treinos, anotações, resultados e nome de exibição) continuam sendo seus. Para operar os Serviços, você nos concede uma licença não exclusiva, gratuita e mundial para armazenar, processar e exibir esse conteúdo manter sua conta, montar salas e rankings, gerar o card de compartilhamento que você pedir e prestar suporte."  @(20,5206.4) 353x271.9
              color:rgb(164, 166, 151)
            - strong "apenas na medida necessária para"  @(20,5372.5) 266x20
                color:rgb(236, 232, 218); font-weight:600
          - p "Não usamos seu nome, imagem ou resultados em publicidade. Os cards de compartilhamento são gerados no seu aparelho e só saem dele se você os compartilhar. Você garante que tem direito sobre o conteúdo que fornece."  @(20,5490.3) 353x163.1
              margin:12px 0px 0px; color:rgb(164, 166, 151)
        - section#seguranca  @(20,5689.4) 353x776.5
            padding:0px 0px 36px
          - h2 "Segurança física, localização e saúde"  @(20,5689.4) 353x62.4
              margin:0px 0px 12px; font-size:24px; font-weight:650; line-height:31.2px; letter-spacing:-0.24px
            - span.n "8"  @(20,5690.4) 15.3x29
                margin:0px 10px 0px 0px; color:rgb(163, 181, 101); font-variant-numeric:tabular-nums
          - div.callout.warn  @(20,5767.8) 353x199.1
              padding:16px 18px; margin:16px 0px; background-color:rgb(22, 25, 17); border-radius:12px
            - p "Você corre por sua conta e risco. Escolha locais seguros, respeite o trânsito e a sinalização e não olhe para a tela enquanto se move. Nenhum resultado vale uma lesão."  @(41,5784.8) 313x165.1
              - b "Correr envolve risco."  @(41,5784.8) 313x27.2
                  margin:0px 0px 2px; font-weight:700
          - p "O ELITE é uma ferramenta de treino e competição recreativa. Os planos e ajustes são gerados por regras do aplicativo e . Em caso de dor, tontura, falta de ar ou outro sintoma, pare e procure atendimento. Se tiver dúvida sobre sua saúde, consulte um médico antes de começar. O mesmo aviso está em Perfil, Privacidade e dados, no aplicativo."  @(20,5982.9) 353x271.9
              color:rgb(164, 166, 151)
            - strong "não substituem avaliação, diagnóstico ou orientação de médico ou educador físico"  @(20,6040.3) 320.6x74.4
                color:rgb(236, 232, 218); font-weight:600
          - p "O aplicativo usa a localização do aparelho durante a corrida. Em competições, seu progresso (distância, tempo e ritmo) fica visível para os demais participantes da sala. Você decide se participa. Veja ."  @(20,6266.8) 353x163.1
              margin:12px 0px 0px; color:rgb(164, 166, 151)
            - a "como tratamos a localização"  @(20,6378.5) 343.2x47.2
                color:rgb(163, 181, 101)
        - section#visibilidade  @(20,6465.9) 353x444.6
            padding:0px 0px 36px
          - h2 "Visibilidade e controles"  @(20,6465.9) 353x31.2
              margin:0px 0px 12px; font-size:24px; font-weight:650; line-height:31.2px; letter-spacing:-0.24px
            - span.n "9"  @(20,6466.9) 15.3x29
                margin:0px 10px 0px 0px; color:rgb(163, 181, 101); font-variant-numeric:tabular-nums
          - p "Treinos livres, plano, histórico, rotas e anotações ficam . Só dados da competição online são enviados ao servidor: nome de exibição, estado (UF), pontuação, e resultados de missões em que você entra. Esses dados podem ser vistos por outros usuários autenticados nas salas e nos rankings (Global, Meu estado, Temporada atual e Geral histórico)."  @(20,6509.1) 353x244.7
              color:rgb(164, 166, 151)
            - strong "somente no seu aparelho"  @(148.7,6539.3) 193.1x20
                color:rgb(236, 232, 218); font-weight:600
          - p "Você controla o que envia ao decidir entrar ou não em missões, e pode sair da sala, exportar seus dados locais, apagar tudo do aparelho e pedir a exclusão da conta. Veja ."  @(20,6765.8) 353x108.8
              margin:12px 0px 0px; color:rgb(164, 166, 151)
            - a "Seus direitos"  @(257.5,6850.4) 96.8x20
                color:rgb(163, 181, 101)
        - section#terceiros  @(20,6910.5) 353x405.4
            padding:0px 0px 36px
          - h2 "Serviços de terceiros"  @(20,6910.5) 353x31.2
              margin:0px 0px 12px; font-size:24px; font-weight:650; line-height:31.2px; letter-spacing:-0.24px
            - span.n "10"  @(20,6911.5) 30.5x29
                margin:0px 10px 0px 0px; color:rgb(163, 181, 101); font-variant-numeric:tabular-nums
          - p "O ELITE depende de serviços de terceiros, cada um com termos próprios: (login, banco de dados da competição e hospedagem do site), (distribuição e verificação de versões), (mapas) e o mecanismo de voz do Android (avisos falados durante a corrida). Não controlamos esses serviços e não respondemos por falhas ou condutas deles, sem prejuízo dos nossos deveres legais. Lista completa em ."  @(20,6953.7) 353x326.3
              color:rgb(164, 166, 151)
            - strong "Google Firebase"  @(20,6983.9) 288.6x47.2
                color:rgb(236, 232, 218); font-weight:600
            - strong "GitHub"  @(293,7038.3) 53.3x20
                color:rgb(236, 232, 218); font-weight:600
            - strong "OpenFreeMap e OpenStreetMap"  @(20,7092.7) 247.7x20
                color:rgb(236, 232, 218); font-weight:600
            - a "Licenças e créditos"  @(20,7228.6) 339x47.2
                color:rgb(163, 181, 101)
        - section#propriedade  @(20,7316) 353x351.1
            padding:0px 0px 36px
          - h2 "Propriedade intelectual"  @(20,7316) 353x31.2
              margin:0px 0px 12px; font-size:24px; font-weight:650; line-height:31.2px; letter-spacing:-0.24px
            - span.n "11"  @(20,7317) 30.5x29
                margin:0px 10px 0px 0px; color:rgb(163, 181, 101); font-variant-numeric:tabular-nums
          - p "O nome ELITE, a marca, o design, o código e o conteúdo dos Serviços pertencem a {{RESPONSAVEL}} ou a seus licenciantes. Fontes e bibliotecas abertas seguem suas próprias licenças, descritas em . Marcas de terceiros citadas pertencem aos seus titulares. Você não pode copiar, descompilar, revender, automatizar o acesso em massa ou criar obras derivadas dos Serviços, salvo quando a lei permitir."  @(20,7359.2) 353x271.9
              color:rgb(164, 166, 151)
            - a "Licenças e créditos"  @(20,7470.9) 318.4x47.2
                color:rgb(163, 181, 101)
        - section#beta  @(20,7667) 353x269.5
            padding:0px 0px 36px
          - h2 "Versões em evolução"  @(20,7667) 353x31.2
              margin:0px 0px 12px; font-size:24px; font-weight:650; line-height:31.2px; letter-spacing:-0.24px
            - span.n "12"  @(20,7668) 30.5x29
                margin:0px 10px 0px 0px; color:rgb(163, 181, 101); font-variant-numeric:tabular-nums
          - p "O ELITE está em desenvolvimento ativo. Funções podem mudar, ser corrigidas ou removidas, e temporadas, ligas e regras de pontuação podem ser ajustadas. Fazemos o possível para preservar seus dados locais entre versões, mas recomendamos manter backup."  @(20,7710.2) 353x190.3
              color:rgb(164, 166, 151)
        - section#garantias  @(20,7936.5) 353x378.3
            padding:0px 0px 36px
          - h2 "Disponibilidade e garantias"  @(20,7936.5) 353x31.2
              margin:0px 0px 12px; font-size:24px; font-weight:650; line-height:31.2px; letter-spacing:-0.24px
            - span.n "13"  @(20,7937.5) 30.5x29
                margin:0px 10px 0px 0px; color:rgb(163, 181, 101); font-variant-numeric:tabular-nums
          - p "Os Serviços são fornecidos "como estão" e conforme disponíveis, na medida permitida pela lei. A competição online depende de internet, GPS, do Firebase e do GitHub, e pode ficar indisponível, atrasada ou imprecisa. Não garantimos funcionamento ininterrupto, ausência de erros, nem que o GPS registre exatamente o percurso. Nada nestes Termos exclui direitos que a lei brasileira, incluindo o Código de Defesa do Consumidor, assegura a você."  @(20,7979.7) 353x299.1
              color:rgb(164, 166, 151)
        - section#responsabilidade  @(20,8314.8) 353x355.1
            padding:0px 0px 36px
          - h2 "Limitação de responsabilidade"  @(20,8314.8) 353x62.4
              margin:0px 0px 12px; font-size:24px; font-weight:650; line-height:31.2px; letter-spacing:-0.24px
            - span.n "14"  @(20,8315.8) 30.5x29
                margin:0px 10px 0px 0px; color:rgb(163, 181, 101); font-variant-numeric:tabular-nums
          - p "Na medida permitida em lei, não respondemos por danos indiretos, lucros cessantes ou perda de dados decorrentes do uso ou da impossibilidade de uso dos Serviços, nem por lesões ou acidentes ocorridos durante atividades físicas, que são responsabilidade de quem as pratica. Essa limitação não se aplica a dolo, culpa grave ou a danos que a lei não permita limitar."  @(20,8389.2) 353x244.7
              color:rgb(164, 166, 151)
        - section#encerramento  @(20,8669.9) 353x378.3
            padding:0px 0px 36px
          - h2 "Suspensão e encerramento"  @(20,8669.9) 353x31.2
              margin:0px 0px 12px; font-size:24px; font-weight:650; line-height:31.2px; letter-spacing:-0.24px
            - span.n "15"  @(20,8670.9) 30.5x29
                margin:0px 10px 0px 0px; color:rgb(163, 181, 101); font-variant-numeric:tabular-nums
          - p "Você pode parar de usar os Serviços quando quiser e pedir a exclusão da conta. Podemos suspender ou encerrar contas que violem estes Termos ou a Política de uso aceitável, que coloquem outras pessoas em risco ou que exijam isso por determinação legal, informando o motivo sempre que possível. Depois do encerramento, as cláusulas que por natureza devam continuar (propriedade intelectual, limitação de responsabilidade e foro) permanecem em vigor."  @(20,8713) 353x299.1
              color:rgb(164, 166, 151)
        - section#alteracoes  @(20,9048.1) 353x269.5
            padding:0px 0px 36px
          - h2 "Alterações destes Termos"  @(20,9048.1) 353x31.2
              margin:0px 0px 12px; font-size:24px; font-weight:650; line-height:31.2px; letter-spacing:-0.24px
            - span.n "16"  @(20,9049.1) 30.5x29
                margin:0px 10px 0px 0px; color:rgb(163, 181, 101); font-variant-numeric:tabular-nums
          - p "Podemos atualizar estes Termos. Mudanças relevantes serão avisadas no aplicativo e nesta página, com a data de vigência atualizada e registro no . Continuar usando os Serviços depois da vigência significa aceitar a nova versão. Se você não concordar, pode encerrar a conta."  @(20,9091.3) 353x190.3
              color:rgb(164, 166, 151)
            - a "histórico de alterações"  @(105,9175.9) 170.6x20
                color:rgb(163, 181, 101)
        - section#lei  @(20,9317.6) 353x269.5
            padding:0px 0px 36px
          - h2 "Lei aplicável e foro"  @(20,9317.6) 353x31.2
              margin:0px 0px 12px; font-size:24px; font-weight:650; line-height:31.2px; letter-spacing:-0.24px
            - span.n "17"  @(20,9318.6) 30.5x29
                margin:0px 10px 0px 0px; color:rgb(163, 181, 101); font-variant-numeric:tabular-nums
          - p "Estes Termos seguem as leis do Brasil. Antes de qualquer medida judicial, procure o contato abaixo para tentarmos resolver o assunto. Se não houver solução, o foro é o do , conforme o Código de Defesa do Consumidor. Não exigimos arbitragem nem renúncia a ações coletivas."  @(20,9360.8) 353x190.3
              color:rgb(164, 166, 151)
            - strong "domicílio do consumidor"  @(20,9445.4) 349x47.2
                color:rgb(236, 232, 218); font-weight:600
        - section#gerais  @(20,9587.1) 353x296.7
            padding:0px 0px 36px
          - h2 "Disposições gerais"  @(20,9587.1) 353x31.2
              margin:0px 0px 12px; font-size:24px; font-weight:650; line-height:31.2px; letter-spacing:-0.24px
            - span.n "18"  @(20,9588.1) 30.5x29
                margin:0px 10px 0px 0px; color:rgb(163, 181, 101); font-variant-numeric:tabular-nums
          - p "Estes Termos e os documentos citados formam o acordo completo entre você e {{RESPONSAVEL}} sobre os Serviços. Se uma cláusula for considerada inválida, as demais continuam valendo. A omissão em exercer um direito não significa renúncia a ele. Você não pode transferir sua posição neste acordo sem autorização."  @(20,9630.3) 353x217.5
              color:rgb(164, 166, 151)
        - section#contato  @(20,9883.8) 353x215.1
            padding:0px 0px 36px
          - h2 "Contato"  @(20,9883.8) 353x31.2
              margin:0px 0px 12px; font-size:24px; font-weight:650; line-height:31.2px; letter-spacing:-0.24px
            - span.n "19"  @(20,9884.8) 30.5x29
                margin:0px 10px 0px 0px; color:rgb(163, 181, 101); font-variant-numeric:tabular-nums
          - p "Dúvidas, pedidos e denúncias: . Problemas técnicos também podem ser relatados no . Não envie senhas nem dados sensíveis nesse repositório."  @(20,9927) 353x135.9
              color:rgb(164, 166, 151)
            - a "{{EMAIL_CONTATO}}"  @(20,9957.2) 158.1x20
                color:rgb(163, 181, 101)
            - a "repositório público do projeto"  @(20,9984.4) 327.5x47.2
                color:rgb(163, 181, 101)
  - footer  @(0,10186.9) 393x668.2
      padding:40px 0px 48px; color:rgb(164, 166, 151); background-color:rgb(16, 18, 13); font-size:14px; line-height:23.8px
    - div.w  @(0,10227.9) 393x579.2
        display:grid; gap:28px; padding:0px 20px; grid-template-columns:353px
      - div  @(20,10227.9) 353x92.4
        - span.st "ELITE"  @(20,10228.9) 54.4x22
            color:rgb(236, 232, 218); font-family:EliteStencil, "Saira Stencil One", sans-serif; letter-spacing:3.36px
        - p "Foco, missão dada, missão cumprida."  @(20,10260.7) 320x23.8
            margin:8px 0px 0px
        - p "© 2026 ELITE. Responsável: {{RESPONSAVEL}}."  @(20,10296.5) 353x23.8
            margin:12px 0px 0px
      - div.cols  @(20,10348.3) 353x458.8
          display:grid; gap:24px; grid-template-columns:164.5px 164.5px
        - div  @(20,10348.3) 164.5x309.4
          - h4 "Documentos"  @(20,10348.3) 164.5x23.8
              margin:0px 0px 8px; color:rgb(236, 232, 218); font-weight:600
          - ul  @(20,10380.1) 164.5x277.6
              display:grid; gap:2px; grid-template-columns:164.5px
            - li  @(20,10380.1) 164.5x44
                display:list-item
              - a "Central legal"  @(20,10380.1) 83.1x44
                  display:inline-flex; align-items:center
            - li  @(20,10426.1) 164.5x44
                display:list-item
              - a "Termos de uso"  @(20,10426.1) 98.3x44
                  display:inline-flex; align-items:center
            - li  @(20,10472.1) 164.5x44
                display:list-item
              - a "Privacidade"  @(20,10472.1) 78x44
                  display:inline-flex; align-items:center
            - li  @(20,10518.1) 164.5x47.6
                display:list-item
              - a "Cookies e armazenamento"  @(20,10518.1) 164.5x47.6
                  display:inline-flex; align-items:center
            - li  @(20,10567.7) 164.5x44
                display:list-item
              - a "Uso aceitável"  @(20,10567.7) 89x44
                  display:inline-flex; align-items:center
            - li  @(20,10613.7) 164.5x44
                display:list-item
              - a "Licenças e créditos"  @(20,10613.7) 128.6x44
                  display:inline-flex; align-items:center
        - div  @(208.5,10348.3) 164.5x309.4
          - h4 "Aplicativo"  @(208.5,10348.3) 164.5x23.8
              margin:0px 0px 8px; color:rgb(236, 232, 218); font-weight:600
          - ul  @(208.5,10380.1) 164.5x136
              display:grid; gap:2px; grid-template-columns:164.5px
            - li  @(208.5,10380.1) 164.5x44
                display:list-item
              - a "Baixar o APK"  @(208.5,10380.1) 85.5x44
                  display:inline-flex; align-items:center
            - li  @(208.5,10426.1) 164.5x44
                display:list-item
              - a "Dúvidas frequentes"  @(208.5,10426.1) 129.1x44
                  display:inline-flex; align-items:center
            - li  @(208.5,10472.1) 164.5x44
                display:list-item
              - a "Relatar um problema"  @(208.5,10472.1) 136.7x44
                  display:inline-flex; align-items:center
        - div  @(20,10681.7) 164.5x125.4
          - h4 "Contato"  @(20,10681.7) 164.5x23.8
              margin:0px 0px 8px; color:rgb(236, 232, 218); font-weight:600
          - ul  @(20,10713.5) 164.5x93.6
              display:grid; gap:2px; grid-template-columns:164.5px
            - li  @(20,10713.5) 164.5x44
                display:list-item
              - a "{{EMAIL_CONTATO}}"  @(20,10713.5) 139.2x44
                  display:inline-flex; align-items:center
            - li "Privacidade e dados: mesmo e-mail"  @(20,10759.5) 164.5x47.6
                display:list-item
