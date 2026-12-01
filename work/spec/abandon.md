# Layout spec (dp = CSS px)

Screen: 393 x 851 dp

## Design tokens (:root)
- `--page`: #000000
- `--bg`: #0A0B09
- `--card`: #161911
- `--elevated`: #1D2116
- `--line`: rgba(236,232,218,.10)
- `--line-strong`: rgba(236,232,218,.18)
- `--text`: #ECE8DA
- `--muted`: #8F9384
- `--olive`: #A3B565
- `--olive-soft`: rgba(163,181,101,.12)
- `--olive-pill`: rgba(163,181,101,.15)
- `--olive-pill-line`: rgba(163,181,101,.55)
- `--red-pill-line`: rgba(209,43,43,.55)
- `--avatar`: #3B4426
- `--on-red-soft`: rgba(255,244,240,.18)
- `--red`: #D12B2B
- `--red-soft`: rgba(209,43,43,.15)
- `--red-line`: rgba(209,43,43,.35)
- `--red-fill`: rgba(209,43,43,.30)
- `--red-text`: #F0837E
- `--on-red`: #FFF4F0
- `--num`: "Barlow Condensed","Arial Narrow",sans-serif
- `--ui`: "Inter",sans-serif

## Fonts used  (loaded=false means the browser fell back — install the real font files in the native app!)
- Inter  loaded=True
- Barlow Condensed  loaded=True

## Media queries (responsive rules to port)
- `@media (prefers-reduced-motion: reduce)`

## Animations / transitions running or defined
- none active in this state

## Element tree (indent = nesting; x,y relative to screen)
- main  @(0,0) 393x851
    position:relative; flex-shrink:0; background-color:rgb(10, 11, 9); overflow:hidden
  - div.col  @(0,0) 393x851
      display:flex; position:absolute; flex-direction:column; gap:10px; padding:32px 16px 20px
    - header.pills  @(16,32) 361x34
        display:flex; justify-content:space-between; align-items:center; flex-shrink:0
      - span.pill.olive "5K · 06:30"  @(16,32) 90.7x34
          display:flex; align-items:center; gap:6px; padding:0px 12px; color:rgb(163, 181, 101); background-color:rgba(163, 181, 101, 0.15); border-radius:24px; box-shadow:rgba(163, 181, 101, 0.55) 0px 0px 0px 1px inset; font-size:13px; font-weight:700; line-height:16px
      - span.pill.red "●  AO VIVO"  @(113.7,32) 92.8x34
          display:flex; align-items:center; gap:6px; padding:0px 12px; color:rgb(209, 43, 43); background-color:rgba(209, 43, 43, 0.15); border-radius:24px; box-shadow:rgba(209, 43, 43, 0.55) 0px 0px 0px 1px inset; font-size:13px; font-weight:700; line-height:16px
      - span.pill.olive "1º a concluir vence"  @(213.6,32) 163.4x34
          display:flex; align-items:center; gap:6px; padding:0px 12px; color:rgb(163, 181, 101); background-color:rgba(163, 181, 101, 0.15); border-radius:24px; box-shadow:rgba(163, 181, 101, 0.55) 0px 0px 0px 1px inset; font-size:13px; font-weight:700; line-height:16px
        - svg  @(225.6,42) 14x14
            overflow:hidden
            svg: <svg data-id="race.pills.rule.flag" aria-hidden="true" data-icon="material:Flag" viewBox="0 0 24 24" width="14" height="14"><path fill="currentColor" d="M14.4 6L14 4H5v17h2v-7h5.6l.4 2h7V6z"></path></svg>
    - section.timer  @(16,76) 361x138
        display:flex; flex-direction:column; align-items:center; flex-shrink:0; padding:6px 0px
      - p.t-lb "TEMPO DECORRIDO"  @(124.6,82) 143.8x16
          color:rgb(143, 147, 132); font-size:13px; font-weight:700; line-height:16px; letter-spacing:1.1px
      - p.t-big "14:32"  @(92.2,98) 208.6x110
          font-family:"Barlow Condensed", "Arial Narrow", sans-serif; font-size:92px; font-weight:700; line-height:110px; font-variant-numeric:tabular-nums
    - section.card  @(16,224) 361x86
        display:flex; flex-direction:column; flex-shrink:0; gap:10px; padding:14px; background-color:rgb(22, 25, 17); border-radius:18px; box-shadow:rgba(236, 232, 218, 0.1) 0px 0px 0px 1px inset
      - div.prog-row  @(30,238) 333x38
          display:flex; justify-content:space-between; align-items:flow-end
        - p.km "2,41"  @(30,238) 101.8x38
            font-family:"Barlow Condensed", "Arial Narrow", sans-serif; font-size:32px; font-weight:700; line-height:38px
          - small "/ 5,0 km"  @(73.6,251) 58.1x23
              color:rgb(143, 147, 132); font-size:19px; font-weight:500; line-height:23px
        - p.pct "48%"  @(324.1,248) 38.9x28
            color:rgb(163, 181, 101); font-family:"Barlow Condensed", "Arial Narrow", sans-serif; font-size:23px; font-weight:700; line-height:28px
      - div.bar  @(30,286) 333x10
          background-color:rgb(29, 33, 22); border-radius:5px; overflow:hidden
        - div.bar-fill  @(30,286) 159.8x10
            background-color:rgb(163, 181, 101); border-radius:5px
    - div.metrics  @(16,320) 361x87
        display:flex; flex-shrink:0; gap:10px
      - section.card  @(16,320) 175.5x87
          display:flex; flex-direction:column; flex-grow:1; gap:10px; padding:14px; background-color:rgb(22, 25, 17); border-radius:18px; box-shadow:rgba(236, 232, 218, 0.1) 0px 0px 0px 1px inset
        - p.m-lb "PACE ATUAL"  @(30,334) 147.5x13
            color:rgb(143, 147, 132); font-size:11px; font-weight:700; line-height:13px; letter-spacing:1px
        - p.m-v "6:02"  @(30,357) 147.5x36
            font-family:"Barlow Condensed", "Arial Narrow", sans-serif; font-size:30px; font-weight:700; line-height:36px
      - section.card  @(201.5,320) 175.5x87
          display:flex; flex-direction:column; flex-grow:1; gap:10px; padding:14px; background-color:rgb(22, 25, 17); border-radius:18px; box-shadow:rgba(236, 232, 218, 0.1) 0px 0px 0px 1px inset
        - p.m-lb "SUA POSIÇÃO"  @(215.5,334) 147.5x13
            color:rgb(143, 147, 132); font-size:11px; font-weight:700; line-height:13px; letter-spacing:1px
        - p.m-v.o "1º"  @(215.5,357) 147.5x36
            color:rgb(163, 181, 101); font-family:"Barlow Condensed", "Arial Narrow", sans-serif; font-size:30px; font-weight:700; line-height:36px
    - section.card.board  @(16,417) 361x312
        display:flex; flex-direction:column; flex-grow:1; gap:10px; padding:14px; background-color:rgb(22, 25, 17); border-radius:18px; box-shadow:rgba(236, 232, 218, 0.1) 0px 0px 0px 1px inset
      - div.sec  @(30,431) 333x19
          display:flex; justify-content:space-between
        - p.sec-t "Placar ao vivo"  @(30,431) 109.1x19
            font-weight:700; line-height:19px
        - p.sec-r "Dados do servidor"  @(258.7,435) 104.3x14
            color:rgb(143, 147, 132); font-size:12px; line-height:14px
      - div.rows  @(30,460) 333x255
          display:flex; flex-direction:column; overflow:hidden
        - div.rrow.own  @(30,460) 333x60
            display:flex; align-items:center; flex-shrink:0; gap:9px; padding:0px 10px; background-color:rgba(163, 181, 101, 0.12); border-radius:14px
          - span.rpos "—"  @(40,478.5) 24x23
              color:rgb(163, 181, 101); font-family:"Barlow Condensed", "Arial Narrow", sans-serif; font-size:19px; font-weight:700; line-height:23px
          - span.av.hi "EU"  @(73,472) 36x36
              display:grid; align-items:center; flex-shrink:0; background-color:rgb(59, 68, 38); border-radius:18px; box-shadow:rgb(163, 181, 101) 0px 0px 0px 2px inset; font-family:"Barlow Condensed", "Arial Narrow", sans-serif; font-size:14px; font-weight:700; line-height:16px; grid-template-columns:36px
          - div.rtx  @(118,473.5) 174.9x33
              flex-grow:1
            - p.rname "Você"  @(118,473.5) 174.9x17
                font-size:14px; font-weight:700; line-height:17px
            - p.rdet "Tempo: 14:32"  @(118,490.5) 174.9x16
                display:flex; align-items:center; gap:4px; color:rgb(143, 147, 132); font-size:11px; line-height:13px
              - svg  @(118,490.5) 16x16
                  overflow:hidden
                  svg: <svg data-id="race.board.row1.shield" aria-hidden="true" data-icon="custom:LeagueBadge" viewBox="0 0 24 24" width="16" height="16"><path fill="currentColor" d="M12 2L3 6v6c0 5.25 3.8 10.15 9 11 5.2-.85 9-5.75 9-11V6z"></path></svg>
          - div.rval  @(301.9,472) 51.1x36
              text-align:right
            - p.rkm "2,41 km"  @(301.9,472) 51.1x23
                font-family:"Barlow Condensed", "Arial Narrow", sans-serif; font-size:19px; font-weight:700; line-height:23px
            - p.rmv "—"  @(301.9,495) 51.1x13
                color:rgb(163, 181, 101); font-size:11px; line-height:13px
        - div.rrow  @(30,520) 333x60
            display:flex; align-items:center; flex-shrink:0; gap:9px; padding:0px 10px; background-color:rgb(22, 25, 17); border-radius:14px
          - span.rpos "—"  @(40,538.5) 24x23
              color:rgb(143, 147, 132); font-family:"Barlow Condensed", "Arial Narrow", sans-serif; font-size:19px; font-weight:700; line-height:23px
          - span.av "RA"  @(73,532) 36x36
              display:grid; align-items:center; flex-shrink:0; background-color:rgb(59, 68, 38); border-radius:18px; box-shadow:rgba(236, 232, 218, 0.1) 0px 0px 0px 1px inset; font-family:"Barlow Condensed", "Arial Narrow", sans-serif; font-size:14px; font-weight:700; line-height:16px; grid-template-columns:36px
          - div.rtx  @(118,533.5) 171.9x33
              flex-grow:1
            - p.rname "Rafael Nunes"  @(118,533.5) 171.9x17
                font-size:14px; font-weight:700; line-height:17px
            - p.rdet "Tempo: 14:32"  @(118,550.5) 171.9x16
                display:flex; align-items:center; gap:4px; color:rgb(143, 147, 132); font-size:11px; line-height:13px
              - svg  @(118,550.5) 16x16
                  overflow:hidden
                  svg: <svg data-id="race.board.row2.shield" aria-hidden="true" data-icon="custom:LeagueBadge" viewBox="0 0 24 24" width="16" height="16"><path fill="currentColor" d="M12 2L3 6v6c0 5.25 3.8 10.15 9 11 5.2-.85 9-5.75 9-11V6z"></path></svg>
          - div.rval  @(298.9,532) 54.1x36
              text-align:right
            - p.rkm "2,36 km"  @(298.9,532) 54.1x23
                font-family:"Barlow Condensed", "Arial Narrow", sans-serif; font-size:19px; font-weight:700; line-height:23px
            - p.rmv "—"  @(298.9,555) 54.1x13
                color:rgb(163, 181, 101); font-size:11px; line-height:13px
        - div.rrow  @(30,580) 333x60
            display:flex; align-items:center; flex-shrink:0; gap:9px; padding:0px 10px; background-color:rgb(22, 25, 17); border-radius:14px
          - span.rpos "—"  @(40,598.5) 24x23
              color:rgb(143, 147, 132); font-family:"Barlow Condensed", "Arial Narrow", sans-serif; font-size:19px; font-weight:700; line-height:23px
          - span.av "CA"  @(73,592) 36x36
              display:grid; align-items:center; flex-shrink:0; background-color:rgb(59, 68, 38); border-radius:18px; box-shadow:rgba(236, 232, 218, 0.1) 0px 0px 0px 1px inset; font-family:"Barlow Condensed", "Arial Narrow", sans-serif; font-size:14px; font-weight:700; line-height:16px; grid-template-columns:36px
          - div.rtx  @(118,593.5) 174.7x33
              flex-grow:1
            - p.rname "Camila Prado"  @(118,593.5) 174.7x17
                font-size:14px; font-weight:700; line-height:17px
            - p.rdet "Tempo: 14:32 - sinal atrasado"  @(118,610.5) 174.7x16
                display:flex; align-items:center; gap:4px; color:rgb(143, 147, 132); font-size:11px; line-height:13px
              - svg  @(118,610.5) 16x16
                  overflow:hidden
                  svg: <svg data-id="race.board.row3.shield" aria-hidden="true" data-icon="custom:LeagueBadge" viewBox="0 0 24 24" width="16" height="16"><path fill="currentColor" d="M12 2L3 6v6c0 5.25 3.8 10.15 9 11 5.2-.85 9-5.75 9-11V6z"></path></svg>
          - div.rval  @(301.7,592) 51.3x36
              text-align:right
            - p.rkm "2,12 km"  @(301.7,592) 51.3x23
                font-family:"Barlow Condensed", "Arial Narrow", sans-serif; font-size:19px; font-weight:700; line-height:23px
            - p.rmv "—"  @(301.7,615) 51.3x13
                color:rgb(163, 181, 101); font-size:11px; line-height:13px
        - div.rrow  @(30,640) 333x60
            display:flex; align-items:center; flex-shrink:0; gap:9px; padding:0px 10px; background-color:rgb(22, 25, 17); border-radius:14px
          - span.rpos "—"  @(40,658.5) 24x23
              color:rgb(143, 147, 132); font-family:"Barlow Condensed", "Arial Narrow", sans-serif; font-size:19px; font-weight:700; line-height:23px
          - span.av "DI"  @(73,652) 36x36
              display:grid; align-items:center; flex-shrink:0; background-color:rgb(59, 68, 38); border-radius:18px; box-shadow:rgba(236, 232, 218, 0.1) 0px 0px 0px 1px inset; font-family:"Barlow Condensed", "Arial Narrow", sans-serif; font-size:14px; font-weight:700; line-height:16px; grid-template-columns:36px
          - div.rtx  @(118,653.5) 174.8x33
              flex-grow:1
            - p.rname "Diego Salles"  @(118,653.5) 174.8x17
                font-size:14px; font-weight:700; line-height:17px
            - p.rdet "Tempo: 14:32"  @(118,670.5) 174.8x16
                display:flex; align-items:center; gap:4px; color:rgb(143, 147, 132); font-size:11px; line-height:13px
              - svg  @(118,670.5) 16x16
                  overflow:hidden
                  svg: <svg data-id="race.board.row4.shield" aria-hidden="true" data-icon="custom:LeagueBadge" viewBox="0 0 24 24" width="16" height="16"><path fill="currentColor" d="M12 2L3 6v6c0 5.25 3.8 10.15 9 11 5.2-.85 9-5.75 9-11V6z"></path></svg>
          - div.rval  @(301.8,652) 51.2x36
              text-align:right
            - p.rkm "1,98 km"  @(301.8,652) 51.2x23
                font-family:"Barlow Condensed", "Arial Narrow", sans-serif; font-size:19px; font-weight:700; line-height:23px
            - p.rmv "—"  @(301.8,675) 51.2x13
                color:rgb(163, 181, 101); font-size:11px; line-height:13px
        - div.rrow  @(30,700) 333x60
            display:flex; align-items:center; flex-shrink:0; gap:9px; padding:0px 10px; background-color:rgb(22, 25, 17); border-radius:14px
          - span.rpos "—"  @(40,718.5) 24x23
              color:rgb(143, 147, 132); font-family:"Barlow Condensed", "Arial Narrow", sans-serif; font-size:19px; font-weight:700; line-height:23px
          - span.av "BR"  @(73,712) 36x36
              display:grid; align-items:center; flex-shrink:0; background-color:rgb(59, 68, 38); border-radius:18px; box-shadow:rgba(236, 232, 218, 0.1) 0px 0px 0px 1px inset; font-family:"Barlow Condensed", "Arial Narrow", sans-serif; font-size:14px; font-weight:700; line-height:16px; grid-template-columns:36px
          - div.rtx  @(118,713.5) 176x33
              flex-grow:1
            - p.rname "Bruna Teles"  @(118,713.5) 176x17
                font-size:14px; font-weight:700; line-height:17px
            - p.rdet "Tempo: 14:32"  @(118,730.5) 176x16
                display:flex; align-items:center; gap:4px; color:rgb(143, 147, 132); font-size:11px; line-height:13px
              - svg  @(118,730.5) 16x16
                  overflow:hidden
                  svg: <svg data-id="race.board.row5.shield" aria-hidden="true" data-icon="custom:LeagueBadge" viewBox="0 0 24 24" width="16" height="16"><path fill="currentColor" d="M12 2L3 6v6c0 5.25 3.8 10.15 9 11 5.2-.85 9-5.75 9-11V6z"></path></svg>
          - div.rval  @(303,712) 50x36
              text-align:right
            - p.rkm "1,75 km"  @(303,712) 50x23
                font-family:"Barlow Condensed", "Arial Narrow", sans-serif; font-size:19px; font-weight:700; line-height:23px
            - p.rmv "—"  @(303,735) 50x13
                color:rgb(163, 181, 101); font-size:11px; line-height:13px
    - p.info "Conclua a distância para registrar o resultado."  @(16,739) 361x18
        display:flex; justify-content:center; align-items:center; flex-shrink:0; gap:6px; padding:2px 0px 0px; color:rgb(143, 147, 132); font-size:12px; line-height:14px
      - svg  @(54.8,741) 16x16
          overflow:hidden
          svg: <svg data-id="race.info.icon" aria-hidden="true" data-icon="material:Info" viewBox="0 0 24 24" width="16" height="16"><path fill="currentColor" d="M11 7h2v2h-2zm0 4h2v6h-2zm1-9C6.48 2 2 6.48 2 12s4.48 10 10 10 10-4.48 10-10S17.52 2 12 2zm0 18c-4.41 0-8-3.59-8-8s3.59-8 8-8 8 3.59 8 8-3.59 8-8 8z"></path></svg>
    - button.abandon aria="Abandonar missão. Segure por 1,5 segundos para confirmar."  @(16,767) 361x64
        display:flex; position:relative; align-items:center; flex-shrink:0; gap:12px; padding:0px 14px 0px 12px; background-color:rgb(22, 25, 17); border-radius:32px; box-shadow:rgba(209, 43, 43, 0.35) 0px 0px 0px 1px inset; font-size:13.3333px; overflow:hidden; transition:transform 0.1s cubic-bezier(0.4, 0, 0.2, 1), box-shadow 0.15s linear
      - span.ab-fill  @(16,767) 0x64
          position:absolute; background-color:rgba(209, 43, 43, 0.3); transform:matrix(0, 0, 0, 1, 0, 0); transition:transform 0.2s cubic-bezier(0.4, 0, 0.2, 1)
      - span.ab-edge  @(14,767) 2x64
          position:absolute; background-color:rgb(209, 43, 43); opacity:0
      - span.ab-ico  @(28,779) 40x40
          display:grid; position:relative; align-items:center; flex-shrink:0; color:rgb(240, 131, 126); background-color:rgba(209, 43, 43, 0.15); border-radius:20px; grid-template-columns:40px
        - svg  @(37,788) 22x22
            overflow:hidden
            svg: <svg data-id="race.abandon.icon.glyph" aria-hidden="true" data-icon="material:ExitToApp" viewBox="0 0 24 24" width="22" height="22"><path fill="currentColor" d="M10.09 15.59L11.5 17l5-5-5-5-1.41 1.41L12.67 11H3v2h9.67l-2.58 2.59zM19 3H5c-1.11 0-2 .9-2 2v4h2V5h14v14H5v-4H3v4c0 1.1.89 2 2 2h14c1.1 0 2-.9 2-2V5c0-1.1-.9-2-2-2z"></path></svg>
      - span.ab-tx  @(80,782) 222.3x34
          display:flex; position:relative; flex-direction:column; flex-grow:1
        - span.ab-title "Abandonar missão"  @(80,782) 222.3x18
            font-size:15px; font-weight:700; line-height:18px
        - span.ab-cap "Segure para confirmar"  @(80,802) 222.3x14
            margin:2px 0px 0px; color:rgb(143, 147, 132); font-size:12px; line-height:14px
      - span.ab-chip "1,5 s"  @(314.3,785) 48.7x28
          display:flex; position:relative; align-items:center; flex-shrink:0; padding:0px 10px; color:rgb(240, 131, 126); background-color:rgba(209, 43, 43, 0.15); border-radius:14px; box-shadow:rgba(209, 43, 43, 0.35) 0px 0px 0px 1px inset; font-size:12px; font-weight:700; line-height:14px; font-variant-numeric:tabular-nums
