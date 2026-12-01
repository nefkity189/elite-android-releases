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
    - div.slot  @(16,166) 361x74
      - button#notice.notice.tone-wait  @(16,166) 361x74
          display:flex; align-items:center; gap:12px; padding:12px 8px 12px 16px; background-color:rgba(224, 169, 58, 0.14); border:1px solid rgba(224, 169, 58, 0.28); border-radius:16px
        - span.ni  @(33,183) 40x40
            display:flex; justify-content:center; align-items:center; flex-shrink:0; color:rgb(224, 169, 58); background-color:rgba(224, 169, 58, 0.2); border-radius:20px
          - svg  @(42,192) 22x22
              flex-shrink:0; overflow:hidden
              svg: <svg viewBox="0 0 24 24" aria-hidden="true"><circle cx="9" cy="8" r="3"></circle><path d="M3 20c.5-3.500 3-5 6-5s5.500 1.500 6 5"></path><circle cx="17" cy="9" r="2.500"></circle><path d="M16 15c3 0 4.500 1.500 5 4"></path></svg>
        - span.nt  @(85,183) 223x40
            flex-grow:1
          - div.t "Você está em uma sala"  @(85,183) 223x20
              font-size:15px; font-weight:600
          - div.d "5 km das 07:30, largada em 12 min."  @(85,205) 223x18
              margin:2px 0px 0px; color:rgb(143, 147, 132); font-size:13px; line-height:18px
        - span.go  @(320,179) 48x48
            display:flex; justify-content:center; align-items:center; color:rgb(94, 98, 85)
          - svg  @(332,191) 24x24
              flex-shrink:0; overflow:hidden
              svg: <svg viewBox="0 0 24 24" aria-hidden="true"><path d="M9 5l7 7-7 7"></path></svg>
    - div.slot  [display:none]
    - div.slot  [display:none]
    - div.list  @(16,256) 361x506
        background-color:rgb(22, 25, 17); border:1px solid rgba(236, 232, 218, 0.1); border-radius:16px; overflow:hidden
      - button.mission.locked aria="07:00, 2,5 km, Ninguém entrou"  @(17,257) 359x84
          display:flex; align-items:center; gap:14px; padding:14px 8px 14px 16px
        - span.time "07:00"  @(33,282) 68x34
            color:rgb(143, 147, 132); font-family:"Barlow Condensed", "Arial Narrow", sans-serif; font-size:30px; font-weight:600; line-height:34px; font-variant-numeric:tabular-nums
        - span.mid  @(115,272) 199x54
            flex-grow:1
          - div.who "Ninguém entrou"  @(115,272) 199x20
              margin:0px 0px 6px; color:rgb(143, 147, 132); font-size:15px; font-weight:500
          - span.chip.closed "Sem corredores"  @(115,298) 124.2x28
              display:inline-flex; align-items:center; gap:6px; padding:0px 12px; color:rgb(143, 147, 132); background-color:rgb(29, 33, 22); border-radius:14px; font-size:13px; font-weight:600; line-height:18px
        - span.go  @(328,275) 40x48
            display:flex; justify-content:center; align-items:center; color:rgb(94, 98, 85)
          - svg  @(338,289) 20x20
              flex-shrink:0; overflow:hidden
              svg: <svg viewBox="0 0 24 24" aria-hidden="true"><rect x="5" y="11" width="14" height="10" rx="2"></rect><path d="M8 11V8a4 4 0 018 0v3"></path></svg>
      - button.mission.locked aria="08:00, 2,5 km, 4 corredores"  @(17,341) 359x84
          display:flex; align-items:center; gap:14px; padding:14px 8px 14px 16px
        - span.time "08:00"  @(33,366.5) 68x34
            color:rgb(143, 147, 132); font-family:"Barlow Condensed", "Arial Narrow", sans-serif; font-size:30px; font-weight:600; line-height:34px; font-variant-numeric:tabular-nums
        - span.mid  @(115,356.5) 199x54
            flex-grow:1
          - div.who "4 corredores"  @(115,356.5) 199x20
              margin:0px 0px 6px; color:rgb(143, 147, 132); font-size:15px; font-weight:500
          - span.chip.red "Você abandonou"  @(115,382.5) 130.1x28
              display:inline-flex; align-items:center; gap:6px; padding:0px 12px; color:rgb(240, 131, 126); background-color:rgba(209, 43, 43, 0.15); border-radius:14px; font-size:13px; font-weight:600; line-height:18px
        - span.go  @(328,359.5) 40x48
            display:flex; justify-content:center; align-items:center; color:rgb(94, 98, 85)
          - svg  @(338,373.5) 20x20
              flex-shrink:0; overflow:hidden
              svg: <svg viewBox="0 0 24 24" aria-hidden="true"><rect x="5" y="11" width="14" height="10" rx="2"></rect><path d="M8 11V8a4 4 0 018 0v3"></path></svg>
      - button.mission.locked aria="08:30, 2,5 km, 3 corredores"  @(17,425) 359x84
          display:flex; align-items:center; gap:14px; padding:14px 8px 14px 16px
        - span.time "08:30"  @(33,450.5) 68x34
            color:rgb(143, 147, 132); font-family:"Barlow Condensed", "Arial Narrow", sans-serif; font-size:30px; font-weight:600; line-height:34px; font-variant-numeric:tabular-nums
        - span.mid  @(115,440.5) 199x54
            flex-grow:1
          - div.who "3 corredores"  @(115,440.5) 199x20
              margin:0px 0px 6px; color:rgb(143, 147, 132); font-size:15px; font-weight:500
          - span.chip.closed "Largou há 7 min"  @(115,466.5) 123.5x28
              display:inline-flex; align-items:center; gap:6px; padding:0px 12px; color:rgb(143, 147, 132); background-color:rgb(29, 33, 22); border-radius:14px; font-size:13px; font-weight:600; line-height:18px
        - span.go  @(328,443.5) 40x48
            display:flex; justify-content:center; align-items:center; color:rgb(94, 98, 85)
          - svg  @(338,457.5) 20x20
              flex-shrink:0; overflow:hidden
              svg: <svg viewBox="0 0 24 24" aria-hidden="true"><rect x="5" y="11" width="14" height="10" rx="2"></rect><path d="M8 11V8a4 4 0 018 0v3"></path></svg>
      - button.mission aria="09:00, 2,5 km, 2 corredores"  @(17,509) 359x84
          display:flex; align-items:center; gap:14px; padding:14px 8px 14px 16px
        - span.time "09:00"  @(33,534.5) 68x34
            font-family:"Barlow Condensed", "Arial Narrow", sans-serif; font-size:30px; font-weight:600; line-height:34px; font-variant-numeric:tabular-nums
        - span.mid  @(115,524.5) 199x54
            flex-grow:1
          - div.who "2 corredores"  @(115,524.5) 199x20
              margin:0px 0px 6px; font-size:15px; font-weight:500
          - span.chip.ok "Faltam 26 min"  @(115,550.5) 112.3x28
              display:inline-flex; align-items:center; gap:6px; padding:0px 12px; color:rgb(163, 181, 101); background-color:rgba(163, 181, 101, 0.14); border-radius:14px; font-size:13px; font-weight:600; line-height:18px
        - span.go  @(328,527.5) 40x48
            display:flex; justify-content:center; align-items:center; color:rgb(94, 98, 85)
          - svg  @(338,541.5) 20x20
              flex-shrink:0; overflow:hidden
              svg: <svg viewBox="0 0 24 24" aria-hidden="true"><path d="M9 5l7 7-7 7"></path></svg>
      - button.mission.locked aria="09:30, 2,5 km, 100 corredores"  @(17,593) 359x84
          display:flex; align-items:center; gap:14px; padding:14px 8px 14px 16px
        - span.time "09:30"  @(33,618.5) 68x34
            color:rgb(143, 147, 132); font-family:"Barlow Condensed", "Arial Narrow", sans-serif; font-size:30px; font-weight:600; line-height:34px; font-variant-numeric:tabular-nums
        - span.mid  @(115,608.5) 199x54
            flex-grow:1
          - div.who "100 corredores"  @(115,608.5) 199x20
              margin:0px 0px 6px; color:rgb(143, 147, 132); font-size:15px; font-weight:500
          - span.chip.closed "Lotada"  @(115,634.5) 67x28
              display:inline-flex; align-items:center; gap:6px; padding:0px 12px; color:rgb(143, 147, 132); background-color:rgb(29, 33, 22); border-radius:14px; font-size:13px; font-weight:600; line-height:18px
        - span.go  @(328,611.5) 40x48
            display:flex; justify-content:center; align-items:center; color:rgb(94, 98, 85)
          - svg  @(338,625.5) 20x20
              flex-shrink:0; overflow:hidden
              svg: <svg viewBox="0 0 24 24" aria-hidden="true"><rect x="5" y="11" width="14" height="10" rx="2"></rect><path d="M8 11V8a4 4 0 018 0v3"></path></svg>
      - button.mission aria="10:00, 2,5 km, 0 corredores"  @(17,677) 359x84
          display:flex; align-items:center; gap:14px; padding:14px 8px 14px 16px
        - span.time "10:00"  @(33,702.5) 68x34
            font-family:"Barlow Condensed", "Arial Narrow", sans-serif; font-size:30px; font-weight:600; line-height:34px; font-variant-numeric:tabular-nums
        - span.mid  @(115,692.5) 199x54
            flex-grow:1
          - div.who "0 corredores"  @(115,692.5) 199x20
              margin:0px 0px 6px; font-size:15px; font-weight:500
          - span.chip.ok "Faltam 56 min"  @(115,718.5) 112.4x28
              display:inline-flex; align-items:center; gap:6px; padding:0px 12px; color:rgb(163, 181, 101); background-color:rgba(163, 181, 101, 0.14); border-radius:14px; font-size:13px; font-weight:600; line-height:18px
        - span.go  @(328,695.5) 40x48
            display:flex; justify-content:center; align-items:center; color:rgb(94, 98, 85)
          - svg  @(338,709.5) 20x20
              flex-shrink:0; overflow:hidden
              svg: <svg viewBox="0 0 24 24" aria-hidden="true"><path d="M9 5l7 7-7 7"></path></svg>
  - div#sheet.sheet-bg  [display:none]
