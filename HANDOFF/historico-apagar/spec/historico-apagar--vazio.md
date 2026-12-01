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
      - span#count.count "0 corridas"  @(285,72) 88x28
          display:flex; align-items:center; padding:0px 12px; color:rgb(143, 147, 132); background-color:rgb(29, 33, 22); border-radius:14px; font-size:13px; font-weight:600
    - p#hint.hint  [display:none]
    - div.row.gone  @(16,100) 361x0
        position:relative; flex-shrink:0; margin:-12px 0px 0px; border-radius:16px; opacity:0; overflow:hidden; transition:height 0.2s cubic-bezier(0.4, 0, 0.2, 1), margin 0.2s cubic-bezier(0.4, 0, 0.2, 1), opacity 0.2s linear
      - div.back  @(16,100) 361x0
          display:flex; position:absolute; justify-content:flow-start; align-items:center; padding:0px 24px; color:rgb(255, 244, 242); background-color:rgb(209, 43, 43); opacity:0
        - div.tr  @(44.2,90.2) 19.6x19.6
            display:flex; align-items:center; gap:10px; opacity:0; transform:matrix(0.7, 0, 0, 0.7, 0, 0)
          - svg  @(44.2,90.2) 19.6x19.6
              flex-shrink:0; overflow:hidden
              svg: <svg viewBox="0 0 24 24" aria-hidden="true"><path d="M4 7h16M9 7V4h6v3M6 7l1 13h10l1-13M10 11v6M14 11v6"></path></svg>
          - span  [display:none]
      - button.run aria="Hoje, 06:12, Corrida livre, 5,02 quilômetros, 28:41, ritmo 5:43 por quilômetro. Ações: apagar corrida"  @(16,100) 361x96
          display:flex; position:relative; flex-direction:column; justify-content:space-between; padding:14px 16px; background-color:rgb(22, 25, 17); border:1px solid rgba(236, 232, 218, 0.1); border-radius:16px; transform:matrix(1, 0, 0, 1, 0, 0); z-index:1; transition:transform 0.26s cubic-bezier(0.34, 1.4, 0.64, 1), box-shadow 0.16s ease-out, border-color 0.16s ease-out
        - div.top  @(33,115) 327x24
            display:flex; justify-content:space-between; align-items:center
          - span.when "Hoje, 06:12"  @(33,118) 68.8x18
              color:rgb(143, 147, 132); font-size:13px; line-height:18px
          - span.chip.free "Corrida livre"  @(268.6,115) 91.4x24
              display:flex; align-items:center; padding:0px 10px; color:rgb(163, 181, 101); background-color:rgba(163, 181, 101, 0.14); border-radius:12px; font-size:12px; font-weight:600; line-height:16px
        - div.stats  @(33,142) 327x39
            display:grid; align-items:end; gap:8px; grid-template-columns:116.625px 97.1875px 97.1875px
          - div.big "5,02"  @(33,142) 116.6x39
              font-family:"Barlow Condensed", "Arial Narrow", sans-serif; font-size:32px; font-weight:600; line-height:32px; font-variant-numeric:tabular-nums
            - small "km"  @(98.3,156) 20x17
                margin:0px 0px 0px 3px; color:rgb(143, 147, 132); font-size:15px; font-weight:500
          - div.mid "28:41"  @(157.6,145) 97.2x36
              font-size:15px; font-weight:500; font-variant-numeric:tabular-nums
            - small "tempo"  @(157.6,165) 97.2x16
                color:rgb(143, 147, 132); font-size:12px; font-weight:400; line-height:16px
          - div.mid "5:43"  @(262.8,145) 97.2x36
              font-size:15px; font-weight:500; font-variant-numeric:tabular-nums
            - small "ritmo por km"  @(262.8,165) 97.2x16
                color:rgb(143, 147, 132); font-size:12px; font-weight:400; line-height:16px
    - div.row.gone  @(16,100) 361x0
        position:relative; flex-shrink:0; margin:-12px 0px 0px; border-radius:16px; opacity:0; overflow:hidden; transition:height 0.2s cubic-bezier(0.4, 0, 0.2, 1), margin 0.2s cubic-bezier(0.4, 0, 0.2, 1), opacity 0.2s linear
      - div.back  @(16,100) 361x0
          display:flex; position:absolute; justify-content:flow-start; align-items:center; padding:0px 24px; color:rgb(255, 244, 242); background-color:rgb(209, 43, 43); opacity:0
        - div.tr  @(44.2,90.2) 19.6x19.6
            display:flex; align-items:center; gap:10px; opacity:0; transform:matrix(0.7, 0, 0, 0.7, 0, 0)
          - svg  @(44.2,90.2) 19.6x19.6
              flex-shrink:0; overflow:hidden
              svg: <svg viewBox="0 0 24 24" aria-hidden="true"><path d="M4 7h16M9 7V4h6v3M6 7l1 13h10l1-13M10 11v6M14 11v6"></path></svg>
          - span  [display:none]
      - button.run aria="Ontem, 18:40, Treino 5k, 3,10 quilômetros, 19:05, ritmo 6:09 por quilômetro. Ações: apagar corrida"  @(16,100) 361x96
          display:flex; position:relative; flex-direction:column; justify-content:space-between; padding:14px 16px; background-color:rgb(22, 25, 17); border:1px solid rgba(236, 232, 218, 0.1); border-radius:16px; transform:matrix(1, 0, 0, 1, 0, 0); z-index:1; transition:transform 0.26s cubic-bezier(0.34, 1.4, 0.64, 1), box-shadow 0.16s ease-out, border-color 0.16s ease-out
        - div.top  @(33,115) 327x24
            display:flex; justify-content:space-between; align-items:center
          - span.when "Ontem, 18:40"  @(33,118) 81.8x18
              color:rgb(143, 147, 132); font-size:13px; line-height:18px
          - span.chip.plan "Treino 5k"  @(286,115) 74x24
              display:flex; align-items:center; padding:0px 10px; color:rgb(143, 147, 132); background-color:rgb(29, 33, 22); border-radius:12px; font-size:12px; font-weight:600; line-height:16px
        - div.stats  @(33,142) 327x39
            display:grid; align-items:end; gap:8px; grid-template-columns:116.625px 97.1875px 97.1875px
          - div.big "3,10"  @(33,142) 116.6x39
              font-family:"Barlow Condensed", "Arial Narrow", sans-serif; font-size:32px; font-weight:600; line-height:32px; font-variant-numeric:tabular-nums
            - small "km"  @(98.3,156) 20x17
                margin:0px 0px 0px 3px; color:rgb(143, 147, 132); font-size:15px; font-weight:500
          - div.mid "19:05"  @(157.6,145) 97.2x36
              font-size:15px; font-weight:500; font-variant-numeric:tabular-nums
            - small "tempo"  @(157.6,165) 97.2x16
                color:rgb(143, 147, 132); font-size:12px; font-weight:400; line-height:16px
          - div.mid "6:09"  @(262.8,145) 97.2x36
              font-size:15px; font-weight:500; font-variant-numeric:tabular-nums
            - small "ritmo por km"  @(262.8,165) 97.2x16
                color:rgb(143, 147, 132); font-size:12px; font-weight:400; line-height:16px
    - div.row.gone  @(16,100) 361x0
        position:relative; flex-shrink:0; margin:-12px 0px 0px; border-radius:16px; opacity:0; overflow:hidden; transition:height 0.2s cubic-bezier(0.4, 0, 0.2, 1), margin 0.2s cubic-bezier(0.4, 0, 0.2, 1), opacity 0.2s linear
      - div.back  @(16,100) 361x0
          display:flex; position:absolute; justify-content:flow-start; align-items:center; padding:0px 24px; color:rgb(255, 244, 242); background-color:rgb(209, 43, 43); opacity:0
        - div.tr  @(44.2,90.2) 19.6x19.6
            display:flex; align-items:center; gap:10px; opacity:0; transform:matrix(0.7, 0, 0, 0.7, 0, 0)
          - svg  @(44.2,90.2) 19.6x19.6
              flex-shrink:0; overflow:hidden
              svg: <svg viewBox="0 0 24 24" aria-hidden="true"><path d="M4 7h16M9 7V4h6v3M6 7l1 13h10l1-13M10 11v6M14 11v6"></path></svg>
          - span  [display:none]
      - button.run aria="27 nov, 06:05, Corrida livre, 8,40 quilômetros, 49:12, ritmo 5:51 por quilômetro. Ações: apagar corrida"  @(16,100) 361x96
          display:flex; position:relative; flex-direction:column; justify-content:space-between; padding:14px 16px; background-color:rgb(22, 25, 17); border:1px solid rgba(236, 232, 218, 0.1); border-radius:16px; transform:matrix(1, 0, 0, 1, 0, 0); z-index:1; transition:transform 0.26s cubic-bezier(0.34, 1.4, 0.64, 1), box-shadow 0.16s ease-out, border-color 0.16s ease-out
        - div.top  @(33,115) 327x24
            display:flex; justify-content:space-between; align-items:center
          - span.when "27 nov, 06:05"  @(33,118) 84.4x18
              color:rgb(143, 147, 132); font-size:13px; line-height:18px
          - span.chip.free "Corrida livre"  @(268.6,115) 91.4x24
              display:flex; align-items:center; padding:0px 10px; color:rgb(163, 181, 101); background-color:rgba(163, 181, 101, 0.14); border-radius:12px; font-size:12px; font-weight:600; line-height:16px
        - div.stats  @(33,142) 327x39
            display:grid; align-items:end; gap:8px; grid-template-columns:116.625px 97.1875px 97.1875px
          - div.big "8,40"  @(33,142) 116.6x39
              font-family:"Barlow Condensed", "Arial Narrow", sans-serif; font-size:32px; font-weight:600; line-height:32px; font-variant-numeric:tabular-nums
            - small "km"  @(98.3,156) 20x17
                margin:0px 0px 0px 3px; color:rgb(143, 147, 132); font-size:15px; font-weight:500
          - div.mid "49:12"  @(157.6,145) 97.2x36
              font-size:15px; font-weight:500; font-variant-numeric:tabular-nums
            - small "tempo"  @(157.6,165) 97.2x16
                color:rgb(143, 147, 132); font-size:12px; font-weight:400; line-height:16px
          - div.mid "5:51"  @(262.8,145) 97.2x36
              font-size:15px; font-weight:500; font-variant-numeric:tabular-nums
            - small "ritmo por km"  @(262.8,165) 97.2x16
                color:rgb(143, 147, 132); font-size:12px; font-weight:400; line-height:16px
    - div.row.gone  @(16,100) 361x0
        position:relative; flex-shrink:0; margin:-12px 0px 0px; border-radius:16px; opacity:0; overflow:hidden; transition:height 0.2s cubic-bezier(0.4, 0, 0.2, 1), margin 0.2s cubic-bezier(0.4, 0, 0.2, 1), opacity 0.2s linear
      - div.back  @(16,100) 361x0
          display:flex; position:absolute; justify-content:flow-start; align-items:center; padding:0px 24px; color:rgb(255, 244, 242); background-color:rgb(209, 43, 43); opacity:0
        - div.tr  @(44.2,90.2) 19.6x19.6
            display:flex; align-items:center; gap:10px; opacity:0; transform:matrix(0.7, 0, 0, 0.7, 0, 0)
          - svg  @(44.2,90.2) 19.6x19.6
              flex-shrink:0; overflow:hidden
              svg: <svg viewBox="0 0 24 24" aria-hidden="true"><path d="M4 7h16M9 7V4h6v3M6 7l1 13h10l1-13M10 11v6M14 11v6"></path></svg>
          - span  [display:none]
      - button.run aria="25 nov, 19:02, Treino 10k, 6,00 quilômetros, 36:30, ritmo 6:05 por quilômetro. Ações: apagar corrida"  @(16,100) 361x96
          display:flex; position:relative; flex-direction:column; justify-content:space-between; padding:14px 16px; background-color:rgb(22, 25, 17); border:1px solid rgba(236, 232, 218, 0.1); border-radius:16px; transform:matrix(1, 0, 0, 1, 0, 0); z-index:1; transition:transform 0.26s cubic-bezier(0.34, 1.4, 0.64, 1), box-shadow 0.16s ease-out, border-color 0.16s ease-out
        - div.top  @(33,115) 327x24
            display:flex; justify-content:space-between; align-items:center
          - span.when "25 nov, 19:02"  @(33,118) 82.1x18
              color:rgb(143, 147, 132); font-size:13px; line-height:18px
          - span.chip.plan "Treino 10k"  @(280.5,115) 79.5x24
              display:flex; align-items:center; padding:0px 10px; color:rgb(143, 147, 132); background-color:rgb(29, 33, 22); border-radius:12px; font-size:12px; font-weight:600; line-height:16px
        - div.stats  @(33,142) 327x39
            display:grid; align-items:end; gap:8px; grid-template-columns:116.625px 97.1875px 97.1875px
          - div.big "6,00"  @(33,142) 116.6x39
              font-family:"Barlow Condensed", "Arial Narrow", sans-serif; font-size:32px; font-weight:600; line-height:32px; font-variant-numeric:tabular-nums
            - small "km"  @(98.3,156) 20x17
                margin:0px 0px 0px 3px; color:rgb(143, 147, 132); font-size:15px; font-weight:500
          - div.mid "36:30"  @(157.6,145) 97.2x36
              font-size:15px; font-weight:500; font-variant-numeric:tabular-nums
            - small "tempo"  @(157.6,165) 97.2x16
                color:rgb(143, 147, 132); font-size:12px; font-weight:400; line-height:16px
          - div.mid "6:05"  @(262.8,145) 97.2x36
              font-size:15px; font-weight:500; font-variant-numeric:tabular-nums
            - small "ritmo por km"  @(262.8,165) 97.2x16
                color:rgb(143, 147, 132); font-size:12px; font-weight:400; line-height:16px
    - div.row.gone  @(16,100) 361x0
        position:relative; flex-shrink:0; margin:-12px 0px 0px; border-radius:16px; opacity:0; overflow:hidden; transition:height 0.2s cubic-bezier(0.4, 0, 0.2, 1), margin 0.2s cubic-bezier(0.4, 0, 0.2, 1), opacity 0.2s linear
      - div.back  @(16,100) 361x0
          display:flex; position:absolute; justify-content:flow-start; align-items:center; padding:0px 24px; color:rgb(255, 244, 242); background-color:rgb(209, 43, 43); opacity:0
        - div.tr  @(44.2,90.2) 19.6x19.6
            display:flex; align-items:center; gap:10px; opacity:0; transform:matrix(0.7, 0, 0, 0.7, 0, 0)
          - svg  @(44.2,90.2) 19.6x19.6
              flex-shrink:0; overflow:hidden
              svg: <svg viewBox="0 0 24 24" aria-hidden="true"><path d="M4 7h16M9 7V4h6v3M6 7l1 13h10l1-13M10 11v6M14 11v6"></path></svg>
          - span  [display:none]
      - button.run aria="23 nov, 06:30, Treino 2,5k, 2,52 quilômetros, 15:44, ritmo 6:14 por quilômetro. Ações: apagar corrida"  @(16,100) 361x96
          display:flex; position:relative; flex-direction:column; justify-content:space-between; padding:14px 16px; background-color:rgb(22, 25, 17); border:1px solid rgba(236, 232, 218, 0.1); border-radius:16px; transform:matrix(1, 0, 0, 1, 0, 0); z-index:1; transition:transform 0.26s cubic-bezier(0.34, 1.4, 0.64, 1), box-shadow 0.16s ease-out, border-color 0.16s ease-out
        - div.top  @(33,115) 327x24
            display:flex; justify-content:space-between; align-items:center
          - span.when "23 nov, 06:30"  @(33,118) 85.2x18
              color:rgb(143, 147, 132); font-size:13px; line-height:18px
          - span.chip.plan "Treino 2,5k"  @(274.8,115) 85.2x24
              display:flex; align-items:center; padding:0px 10px; color:rgb(143, 147, 132); background-color:rgb(29, 33, 22); border-radius:12px; font-size:12px; font-weight:600; line-height:16px
        - div.stats  @(33,142) 327x39
            display:grid; align-items:end; gap:8px; grid-template-columns:116.625px 97.1875px 97.1875px
          - div.big "2,52"  @(33,142) 116.6x39
              font-family:"Barlow Condensed", "Arial Narrow", sans-serif; font-size:32px; font-weight:600; line-height:32px; font-variant-numeric:tabular-nums
            - small "km"  @(98.3,156) 20x17
                margin:0px 0px 0px 3px; color:rgb(143, 147, 132); font-size:15px; font-weight:500
          - div.mid "15:44"  @(157.6,145) 97.2x36
              font-size:15px; font-weight:500; font-variant-numeric:tabular-nums
            - small "tempo"  @(157.6,165) 97.2x16
                color:rgb(143, 147, 132); font-size:12px; font-weight:400; line-height:16px
          - div.mid "6:14"  @(262.8,145) 97.2x36
              font-size:15px; font-weight:500; font-variant-numeric:tabular-nums
            - small "ritmo por km"  @(262.8,165) 97.2x16
                color:rgb(143, 147, 132); font-size:12px; font-weight:400; line-height:16px
    - div.row.gone  @(16,100) 361x0
        position:relative; flex-shrink:0; margin:-12px 0px 0px; border-radius:16px; opacity:0; overflow:hidden; transition:height 0.2s cubic-bezier(0.4, 0, 0.2, 1), margin 0.2s cubic-bezier(0.4, 0, 0.2, 1), opacity 0.2s linear
      - div.back  @(16,100) 361x0
          display:flex; position:absolute; justify-content:flow-start; align-items:center; padding:0px 24px; color:rgb(255, 244, 242); background-color:rgb(209, 43, 43); opacity:0
        - div.tr  @(44.2,90.2) 19.6x19.6
            display:flex; align-items:center; gap:10px; opacity:0; transform:matrix(0.7, 0, 0, 0.7, 0, 0)
          - svg  @(44.2,90.2) 19.6x19.6
              flex-shrink:0; overflow:hidden
              svg: <svg viewBox="0 0 24 24" aria-hidden="true"><path d="M4 7h16M9 7V4h6v3M6 7l1 13h10l1-13M10 11v6M14 11v6"></path></svg>
          - span  [display:none]
      - button.run aria="21 nov, 07:10, Corrida livre, 1,25 quilômetros, 08:02, ritmo 6:25 por quilômetro. Ações: apagar corrida"  @(16,100) 361x96
          display:flex; position:relative; flex-direction:column; justify-content:space-between; padding:14px 16px; background-color:rgb(22, 25, 17); border:1px solid rgba(236, 232, 218, 0.1); border-radius:16px; transform:matrix(1, 0, 0, 1, 0, 0); z-index:1; transition:transform 0.26s cubic-bezier(0.34, 1.4, 0.64, 1), box-shadow 0.16s ease-out, border-color 0.16s ease-out
        - div.top  @(33,115) 327x24
            display:flex; justify-content:space-between; align-items:center
          - span.when "21 nov, 07:10"  @(33,118) 78.3x18
              color:rgb(143, 147, 132); font-size:13px; line-height:18px
          - span.chip.free "Corrida livre"  @(268.6,115) 91.4x24
              display:flex; align-items:center; padding:0px 10px; color:rgb(163, 181, 101); background-color:rgba(163, 181, 101, 0.14); border-radius:12px; font-size:12px; font-weight:600; line-height:16px
        - div.stats  @(33,142) 327x39
            display:grid; align-items:end; gap:8px; grid-template-columns:116.625px 97.1875px 97.1875px
          - div.big "1,25"  @(33,142) 116.6x39
              font-family:"Barlow Condensed", "Arial Narrow", sans-serif; font-size:32px; font-weight:600; line-height:32px; font-variant-numeric:tabular-nums
            - small "km"  @(98.3,156) 20x17
                margin:0px 0px 0px 3px; color:rgb(143, 147, 132); font-size:15px; font-weight:500
          - div.mid "08:02"  @(157.6,145) 97.2x36
              font-size:15px; font-weight:500; font-variant-numeric:tabular-nums
            - small "tempo"  @(157.6,165) 97.2x16
                color:rgb(143, 147, 132); font-size:12px; font-weight:400; line-height:16px
          - div.mid "6:25"  @(262.8,145) 97.2x36
              font-size:15px; font-weight:500; font-variant-numeric:tabular-nums
            - small "ritmo por km"  @(262.8,165) 97.2x16
                color:rgb(143, 147, 132); font-size:12px; font-weight:400; line-height:16px
    - p#empty.empty "Sua primeira corrida aparece aqui depois que você finalizar e salvar o treino."  @(16,112) 361x140
        padding:48px 24px; color:rgb(143, 147, 132); font-size:15px; line-height:22px; text-align:center
  - div#undo.undo  [display:none]
  - div#dlg.dialog-bg  [display:none]
