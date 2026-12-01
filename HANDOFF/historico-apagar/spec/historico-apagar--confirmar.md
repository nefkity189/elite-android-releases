# Layout spec (dp = CSS px)

Screen: 393 x 851 dp

## Design tokens (:root)
- `--bg`: #0A0B09
- `--surface`: #10120D
- `--card`: #161911
- `--card-elevated`: #1D2116
- `--line`: rgba(236,232,218,.10)
- `--line-strong`: rgba(236,232,218,.18)
- `--text`: #ECE8DA
- `--muted`: #8F9384
- `--dim`: #5E6255
- `--olive`: #A3B565
- `--olive-soft`: rgba(163,181,101,.14)
- `--on-olive`: #0E1306
- `--red`: #D12B2B
- `--red-text`: #F0837E
- `--on-red`: #FFF4F2
- `--scrim`: rgba(0,0,0,.62)
- `--radius-card`: 16px
- `--gutter`: 16px
- `--display`: "Barlow Condensed","Arial Narrow",sans-serif
- `--body`: "Inter",system-ui,sans-serif

## Fonts used  (loaded=false means the browser fell back — install the real font files in the native app!)
- Inter  loaded=True
- Barlow Condensed  loaded=False

## Media queries (responsive rules to port)
- `@media (max-width: 480px)`
- `@media (prefers-reduced-motion: reduce)`

## Animations / transitions running or defined
- none active in this state

## Element tree (indent = nesting; x,y relative to screen)
- main.phone  @(0,0) 393x851
    display:flex; position:relative; flex-direction:column; background-color:rgb(10, 11, 9); overflow:hidden
  - header.bar  @(0,0) 393x64
      display:flex; align-items:center; flex-shrink:0; padding:0px 16px 0px 4px
    - button.icon-btn aria="Voltar"  @(4,8) 48x48
        display:flex; justify-content:center; align-items:center; flex-shrink:0; border-radius:24px
      - svg  @(16,20) 24x24
          flex-shrink:0; overflow:hidden
          svg: <svg viewBox="0 0 24 24" aria-hidden="true"><path d="M15 5l-7 7 7 7"></path></svg>
    - h1 "Progresso"  @(52,20) 88.7x24
        font-size:18px; font-weight:600; line-height:24px
  - div#list.scroll  @(0,64) 393x787
      display:flex; flex-direction:column; flex-grow:1; gap:12px; padding:4px 16px 120px; overflow:hidden auto
    - div.head  @(20,72) 353x28
        display:flex; justify-content:space-between; align-items:center; margin:4px 4px 0px
      - h2 "Histórico de Corridas"  @(20,74) 176.1x24
          font-size:17px; font-weight:700; line-height:24px
      - span#count.count "6 corridas"  @(285.2,72) 87.8x28
          display:flex; align-items:center; padding:0px 12px; color:rgb(143, 147, 132); background-color:rgb(29, 33, 22); border-radius:14px; font-size:13px; font-weight:600
    - p#hint.hint "Segure uma corrida e arraste para o lado para apagar."  @(20,108) 353x18
        margin:-4px 4px 4px; color:rgb(143, 147, 132); font-size:13px; line-height:18px
    - div.row  @(16,142) 361x96
        position:relative; flex-shrink:0; border-radius:16px; overflow:hidden; transition:height 0.2s cubic-bezier(0.4, 0, 0.2, 1), margin 0.2s cubic-bezier(0.4, 0, 0.2, 1), opacity 0.2s linear
      - div.back  @(16,142) 361x96
          display:flex; position:absolute; justify-content:flow-start; align-items:center; padding:0px 24px; color:rgb(255, 244, 242); background-color:rgb(209, 43, 43); opacity:0
        - div.tr  @(44.2,180.2) 19.6x19.6
            display:flex; align-items:center; gap:10px; opacity:0; transform:matrix(0.7, 0, 0, 0.7, 0, 0)
          - svg  @(44.2,180.2) 19.6x19.6
              flex-shrink:0; overflow:hidden
              svg: <svg viewBox="0 0 24 24" aria-hidden="true"><path d="M4 7h16M9 7V4h6v3M6 7l1 13h10l1-13M10 11v6M14 11v6"></path></svg>
          - span  [display:none]
      - button.run aria="Hoje, 06:12, Corrida livre, 5,02 quilômetros, 28:41, ritmo 5:43 por quilômetro. Ações: apagar corrida"  @(16,142) 361x96
          display:flex; position:relative; flex-direction:column; justify-content:space-between; padding:14px 16px; background-color:rgb(22, 25, 17); border:1px solid rgba(236, 232, 218, 0.1); border-radius:16px; transform:matrix(1, 0, 0, 1, 0, 0); z-index:1; transition:transform 0.26s cubic-bezier(0.34, 1.4, 0.64, 1), box-shadow 0.16s ease-out, border-color 0.16s ease-out
        - div.top  @(33,157) 327x24
            display:flex; justify-content:space-between; align-items:center
          - span.when "Hoje, 06:12"  @(33,160) 68.8x18
              color:rgb(143, 147, 132); font-size:13px; line-height:18px
          - span.chip.free "Corrida livre"  @(268.6,157) 91.4x24
              display:flex; align-items:center; padding:0px 10px; color:rgb(163, 181, 101); background-color:rgba(163, 181, 101, 0.14); border-radius:12px; font-size:12px; font-weight:600; line-height:16px
        - div.stats  @(33,184) 327x39
            display:grid; align-items:end; gap:8px; grid-template-columns:116.625px 97.1875px 97.1875px
          - div.big "5,02"  @(33,184) 116.6x39
              font-family:"Barlow Condensed", "Arial Narrow", sans-serif; font-size:32px; font-weight:600; line-height:32px; font-variant-numeric:tabular-nums
            - small "km"  @(98.3,198) 20x17
                margin:0px 0px 0px 3px; color:rgb(143, 147, 132); font-size:15px; font-weight:500
          - div.mid "28:41"  @(157.6,187) 97.2x36
              font-size:15px; font-weight:500; font-variant-numeric:tabular-nums
            - small "tempo"  @(157.6,207) 97.2x16
                color:rgb(143, 147, 132); font-size:12px; font-weight:400; line-height:16px
          - div.mid "5:43"  @(262.8,187) 97.2x36
              font-size:15px; font-weight:500; font-variant-numeric:tabular-nums
            - small "ritmo por km"  @(262.8,207) 97.2x16
                color:rgb(143, 147, 132); font-size:12px; font-weight:400; line-height:16px
    - div.row  @(16,250) 361x96
        position:relative; flex-shrink:0; border-radius:16px; overflow:hidden; transition:height 0.2s cubic-bezier(0.4, 0, 0.2, 1), margin 0.2s cubic-bezier(0.4, 0, 0.2, 1), opacity 0.2s linear
      - div.back  @(16,250) 361x96
          display:flex; position:absolute; justify-content:flow-start; align-items:center; padding:0px 24px; color:rgb(255, 244, 242); background-color:rgb(209, 43, 43); opacity:0
        - div.tr  @(44.2,288.2) 19.6x19.6
            display:flex; align-items:center; gap:10px; opacity:0; transform:matrix(0.7, 0, 0, 0.7, 0, 0)
          - svg  @(44.2,288.2) 19.6x19.6
              flex-shrink:0; overflow:hidden
              svg: <svg viewBox="0 0 24 24" aria-hidden="true"><path d="M4 7h16M9 7V4h6v3M6 7l1 13h10l1-13M10 11v6M14 11v6"></path></svg>
          - span  [display:none]
      - button.run aria="Ontem, 18:40, Treino 5k, 3,10 quilômetros, 19:05, ritmo 6:09 por quilômetro. Ações: apagar corrida"  @(16,250) 361x96
          display:flex; position:relative; flex-direction:column; justify-content:space-between; padding:14px 16px; background-color:rgb(22, 25, 17); border:1px solid rgba(236, 232, 218, 0.1); border-radius:16px; transform:matrix(1, 0, 0, 1, 0, 0); z-index:1; transition:transform 0.26s cubic-bezier(0.34, 1.4, 0.64, 1), box-shadow 0.16s ease-out, border-color 0.16s ease-out
        - div.top  @(33,265) 327x24
            display:flex; justify-content:space-between; align-items:center
          - span.when "Ontem, 18:40"  @(33,268) 81.8x18
              color:rgb(143, 147, 132); font-size:13px; line-height:18px
          - span.chip.plan "Treino 5k"  @(286,265) 74x24
              display:flex; align-items:center; padding:0px 10px; color:rgb(143, 147, 132); background-color:rgb(29, 33, 22); border-radius:12px; font-size:12px; font-weight:600; line-height:16px
        - div.stats  @(33,292) 327x39
            display:grid; align-items:end; gap:8px; grid-template-columns:116.625px 97.1875px 97.1875px
          - div.big "3,10"  @(33,292) 116.6x39
              font-family:"Barlow Condensed", "Arial Narrow", sans-serif; font-size:32px; font-weight:600; line-height:32px; font-variant-numeric:tabular-nums
            - small "km"  @(98.3,306) 20x17
                margin:0px 0px 0px 3px; color:rgb(143, 147, 132); font-size:15px; font-weight:500
          - div.mid "19:05"  @(157.6,295) 97.2x36
              font-size:15px; font-weight:500; font-variant-numeric:tabular-nums
            - small "tempo"  @(157.6,315) 97.2x16
                color:rgb(143, 147, 132); font-size:12px; font-weight:400; line-height:16px
          - div.mid "6:09"  @(262.8,295) 97.2x36
              font-size:15px; font-weight:500; font-variant-numeric:tabular-nums
            - small "ritmo por km"  @(262.8,315) 97.2x16
                color:rgb(143, 147, 132); font-size:12px; font-weight:400; line-height:16px
    - div.row  @(16,358) 361x96
        position:relative; flex-shrink:0; border-radius:16px; overflow:hidden; transition:height 0.2s cubic-bezier(0.4, 0, 0.2, 1), margin 0.2s cubic-bezier(0.4, 0, 0.2, 1), opacity 0.2s linear
      - div.back  @(16,358) 361x96
          display:flex; position:absolute; justify-content:flow-start; align-items:center; padding:0px 24px; color:rgb(255, 244, 242); background-color:rgb(209, 43, 43); opacity:0
        - div.tr  @(44.2,396.2) 19.6x19.6
            display:flex; align-items:center; gap:10px; opacity:0; transform:matrix(0.7, 0, 0, 0.7, 0, 0)
          - svg  @(44.2,396.2) 19.6x19.6
              flex-shrink:0; overflow:hidden
              svg: <svg viewBox="0 0 24 24" aria-hidden="true"><path d="M4 7h16M9 7V4h6v3M6 7l1 13h10l1-13M10 11v6M14 11v6"></path></svg>
          - span  [display:none]
      - button.run aria="27 nov, 06:05, Corrida livre, 8,40 quilômetros, 49:12, ritmo 5:51 por quilômetro. Ações: apagar corrida"  @(16,358) 361x96
          display:flex; position:relative; flex-direction:column; justify-content:space-between; padding:14px 16px; background-color:rgb(22, 25, 17); border:1px solid rgba(236, 232, 218, 0.1); border-radius:16px; transform:matrix(1, 0, 0, 1, 0, 0); z-index:1; transition:transform 0.26s cubic-bezier(0.34, 1.4, 0.64, 1), box-shadow 0.16s ease-out, border-color 0.16s ease-out
        - div.top  @(33,373) 327x24
            display:flex; justify-content:space-between; align-items:center
          - span.when "27 nov, 06:05"  @(33,376) 84.4x18
              color:rgb(143, 147, 132); font-size:13px; line-height:18px
          - span.chip.free "Corrida livre"  @(268.6,373) 91.4x24
              display:flex; align-items:center; padding:0px 10px; color:rgb(163, 181, 101); background-color:rgba(163, 181, 101, 0.14); border-radius:12px; font-size:12px; font-weight:600; line-height:16px
        - div.stats  @(33,400) 327x39
            display:grid; align-items:end; gap:8px; grid-template-columns:116.625px 97.1875px 97.1875px
          - div.big "8,40"  @(33,400) 116.6x39
              font-family:"Barlow Condensed", "Arial Narrow", sans-serif; font-size:32px; font-weight:600; line-height:32px; font-variant-numeric:tabular-nums
            - small "km"  @(98.3,414) 20x17
                margin:0px 0px 0px 3px; color:rgb(143, 147, 132); font-size:15px; font-weight:500
          - div.mid "49:12"  @(157.6,403) 97.2x36
              font-size:15px; font-weight:500; font-variant-numeric:tabular-nums
            - small "tempo"  @(157.6,423) 97.2x16
                color:rgb(143, 147, 132); font-size:12px; font-weight:400; line-height:16px
          - div.mid "5:51"  @(262.8,403) 97.2x36
              font-size:15px; font-weight:500; font-variant-numeric:tabular-nums
            - small "ritmo por km"  @(262.8,423) 97.2x16
                color:rgb(143, 147, 132); font-size:12px; font-weight:400; line-height:16px
    - div.row  @(16,466) 361x96
        position:relative; flex-shrink:0; border-radius:16px; overflow:hidden; transition:height 0.2s cubic-bezier(0.4, 0, 0.2, 1), margin 0.2s cubic-bezier(0.4, 0, 0.2, 1), opacity 0.2s linear
      - div.back  @(16,466) 361x96
          display:flex; position:absolute; justify-content:flow-start; align-items:center; padding:0px 24px; color:rgb(255, 244, 242); background-color:rgb(209, 43, 43); opacity:0
        - div.tr  @(44.2,504.2) 19.6x19.6
            display:flex; align-items:center; gap:10px; opacity:0; transform:matrix(0.7, 0, 0, 0.7, 0, 0)
          - svg  @(44.2,504.2) 19.6x19.6
              flex-shrink:0; overflow:hidden
              svg: <svg viewBox="0 0 24 24" aria-hidden="true"><path d="M4 7h16M9 7V4h6v3M6 7l1 13h10l1-13M10 11v6M14 11v6"></path></svg>
          - span  [display:none]
      - button.run aria="25 nov, 19:02, Treino 10k, 6,00 quilômetros, 36:30, ritmo 6:05 por quilômetro. Ações: apagar corrida"  @(16,466) 361x96
          display:flex; position:relative; flex-direction:column; justify-content:space-between; padding:14px 16px; background-color:rgb(22, 25, 17); border:1px solid rgba(236, 232, 218, 0.1); border-radius:16px; transform:matrix(1, 0, 0, 1, 0, 0); z-index:1; transition:transform 0.26s cubic-bezier(0.34, 1.4, 0.64, 1), box-shadow 0.16s ease-out, border-color 0.16s ease-out
        - div.top  @(33,481) 327x24
            display:flex; justify-content:space-between; align-items:center
          - span.when "25 nov, 19:02"  @(33,484) 82.1x18
              color:rgb(143, 147, 132); font-size:13px; line-height:18px
          - span.chip.plan "Treino 10k"  @(280.5,481) 79.5x24
              display:flex; align-items:center; padding:0px 10px; color:rgb(143, 147, 132); background-color:rgb(29, 33, 22); border-radius:12px; font-size:12px; font-weight:600; line-height:16px
        - div.stats  @(33,508) 327x39
            display:grid; align-items:end; gap:8px; grid-template-columns:116.625px 97.1875px 97.1875px
          - div.big "6,00"  @(33,508) 116.6x39
              font-family:"Barlow Condensed", "Arial Narrow", sans-serif; font-size:32px; font-weight:600; line-height:32px; font-variant-numeric:tabular-nums
            - small "km"  @(98.3,522) 20x17
                margin:0px 0px 0px 3px; color:rgb(143, 147, 132); font-size:15px; font-weight:500
          - div.mid "36:30"  @(157.6,511) 97.2x36
              font-size:15px; font-weight:500; font-variant-numeric:tabular-nums
            - small "tempo"  @(157.6,531) 97.2x16
                color:rgb(143, 147, 132); font-size:12px; font-weight:400; line-height:16px
          - div.mid "6:05"  @(262.8,511) 97.2x36
              font-size:15px; font-weight:500; font-variant-numeric:tabular-nums
            - small "ritmo por km"  @(262.8,531) 97.2x16
                color:rgb(143, 147, 132); font-size:12px; font-weight:400; line-height:16px
    - div.row  @(16,574) 361x96
        position:relative; flex-shrink:0; border-radius:16px; overflow:hidden; transition:height 0.2s cubic-bezier(0.4, 0, 0.2, 1), margin 0.2s cubic-bezier(0.4, 0, 0.2, 1), opacity 0.2s linear
      - div.back  @(16,574) 361x96
          display:flex; position:absolute; justify-content:flow-start; align-items:center; padding:0px 24px; color:rgb(255, 244, 242); background-color:rgb(209, 43, 43); opacity:0
        - div.tr  @(44.2,612.2) 19.6x19.6
            display:flex; align-items:center; gap:10px; opacity:0; transform:matrix(0.7, 0, 0, 0.7, 0, 0)
          - svg  @(44.2,612.2) 19.6x19.6
              flex-shrink:0; overflow:hidden
              svg: <svg viewBox="0 0 24 24" aria-hidden="true"><path d="M4 7h16M9 7V4h6v3M6 7l1 13h10l1-13M10 11v6M14 11v6"></path></svg>
          - span  [display:none]
      - button.run aria="23 nov, 06:30, Treino 2,5k, 2,52 quilômetros, 15:44, ritmo 6:14 por quilômetro. Ações: apagar corrida"  @(16,574) 361x96
          display:flex; position:relative; flex-direction:column; justify-content:space-between; padding:14px 16px; background-color:rgb(22, 25, 17); border:1px solid rgba(236, 232, 218, 0.1); border-radius:16px; transform:matrix(1, 0, 0, 1, 0, 0); z-index:1; transition:transform 0.26s cubic-bezier(0.34, 1.4, 0.64, 1), box-shadow 0.16s ease-out, border-color 0.16s ease-out
        - div.top  @(33,589) 327x24
            display:flex; justify-content:space-between; align-items:center
          - span.when "23 nov, 06:30"  @(33,592) 85.2x18
              color:rgb(143, 147, 132); font-size:13px; line-height:18px
          - span.chip.plan "Treino 2,5k"  @(274.8,589) 85.2x24
              display:flex; align-items:center; padding:0px 10px; color:rgb(143, 147, 132); background-color:rgb(29, 33, 22); border-radius:12px; font-size:12px; font-weight:600; line-height:16px
        - div.stats  @(33,616) 327x39
            display:grid; align-items:end; gap:8px; grid-template-columns:116.625px 97.1875px 97.1875px
          - div.big "2,52"  @(33,616) 116.6x39
              font-family:"Barlow Condensed", "Arial Narrow", sans-serif; font-size:32px; font-weight:600; line-height:32px; font-variant-numeric:tabular-nums
            - small "km"  @(98.3,630) 20x17
                margin:0px 0px 0px 3px; color:rgb(143, 147, 132); font-size:15px; font-weight:500
          - div.mid "15:44"  @(157.6,619) 97.2x36
              font-size:15px; font-weight:500; font-variant-numeric:tabular-nums
            - small "tempo"  @(157.6,639) 97.2x16
                color:rgb(143, 147, 132); font-size:12px; font-weight:400; line-height:16px
          - div.mid "6:14"  @(262.8,619) 97.2x36
              font-size:15px; font-weight:500; font-variant-numeric:tabular-nums
            - small "ritmo por km"  @(262.8,639) 97.2x16
                color:rgb(143, 147, 132); font-size:12px; font-weight:400; line-height:16px
    - div.row  @(16,682) 361x96
        position:relative; flex-shrink:0; border-radius:16px; overflow:hidden; transition:height 0.2s cubic-bezier(0.4, 0, 0.2, 1), margin 0.2s cubic-bezier(0.4, 0, 0.2, 1), opacity 0.2s linear
      - div.back  @(16,682) 361x96
          display:flex; position:absolute; justify-content:flow-start; align-items:center; padding:0px 24px; color:rgb(255, 244, 242); background-color:rgb(209, 43, 43); opacity:0
        - div.tr  @(44.2,720.2) 19.6x19.6
            display:flex; align-items:center; gap:10px; opacity:0; transform:matrix(0.7, 0, 0, 0.7, 0, 0)
          - svg  @(44.2,720.2) 19.6x19.6
              flex-shrink:0; overflow:hidden
              svg: <svg viewBox="0 0 24 24" aria-hidden="true"><path d="M4 7h16M9 7V4h6v3M6 7l1 13h10l1-13M10 11v6M14 11v6"></path></svg>
          - span  [display:none]
      - button.run aria="21 nov, 07:10, Corrida livre, 1,25 quilômetros, 08:02, ritmo 6:25 por quilômetro. Ações: apagar corrida"  @(16,682) 361x96
          display:flex; position:relative; flex-direction:column; justify-content:space-between; padding:14px 16px; background-color:rgb(22, 25, 17); border:1px solid rgba(236, 232, 218, 0.1); border-radius:16px; transform:matrix(1, 0, 0, 1, 0, 0); z-index:1; transition:transform 0.26s cubic-bezier(0.34, 1.4, 0.64, 1), box-shadow 0.16s ease-out, border-color 0.16s ease-out
        - div.top  @(33,697) 327x24
            display:flex; justify-content:space-between; align-items:center
          - span.when "21 nov, 07:10"  @(33,700) 78.3x18
              color:rgb(143, 147, 132); font-size:13px; line-height:18px
          - span.chip.free "Corrida livre"  @(268.6,697) 91.4x24
              display:flex; align-items:center; padding:0px 10px; color:rgb(163, 181, 101); background-color:rgba(163, 181, 101, 0.14); border-radius:12px; font-size:12px; font-weight:600; line-height:16px
        - div.stats  @(33,724) 327x39
            display:grid; align-items:end; gap:8px; grid-template-columns:116.625px 97.1875px 97.1875px
          - div.big "1,25"  @(33,724) 116.6x39
              font-family:"Barlow Condensed", "Arial Narrow", sans-serif; font-size:32px; font-weight:600; line-height:32px; font-variant-numeric:tabular-nums
            - small "km"  @(98.3,738) 20x17
                margin:0px 0px 0px 3px; color:rgb(143, 147, 132); font-size:15px; font-weight:500
          - div.mid "08:02"  @(157.6,727) 97.2x36
              font-size:15px; font-weight:500; font-variant-numeric:tabular-nums
            - small "tempo"  @(157.6,747) 97.2x16
                color:rgb(143, 147, 132); font-size:12px; font-weight:400; line-height:16px
          - div.mid "6:25"  @(262.8,727) 97.2x36
              font-size:15px; font-weight:500; font-variant-numeric:tabular-nums
            - small "ritmo por km"  @(262.8,747) 97.2x16
                color:rgb(143, 147, 132); font-size:12px; font-weight:400; line-height:16px
    - p#empty.empty  [display:none]
  - div#undo.undo  [display:none]
  - div#dlg.dialog-bg  @(0,0) 393x851
      display:flex; position:absolute; justify-content:center; align-items:center; padding:24px; background-color:rgba(0, 0, 0, 0.62); z-index:6
    - div.dialog  @(24,289.5) 345x272
        padding:24px 20px 12px; background-color:rgb(16, 18, 13); border:1px solid rgba(236, 232, 218, 0.18); border-radius:24px
      - h2#dlg-t "Apagar esta corrida?"  @(45,314.5) 303x32
          font-family:"Barlow Condensed", "Arial Narrow", sans-serif; font-size:28px; font-weight:600; line-height:32px
      - p "Ela some do histórico, do mapa e das estatísticas deste aparelho. Isso não apaga o que você já compartilhou."  @(45,354.5) 303x66
          margin:8px 0px 0px; color:rgb(143, 147, 132); font-size:15px; line-height:22px
      - div.btns  @(45,440.5) 303x108
          display:flex; flex-direction:column; gap:4px; margin:20px 0px 0px
        - button#dlg-ok.btn.danger "Apagar"  @(45,440.5) 303x56
            display:flex; justify-content:center; align-items:center; color:rgb(255, 244, 242); background-color:rgb(209, 43, 43); border-radius:28px; font-size:16px; font-weight:600
        - button#dlg-no.btn.text "Cancelar"  @(45,500.5) 303x48
            display:flex; justify-content:center; align-items:center; color:rgb(143, 147, 132); border-radius:28px; font-size:15px; font-weight:500
