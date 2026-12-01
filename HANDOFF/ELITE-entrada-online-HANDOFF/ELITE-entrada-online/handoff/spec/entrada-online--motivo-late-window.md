# Layout spec (dp = CSS px)

Screen: 393 x 851 dp

## Design tokens (:root)
- `--bg`: #0A0B09
- `--surface`: #10120D
- `--card`: #161911
- `--card-elevated`: #1D2116
- `--field`: #0D0F0A
- `--line`: rgba(236,232,218,.10)
- `--line-strong`: rgba(236,232,218,.18)
- `--text`: #ECE8DA
- `--muted`: #8F9384
- `--dim`: #5E6255
- `--olive`: #A3B565
- `--olive-dark`: #5D6B34
- `--olive-soft`: rgba(163,181,101,.14)
- `--on-olive`: #0E1306
- `--red`: #D12B2B
- `--red-soft`: rgba(209,43,43,.15)
- `--red-text`: #F0837E
- `--amber`: #E0A93A
- `--amber-soft`: rgba(224,169,58,.14)
- `--scrim`: rgba(0,0,0,.62)
- `--radius-card`: 16px
- `--radius-sheet`: 24px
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
    - h1 "Corrida online"  @(52,20) 122.7x24
        font-size:18px; font-weight:600; line-height:24px
  - div#dist.segments aria="Distância"  @(16,64) 361x58
      display:flex; flex-shrink:0; gap:4px; padding:4px; margin:0px 16px; background-color:rgb(22, 25, 17); border:1px solid rgba(236, 232, 218, 0.1); border-radius:16px
    - button "2,5 km"  @(21,69) 114.3x48
        display:flex; justify-content:center; align-items:center; flex-grow:1; color:rgb(163, 181, 101); background-color:rgba(163, 181, 101, 0.14); border-radius:12px; box-shadow:rgba(163, 181, 101, 0.35) 0px 0px 0px 1px inset; font-size:15px; font-weight:600; text-align:center
    - button "5 km"  @(139.3,69) 114.3x48
        display:flex; justify-content:center; align-items:center; flex-grow:1; color:rgb(143, 147, 132); border-radius:12px; font-size:15px; font-weight:600; text-align:center
    - button "10 km"  @(257.7,69) 114.3x48
        display:flex; justify-content:center; align-items:center; flex-grow:1; color:rgb(143, 147, 132); border-radius:12px; font-size:15px; font-weight:600; text-align:center
  - div.scroll  @(0,122) 393x729
      display:flex; flex-direction:column; flex-grow:1; gap:16px; padding:4px 16px 24px
    - div.heading  @(20,130) 353x20
        display:flex; justify-content:space-between; margin:4px 4px 0px
      - h2 "Missões de hoje"  @(20,130) 109.6x20
          color:rgb(143, 147, 132); font-weight:600
      - span "02:00 a 21:00"  @(284.3,131) 88.7x18
          color:rgb(94, 98, 85); font-size:13px; line-height:18px; font-variant-numeric:tabular-nums
    - div.slot  [display:none]
    - div.slot  [display:none]
    - div.slot  [display:none]
    - div.slot  [display:none]
    - div.slot  [display:none]
    - div.slot  [display:none]
    - div.list  @(16,166) 361x506
        background-color:rgb(22, 25, 17); border:1px solid rgba(236, 232, 218, 0.1); border-radius:16px; overflow:hidden
      - button.mission.locked aria="07:00, 2,5 km, Ninguém entrou"  @(17,167) 359x84
          display:flex; align-items:center; gap:14px; padding:14px 8px 14px 16px
        - span.time "07:00"  @(33,192) 68x34
            color:rgb(143, 147, 132); font-family:"Barlow Condensed", "Arial Narrow", sans-serif; font-size:30px; font-weight:600; line-height:34px; font-variant-numeric:tabular-nums
        - span.mid  @(115,182) 199x54
            flex-grow:1
          - div.who "Ninguém entrou"  @(115,182) 199x20
              margin:0px 0px 6px; color:rgb(143, 147, 132); font-size:15px; font-weight:500
          - span.chip.closed "Sem corredores"  @(115,208) 124.2x28
              display:inline-flex; align-items:center; gap:6px; padding:0px 12px; color:rgb(143, 147, 132); background-color:rgb(29, 33, 22); border-radius:14px; font-size:13px; font-weight:600; line-height:18px
        - span.go  @(328,185) 40x48
            display:flex; justify-content:center; align-items:center; color:rgb(94, 98, 85)
          - svg  @(338,199) 20x20
              flex-shrink:0; overflow:hidden
              svg: <svg viewBox="0 0 24 24" aria-hidden="true"><rect x="5" y="11" width="14" height="10" rx="2"></rect><path d="M8 11V8a4 4 0 018 0v3"></path></svg>
      - button.mission.locked aria="08:00, 2,5 km, 4 corredores"  @(17,251) 359x84
          display:flex; align-items:center; gap:14px; padding:14px 8px 14px 16px
        - span.time "08:00"  @(33,276.5) 68x34
            color:rgb(143, 147, 132); font-family:"Barlow Condensed", "Arial Narrow", sans-serif; font-size:30px; font-weight:600; line-height:34px; font-variant-numeric:tabular-nums
        - span.mid  @(115,266.5) 199x54
            flex-grow:1
          - div.who "4 corredores"  @(115,266.5) 199x20
              margin:0px 0px 6px; color:rgb(143, 147, 132); font-size:15px; font-weight:500
          - span.chip.red "Você abandonou"  @(115,292.5) 130.1x28
              display:inline-flex; align-items:center; gap:6px; padding:0px 12px; color:rgb(240, 131, 126); background-color:rgba(209, 43, 43, 0.15); border-radius:14px; font-size:13px; font-weight:600; line-height:18px
        - span.go  @(328,269.5) 40x48
            display:flex; justify-content:center; align-items:center; color:rgb(94, 98, 85)
          - svg  @(338,283.5) 20x20
              flex-shrink:0; overflow:hidden
              svg: <svg viewBox="0 0 24 24" aria-hidden="true"><rect x="5" y="11" width="14" height="10" rx="2"></rect><path d="M8 11V8a4 4 0 018 0v3"></path></svg>
      - button.mission.locked aria="08:30, 2,5 km, 3 corredores"  @(17,335) 359x84
          display:flex; align-items:center; gap:14px; padding:14px 8px 14px 16px
        - span.time "08:30"  @(33,360.5) 68x34
            color:rgb(143, 147, 132); font-family:"Barlow Condensed", "Arial Narrow", sans-serif; font-size:30px; font-weight:600; line-height:34px; font-variant-numeric:tabular-nums
        - span.mid  @(115,350.5) 199x54
            flex-grow:1
          - div.who "3 corredores"  @(115,350.5) 199x20
              margin:0px 0px 6px; color:rgb(143, 147, 132); font-size:15px; font-weight:500
          - span.chip.closed "Largou há 7 min"  @(115,376.5) 123.5x28
              display:inline-flex; align-items:center; gap:6px; padding:0px 12px; color:rgb(143, 147, 132); background-color:rgb(29, 33, 22); border-radius:14px; font-size:13px; font-weight:600; line-height:18px
        - span.go  @(328,353.5) 40x48
            display:flex; justify-content:center; align-items:center; color:rgb(94, 98, 85)
          - svg  @(338,367.5) 20x20
              flex-shrink:0; overflow:hidden
              svg: <svg viewBox="0 0 24 24" aria-hidden="true"><rect x="5" y="11" width="14" height="10" rx="2"></rect><path d="M8 11V8a4 4 0 018 0v3"></path></svg>
      - button.mission aria="09:00, 2,5 km, 2 corredores"  @(17,419) 359x84
          display:flex; align-items:center; gap:14px; padding:14px 8px 14px 16px
        - span.time "09:00"  @(33,444.5) 68x34
            font-family:"Barlow Condensed", "Arial Narrow", sans-serif; font-size:30px; font-weight:600; line-height:34px; font-variant-numeric:tabular-nums
        - span.mid  @(115,434.5) 199x54
            flex-grow:1
          - div.who "2 corredores"  @(115,434.5) 199x20
              margin:0px 0px 6px; font-size:15px; font-weight:500
          - span.chip.ok "Faltam 26 min"  @(115,460.5) 112.3x28
              display:inline-flex; align-items:center; gap:6px; padding:0px 12px; color:rgb(163, 181, 101); background-color:rgba(163, 181, 101, 0.14); border-radius:14px; font-size:13px; font-weight:600; line-height:18px
        - span.go  @(328,437.5) 40x48
            display:flex; justify-content:center; align-items:center; color:rgb(94, 98, 85)
          - svg  @(338,451.5) 20x20
              flex-shrink:0; overflow:hidden
              svg: <svg viewBox="0 0 24 24" aria-hidden="true"><path d="M9 5l7 7-7 7"></path></svg>
      - button.mission.locked aria="09:30, 2,5 km, 100 corredores"  @(17,503) 359x84
          display:flex; align-items:center; gap:14px; padding:14px 8px 14px 16px
        - span.time "09:30"  @(33,528.5) 68x34
            color:rgb(143, 147, 132); font-family:"Barlow Condensed", "Arial Narrow", sans-serif; font-size:30px; font-weight:600; line-height:34px; font-variant-numeric:tabular-nums
        - span.mid  @(115,518.5) 199x54
            flex-grow:1
          - div.who "100 corredores"  @(115,518.5) 199x20
              margin:0px 0px 6px; color:rgb(143, 147, 132); font-size:15px; font-weight:500
          - span.chip.closed "Lotada"  @(115,544.5) 67x28
              display:inline-flex; align-items:center; gap:6px; padding:0px 12px; color:rgb(143, 147, 132); background-color:rgb(29, 33, 22); border-radius:14px; font-size:13px; font-weight:600; line-height:18px
        - span.go  @(328,521.5) 40x48
            display:flex; justify-content:center; align-items:center; color:rgb(94, 98, 85)
          - svg  @(338,535.5) 20x20
              flex-shrink:0; overflow:hidden
              svg: <svg viewBox="0 0 24 24" aria-hidden="true"><rect x="5" y="11" width="14" height="10" rx="2"></rect><path d="M8 11V8a4 4 0 018 0v3"></path></svg>
      - button.mission aria="10:00, 2,5 km, 0 corredores"  @(17,587) 359x84
          display:flex; align-items:center; gap:14px; padding:14px 8px 14px 16px
        - span.time "10:00"  @(33,612.5) 68x34
            font-family:"Barlow Condensed", "Arial Narrow", sans-serif; font-size:30px; font-weight:600; line-height:34px; font-variant-numeric:tabular-nums
        - span.mid  @(115,602.5) 199x54
            flex-grow:1
          - div.who "0 corredores"  @(115,602.5) 199x20
              margin:0px 0px 6px; font-size:15px; font-weight:500
          - span.chip.ok "Faltam 56 min"  @(115,628.5) 112.4x28
              display:inline-flex; align-items:center; gap:6px; padding:0px 12px; color:rgb(163, 181, 101); background-color:rgba(163, 181, 101, 0.14); border-radius:14px; font-size:13px; font-weight:600; line-height:18px
        - span.go  @(328,605.5) 40x48
            display:flex; justify-content:center; align-items:center; color:rgb(94, 98, 85)
          - svg  @(338,619.5) 20x20
              flex-shrink:0; overflow:hidden
              svg: <svg viewBox="0 0 24 24" aria-hidden="true"><path d="M9 5l7 7-7 7"></path></svg>
  - div#sheet.sheet-bg  @(0,0) 393x851
      display:flex; position:absolute; align-items:flow-end; background-color:rgba(0, 0, 0, 0.62); z-index:5
    - div#sheet-card.sheet.tone-closed  @(0,318) 393x533
        display:flex; position:relative; flex-direction:column; background-color:rgb(16, 18, 13); border-radius:24px 24px 0px 0px
      - div.grab  @(178.5,327) 36x4
          flex-shrink:0; margin:8px 178.5px 0px; background-color:rgba(236, 232, 218, 0.18); border-radius:2px
      - div.sheet-top  @(337,327) 48x48
          position:absolute; z-index:1
        - button#sheet-close.icon-btn aria="Fechar"  @(337,327) 48x48
            display:flex; justify-content:center; align-items:center; flex-shrink:0; border-radius:24px
          - svg  @(349,339) 24x24
              flex-shrink:0; overflow:hidden
              svg: <svg viewBox="0 0 24 24" aria-hidden="true"><path d="M6 6l12 12M18 6L6 18"></path></svg>
      - div#sheet-body.sheet-body  @(0,331) 393x380
          display:flex; flex-direction:column; align-items:center; gap:12px; padding:24px 20px 8px; text-align:center
        - div.hero-ico  @(164.5,355) 64x64
            display:flex; justify-content:center; align-items:center; color:rgb(143, 147, 132); background-color:rgb(29, 33, 22); border-radius:32px
          - svg  @(181.5,372) 30x30
              flex-shrink:0; overflow:hidden
              svg: <svg viewBox="0 0 24 24" aria-hidden="true"><circle cx="12" cy="12" r="9"></circle><path d="M12 7v5l3 2"></path></svg>
        - h2#sheet-title "A entrada já fechou"  @(67.1,431) 258.8x32
            font-family:"Barlow Condensed", "Arial Narrow", sans-serif; font-size:28px; font-weight:600; line-height:32px
        - p.why "Dá para entrar até 5 minutos depois da largada. Depois disso a sala fica só para quem já está correndo."  @(36.5,475) 320x66
            color:rgb(143, 147, 132); font-size:15px; line-height:22px
        - div.facts  @(20,557) 353x146
            margin:4px 0px 0px; background-color:rgb(22, 25, 17); border:1px solid rgba(236, 232, 218, 0.1); border-radius:16px
          - div.fact  @(21,558) 351x48
              display:flex; justify-content:space-between; align-items:center; gap:16px; padding:10px 16px
            - span.k "Largada"  @(37,573) 49.9x18
                color:rgb(143, 147, 132); font-size:13px; line-height:18px
            - span.v "08:00"  @(313.1,572) 42.9x20
                font-size:15px; font-weight:500; text-align:right; font-variant-numeric:tabular-nums
          - div.fact  @(21,606) 351x48
              display:flex; justify-content:space-between; align-items:center; gap:16px; padding:10px 16px
            - span.k "Entrada até"  @(37,621.5) 69.9x18
                color:rgb(143, 147, 132); font-size:13px; line-height:18px
            - span.v "08:05"  @(313.1,620.5) 42.9x20
                font-size:15px; font-weight:500; text-align:right; font-variant-numeric:tabular-nums
          - div.fact  @(21,654) 351x48
              display:flex; justify-content:space-between; align-items:center; gap:16px; padding:10px 16px
            - span.k "Agora"  @(37,669.5) 36.9x18
                color:rgb(143, 147, 132); font-size:13px; line-height:18px
            - span.v "08:07"  @(313.1,668.5) 42.9x20
                font-size:15px; font-weight:500; text-align:right; font-variant-numeric:tabular-nums
      - div.actions  @(0,711) 393x140
          display:flex; flex-direction:column; flex-shrink:0; gap:8px; padding:12px 16px 16px
        - button#act-primary.btn.primary "Ver próximas salas"  @(16,723) 361x56
            display:flex; justify-content:center; align-items:center; color:rgb(14, 19, 6); background-color:rgb(163, 181, 101); border-radius:28px; font-size:16px; font-weight:600; line-height:22px; text-align:center; transition:transform 0.09s ease-out
        - button#act-secondary.btn.text "Entendi"  @(16,787) 361x48
            display:flex; justify-content:center; align-items:center; color:rgb(143, 147, 132); border-radius:28px; font-size:15px; font-weight:500; line-height:22px; text-align:center; transition:transform 0.09s ease-out
