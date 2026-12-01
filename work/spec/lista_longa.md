# Layout spec (dp = CSS px)

Screen: 393 x 851 dp

## Design tokens (:root)
- `--page`: #000000
- `--bg`: #0A0B09
- `--surface`: #10120D
- `--card`: #161911
- `--elevated`: #1D2116
- `--line`: rgba(236,232,218,.10)
- `--line-strong`: rgba(236,232,218,.18)
- `--text`: #ECE8DA
- `--muted`: #8F9384
- `--dim`: #5E6255
- `--olive`: #A3B565
- `--olive-soft`: rgba(163,181,101,.14)
- `--on-olive`: #0E1306
- `--brass`: #C9A24B
- `--brass-soft`: rgba(201,162,75,.14)
- `--step-rest`: #4A4E40
- `--scrim`: rgba(0,0,0,.62)
- `--press-dark`: rgba(0,0,0,.08)
- `--press-light`: rgba(236,232,218,.10)
- `--fade-end`: rgba(29,33,22,0)
- `--num`: "Barlow Condensed","Arial Narrow",sans-serif
- `--ui`: "Inter",sans-serif

## Fonts used  (loaded=false means the browser fell back — install the real font files in the native app!)
- Inter  loaded=True
- Barlow Condensed  loaded=False

## Media queries (responsive rules to port)
- `@media (prefers-reduced-motion: reduce)`

## Animations / transitions running or defined
- **modal-scrim-in** on `div.scrim`: 200ms, delay 0ms, iterations 1, easing `linear`, direction normal
    - keyframe {"offset": 0, "easing": "cubic-bezier(0.4, 0, 0.2, 1)", "opacity": "0"}
    - keyframe {"offset": 1, "easing": "cubic-bezier(0.4, 0, 0.2, 1)", "opacity": "1"}
- **modal-card-in** on `section.card`: 200ms, delay 0ms, iterations 1, easing `linear`, direction normal
    - keyframe {"offset": 0, "easing": "cubic-bezier(0.4, 0, 0.2, 1)", "transform": "scale(0.96)", "opacity": "0"}
    - keyframe {"offset": 1, "easing": "cubic-bezier(0.4, 0, 0.2, 1)", "transform": "scale(1)", "opacity": "1"}

## Element tree (indent = nesting; x,y relative to screen)
- main  @(0,0) 393x851
    position:relative; flex-shrink:0; background-color:rgb(10, 11, 9); overflow:hidden
  - div.backdrop  @(0,0) 393x851
      position:absolute; padding:44px 16px 0px
    - h1.bk-title "Plano de treino"  @(16,44) 361x44
        display:flex; align-items:center; font-family:"Barlow Condensed", "Arial Narrow", sans-serif; font-size:24px; font-weight:700; line-height:24px; letter-spacing:0.96px; text-transform:uppercase
    - section.bk-card  @(16,100) 361x92
        padding:16px; margin:12px 0px 0px; background-color:rgb(22, 25, 17); border-radius:20px; box-shadow:rgba(236, 232, 218, 0.18) 0px 0px 0px 1px inset
      - p.bk-label "Etapa atual"  @(32,116) 329x16
          color:rgb(143, 147, 132); font-size:11px; font-weight:600; line-height:16px; letter-spacing:1.32px; text-transform:uppercase
      - p.bk-big "Semana 1 de 6"  @(32,138) 329x36
          margin:6px 0px 0px; font-family:"Barlow Condensed", "Arial Narrow", sans-serif; font-size:32px; font-weight:700; line-height:36px
    - section.bk-week "Semana 1"  @(16,204) 361x64
        padding:16px; margin:12px 0px 0px; background-color:rgb(22, 25, 17); border-radius:20px; box-shadow:rgba(236, 232, 218, 0.18) 0px 0px 0px 1px inset; font-family:"Barlow Condensed", "Arial Narrow", sans-serif; font-size:18px; font-weight:700; line-height:32px
    - section.bk-week "Semana 2"  @(16,280) 361x64
        padding:16px; margin:12px 0px 0px; background-color:rgb(22, 25, 17); border-radius:20px; box-shadow:rgba(236, 232, 218, 0.18) 0px 0px 0px 1px inset; font-family:"Barlow Condensed", "Arial Narrow", sans-serif; font-size:18px; font-weight:700; line-height:32px
    - section.bk-week "Semana 3"  @(16,356) 361x64
        padding:16px; margin:12px 0px 0px; background-color:rgb(22, 25, 17); border-radius:20px; box-shadow:rgba(236, 232, 218, 0.18) 0px 0px 0px 1px inset; font-family:"Barlow Condensed", "Arial Narrow", sans-serif; font-size:18px; font-weight:700; line-height:32px
    - section.bk-week "Semana 4"  @(16,432) 361x64
        padding:16px; margin:12px 0px 0px; background-color:rgb(22, 25, 17); border-radius:20px; box-shadow:rgba(236, 232, 218, 0.18) 0px 0px 0px 1px inset; font-family:"Barlow Condensed", "Arial Narrow", sans-serif; font-size:18px; font-weight:700; line-height:32px
    - section.bk-week "Semana 5"  @(16,508) 361x64
        padding:16px; margin:12px 0px 0px; background-color:rgb(22, 25, 17); border-radius:20px; box-shadow:rgba(236, 232, 218, 0.18) 0px 0px 0px 1px inset; font-family:"Barlow Condensed", "Arial Narrow", sans-serif; font-size:18px; font-weight:700; line-height:32px
  - div.scrim  @(0,0) 393x851
      position:absolute; background-color:rgba(0, 0, 0, 0.62); animation:0.2s cubic-bezier(0.4, 0, 0.2, 1) both modal-scrim-in
  - div.layer  @(0,0) 393x851
      display:flex; position:absolute; justify-content:center; align-items:center
    - section.card aria="Detalhe do treino"  @(24,59.5) 345x732
        display:flex; flex-direction:column; flex-shrink:0; padding:20px; background-color:rgb(29, 33, 22); border-radius:20px; box-shadow:rgba(236, 232, 218, 0.18) 0px 0px 0px 1px inset; transform:matrix(1, 0, 0, 1, 0, 0); animation:0.2s cubic-bezier(0.4, 0, 0.2, 1) both modal-card-in
      - header.head  @(44,79.5) 305x48
          display:flex; align-items:flow-start; flex-shrink:0
        - div.head-tx  @(44,79.5) 305x48
            flex-grow:1
          - h2.head-title "Semana 1 • Leve Alternado"  @(44,79.5) 305x26
              display:flow-root; font-family:"Barlow Condensed", "Arial Narrow", sans-serif; font-size:22px; font-weight:600; line-height:26px; overflow:hidden
          - p.head-meta "•"  @(44,109.5) 305x18
              margin:4px 0px 0px; color:rgb(143, 147, 132); font-size:13px; line-height:18px
            - span "Sexta-feira, 27 de novembro"  @(44,110.5) 175.1x16
            - b "26 min"  @(233.8,110.5) 42.8x16
                color:rgb(236, 232, 218); font-weight:600
          - p.head-sum  [display:none]
      - div.list-wrap  @(44,143.5) 305x496
          display:flex; position:relative; flex-direction:column; margin:16px 0px 0px
        - div.list.list-default  [display:none]
        - div.list.list-long  @(44,143.5) 305x496
            display:flex; flex-direction:column; gap:8px
          - div.step.warm  @(44,143.5) 305x82
              display:flex; align-items:center; flex-shrink:0; gap:12px; padding:12px; background-color:rgb(22, 25, 17); border-radius:16px; box-shadow:rgba(236, 232, 218, 0.18) 0px 0px 0px 1px inset
            - div.ic  @(56,162.5) 44x44
                display:grid; align-items:center; flex-shrink:0; color:rgb(201, 162, 75); background-color:rgba(201, 162, 75, 0.14); border-radius:22px; grid-template-columns:44px
              - svg  @(67,173.5) 22x22
                  overflow:hidden
                  svg: <svg data-id="modal.long.step.1.icon.glyph" data-icon="material:DirectionsWalk" aria-hidden="true" viewBox="0 0 24 24" width="22" height="22"><path fill="currentColor" d="M13.5 5.5c1.1 0 2-.9 2-2s-.9-2-2-2-2 .9-2 2 .9 2 2 2zM9.8 8.9L7 23h2.1l1.8-8 2.1 2v6h2v-7.5l-2.1-2 .6-3C14.8 12 16.8 13 19 13v-2c-1.9 0-3.5-1-4.3-2.4l-1-1.6c-.4-.6-1-1-1.7-1-.3 0-.5.1-.8.1L6 8.3V13h2V9.6l1.8-.7"></path></svg>
            - div.tx  @(112,155.5) 167x58
                flex-grow:1
              - p.ttl "Aquecimento"  @(112,155.5) 167x20
                  font-size:14px; font-weight:600; line-height:20px
              - p.sub "Caminhada em ritmo confortável"  @(112,177.5) 167x36
                  margin:2px 0px 0px; color:rgb(143, 147, 132); font-size:12.5px; line-height:18px
            - span.bd "5 min"  @(291,174.5) 46x20
                flex-shrink:0; padding:2px 8px; color:rgb(201, 162, 75); background-color:rgba(201, 162, 75, 0.14); border-radius:8px; font-size:11px; font-weight:700; line-height:16px; letter-spacing:0.13px
          - div.step.run  @(44,233.5) 305x68
              display:flex; align-items:center; flex-shrink:0; gap:12px; padding:12px; background-color:rgb(22, 25, 17); border-radius:16px; box-shadow:rgba(236, 232, 218, 0.18) 0px 0px 0px 1px inset
            - div.ic  @(56,245.5) 44x44
                display:grid; align-items:center; flex-shrink:0; color:rgb(163, 181, 101); background-color:rgba(163, 181, 101, 0.14); border-radius:22px; grid-template-columns:44px
              - svg  @(67,256.5) 22x22
                  overflow:hidden
                  svg: <svg data-id="modal.long.step.2.icon.glyph" data-icon="material:DirectionsRun" aria-hidden="true" viewBox="0 0 24 24" width="22" height="22"><path fill="currentColor" d="M13.49 5.48c1.1 0 2-.9 2-2s-.9-2-2-2-2 .9-2 2 .9 2 2 2zm-3.6 13.9l1-4.4 2.1 2v6h2v-7.5l-2.1-2 .6-3c1.3 1.5 3.3 2.5 5.5 2.5v-2c-1.9 0-3.5-1-4.3-2.4l-1-1.6c-.4-.6-1-1-1.7-1-.3 0-.5.1-.8.1l-5.2 2.2v4.7h2v-3.4l1.8-.7-1.6 8.1-4.9-1-.4 2 7 1.4z"></path></svg>
            - div.tx  @(112,257.5) 167x20
                flex-grow:1
              - p.ttl "Corra (leve) 5 min"  @(112,257.5) 167x20
                  font-size:14px; font-weight:600; line-height:20px
            - span.bd "5 min"  @(291,257.5) 46x20
                flex-shrink:0; padding:2px 8px; color:rgb(163, 181, 101); background-color:rgba(163, 181, 101, 0.14); border-radius:8px; font-size:11px; font-weight:700; line-height:16px; letter-spacing:0.13px
          - div.step.walk  @(44,309.5) 305x68
              display:flex; align-items:center; flex-shrink:0; gap:12px; padding:12px; background-color:rgb(22, 25, 17); border-radius:16px; box-shadow:rgba(236, 232, 218, 0.18) 0px 0px 0px 1px inset
            - div.ic  @(56,321.5) 44x44
                display:grid; align-items:center; flex-shrink:0; color:rgb(143, 147, 132); background-color:rgb(22, 25, 17); border-radius:22px; box-shadow:rgba(236, 232, 218, 0.18) 0px 0px 0px 1px inset; grid-template-columns:44px
              - svg  @(67,332.5) 22x22
                  overflow:hidden
                  svg: <svg data-id="modal.long.step.3.icon.glyph" data-icon="material:DirectionsWalk" aria-hidden="true" viewBox="0 0 24 24" width="22" height="22"><path fill="currentColor" d="M13.5 5.5c1.1 0 2-.9 2-2s-.9-2-2-2-2 .9-2 2 .9 2 2 2zM9.8 8.9L7 23h2.1l1.8-8 2.1 2v6h2v-7.5l-2.1-2 .6-3C14.8 12 16.8 13 19 13v-2c-1.9 0-3.5-1-4.3-2.4l-1-1.6c-.4-.6-1-1-1.7-1-.3 0-.5.1-.8.1L6 8.3V13h2V9.6l1.8-.7"></path></svg>
            - div.tx  @(112,333.5) 169.1x20
                flex-grow:1
              - p.ttl "Caminhe (leve) 1 min"  @(112,333.5) 169.1x20
                  font-size:14px; font-weight:600; line-height:20px
            - span.bd "1 min"  @(293.1,333.5) 43.9x20
                flex-shrink:0; padding:2px 8px; color:rgb(143, 147, 132); background-color:rgb(29, 33, 22); border-radius:8px; font-size:11px; font-weight:700; line-height:16px; letter-spacing:0.13px
          - div.step.run  @(44,385.5) 305x68
              display:flex; align-items:center; flex-shrink:0; gap:12px; padding:12px; background-color:rgb(22, 25, 17); border-radius:16px; box-shadow:rgba(236, 232, 218, 0.18) 0px 0px 0px 1px inset
            - div.ic  @(56,397.5) 44x44
                display:grid; align-items:center; flex-shrink:0; color:rgb(163, 181, 101); background-color:rgba(163, 181, 101, 0.14); border-radius:22px; grid-template-columns:44px
              - svg  @(67,408.5) 22x22
                  overflow:hidden
                  svg: <svg data-id="modal.long.step.4.icon.glyph" data-icon="material:DirectionsRun" aria-hidden="true" viewBox="0 0 24 24" width="22" height="22"><path fill="currentColor" d="M13.49 5.48c1.1 0 2-.9 2-2s-.9-2-2-2-2 .9-2 2 .9 2 2 2zm-3.6 13.9l1-4.4 2.1 2v6h2v-7.5l-2.1-2 .6-3c1.3 1.5 3.3 2.5 5.5 2.5v-2c-1.9 0-3.5-1-4.3-2.4l-1-1.6c-.4-.6-1-1-1.7-1-.3 0-.5.1-.8.1l-5.2 2.2v4.7h2v-3.4l1.8-.7-1.6 8.1-4.9-1-.4 2 7 1.4z"></path></svg>
            - div.tx  @(112,409.5) 167x20
                flex-grow:1
              - p.ttl "Corra (leve) 5 min"  @(112,409.5) 167x20
                  font-size:14px; font-weight:600; line-height:20px
            - span.bd "5 min"  @(291,409.5) 46x20
                flex-shrink:0; padding:2px 8px; color:rgb(163, 181, 101); background-color:rgba(163, 181, 101, 0.14); border-radius:8px; font-size:11px; font-weight:700; line-height:16px; letter-spacing:0.13px
          - div.step.walk  @(44,461.5) 305x68
              display:flex; align-items:center; flex-shrink:0; gap:12px; padding:12px; background-color:rgb(22, 25, 17); border-radius:16px; box-shadow:rgba(236, 232, 218, 0.18) 0px 0px 0px 1px inset
            - div.ic  @(56,473.5) 44x44
                display:grid; align-items:center; flex-shrink:0; color:rgb(143, 147, 132); background-color:rgb(22, 25, 17); border-radius:22px; box-shadow:rgba(236, 232, 218, 0.18) 0px 0px 0px 1px inset; grid-template-columns:44px
              - svg  @(67,484.5) 22x22
                  overflow:hidden
                  svg: <svg data-id="modal.long.step.5.icon.glyph" data-icon="material:DirectionsWalk" aria-hidden="true" viewBox="0 0 24 24" width="22" height="22"><path fill="currentColor" d="M13.5 5.5c1.1 0 2-.9 2-2s-.9-2-2-2-2 .9-2 2 .9 2 2 2zM9.8 8.9L7 23h2.1l1.8-8 2.1 2v6h2v-7.5l-2.1-2 .6-3C14.8 12 16.8 13 19 13v-2c-1.9 0-3.5-1-4.3-2.4l-1-1.6c-.4-.6-1-1-1.7-1-.3 0-.5.1-.8.1L6 8.3V13h2V9.6l1.8-.7"></path></svg>
            - div.tx  @(112,485.5) 169.1x20
                flex-grow:1
              - p.ttl "Caminhe (leve) 1 min"  @(112,485.5) 169.1x20
                  font-size:14px; font-weight:600; line-height:20px
            - span.bd "1 min"  @(293.1,485.5) 43.9x20
                flex-shrink:0; padding:2px 8px; color:rgb(143, 147, 132); background-color:rgb(29, 33, 22); border-radius:8px; font-size:11px; font-weight:700; line-height:16px; letter-spacing:0.13px
          - div.step.run  @(44,537.5) 305x68
              display:flex; align-items:center; flex-shrink:0; gap:12px; padding:12px; background-color:rgb(22, 25, 17); border-radius:16px; box-shadow:rgba(236, 232, 218, 0.18) 0px 0px 0px 1px inset
            - div.ic  @(56,549.5) 44x44
                display:grid; align-items:center; flex-shrink:0; color:rgb(163, 181, 101); background-color:rgba(163, 181, 101, 0.14); border-radius:22px; grid-template-columns:44px
              - svg  @(67,560.5) 22x22
                  overflow:hidden
                  svg: <svg data-id="modal.long.step.6.icon.glyph" data-icon="material:DirectionsRun" aria-hidden="true" viewBox="0 0 24 24" width="22" height="22"><path fill="currentColor" d="M13.49 5.48c1.1 0 2-.9 2-2s-.9-2-2-2-2 .9-2 2 .9 2 2 2zm-3.6 13.9l1-4.4 2.1 2v6h2v-7.5l-2.1-2 .6-3c1.3 1.5 3.3 2.5 5.5 2.5v-2c-1.9 0-3.5-1-4.3-2.4l-1-1.6c-.4-.6-1-1-1.7-1-.3 0-.5.1-.8.1l-5.2 2.2v4.7h2v-3.4l1.8-.7-1.6 8.1-4.9-1-.4 2 7 1.4z"></path></svg>
            - div.tx  @(112,561.5) 167x20
                flex-grow:1
              - p.ttl "Corra (leve) 5 min"  @(112,561.5) 167x20
                  font-size:14px; font-weight:600; line-height:20px
            - span.bd "5 min"  @(291,561.5) 46x20
                flex-shrink:0; padding:2px 8px; color:rgb(163, 181, 101); background-color:rgba(163, 181, 101, 0.14); border-radius:8px; font-size:11px; font-weight:700; line-height:16px; letter-spacing:0.13px
          - div.step.walk  @(44,613.5) 305x68
              display:flex; align-items:center; flex-shrink:0; gap:12px; padding:12px; background-color:rgb(22, 25, 17); border-radius:16px; box-shadow:rgba(236, 232, 218, 0.18) 0px 0px 0px 1px inset
            - div.ic  @(56,625.5) 44x44
                display:grid; align-items:center; flex-shrink:0; color:rgb(143, 147, 132); background-color:rgb(22, 25, 17); border-radius:22px; box-shadow:rgba(236, 232, 218, 0.18) 0px 0px 0px 1px inset; grid-template-columns:44px
              - svg  @(67,636.5) 22x22
                  overflow:hidden
                  svg: <svg data-id="modal.long.step.7.icon.glyph" data-icon="material:DirectionsWalk" aria-hidden="true" viewBox="0 0 24 24" width="22" height="22"><path fill="currentColor" d="M13.5 5.5c1.1 0 2-.9 2-2s-.9-2-2-2-2 .9-2 2 .9 2 2 2zM9.8 8.9L7 23h2.1l1.8-8 2.1 2v6h2v-7.5l-2.1-2 .6-3C14.8 12 16.8 13 19 13v-2c-1.9 0-3.5-1-4.3-2.4l-1-1.6c-.4-.6-1-1-1.7-1-.3 0-.5.1-.8.1L6 8.3V13h2V9.6l1.8-.7"></path></svg>
            - div.tx  @(112,637.5) 169.1x20
                flex-grow:1
              - p.ttl "Caminhe (leve) 1 min"  @(112,637.5) 169.1x20
                  font-size:14px; font-weight:600; line-height:20px
            - span.bd "1 min"  @(293.1,637.5) 43.9x20
                flex-shrink:0; padding:2px 8px; color:rgb(143, 147, 132); background-color:rgb(29, 33, 22); border-radius:8px; font-size:11px; font-weight:700; line-height:16px; letter-spacing:0.13px
          - div.step.run  @(44,689.5) 305x68
              display:flex; align-items:center; flex-shrink:0; gap:12px; padding:12px; background-color:rgb(22, 25, 17); border-radius:16px; box-shadow:rgba(236, 232, 218, 0.18) 0px 0px 0px 1px inset
            - div.ic  @(56,701.5) 44x44
                display:grid; align-items:center; flex-shrink:0; color:rgb(163, 181, 101); background-color:rgba(163, 181, 101, 0.14); border-radius:22px; grid-template-columns:44px
              - svg  @(67,712.5) 22x22
                  overflow:hidden
                  svg: <svg data-id="modal.long.step.8.icon.glyph" data-icon="material:DirectionsRun" aria-hidden="true" viewBox="0 0 24 24" width="22" height="22"><path fill="currentColor" d="M13.49 5.48c1.1 0 2-.9 2-2s-.9-2-2-2-2 .9-2 2 .9 2 2 2zm-3.6 13.9l1-4.4 2.1 2v6h2v-7.5l-2.1-2 .6-3c1.3 1.5 3.3 2.5 5.5 2.5v-2c-1.9 0-3.5-1-4.3-2.4l-1-1.6c-.4-.6-1-1-1.7-1-.3 0-.5.1-.8.1l-5.2 2.2v4.7h2v-3.4l1.8-.7-1.6 8.1-4.9-1-.4 2 7 1.4z"></path></svg>
            - div.tx  @(112,713.5) 167x20
                flex-grow:1
              - p.ttl "Corra (leve) 5 min"  @(112,713.5) 167x20
                  font-size:14px; font-weight:600; line-height:20px
            - span.bd "5 min"  @(291,713.5) 46x20
                flex-shrink:0; padding:2px 8px; color:rgb(163, 181, 101); background-color:rgba(163, 181, 101, 0.14); border-radius:8px; font-size:11px; font-weight:700; line-height:16px; letter-spacing:0.13px
          - div.step.cool  @(44,765.5) 305x82
              display:flex; align-items:center; flex-shrink:0; gap:12px; padding:12px; background-color:rgb(22, 25, 17); border-radius:16px; box-shadow:rgba(236, 232, 218, 0.18) 0px 0px 0px 1px inset
            - div.ic  @(56,784.5) 44x44
                display:grid; align-items:center; flex-shrink:0; color:rgb(201, 162, 75); background-color:rgba(201, 162, 75, 0.14); border-radius:22px; grid-template-columns:44px
              - svg  @(67,795.5) 22x22
                  overflow:hidden
                  svg: <svg data-id="modal.long.step.9.icon.glyph" data-icon="material:SelfImprovement" aria-hidden="true" viewBox="0 0 24 24" width="22" height="22"><path fill="currentColor" d="M12 6c1.1 0 2-.9 2-2s-.9-2-2-2-2 .9-2 2 .9 2 2 2zm9 9v-2c-2.24 0-4.16-.96-5.6-2.68l-1.34-1.6c-.38-.46-.94-.72-1.54-.72h-1.04c-.6 0-1.16.26-1.54.72l-1.34 1.6C7.16 12.04 5.24 13 3 13v2c2.77 0 5.19-1.17 7-3.25V15l-3.88 1.55c-.67.27-1.12.92-1.12 1.64C5 19.18 5.82 20 6.81 20H9v-.5c0-1.38 1.12-2.5 2.5-2.5h3c.28 0 .5.22.5.5s-.22.5-.5.5h-3c-.83 0-1.5.67-1.5 1.5v.5h7.19c.99 0 1.81-.82 1.81-1.81 0-.72-.45-1.37-1.12-1.64L14 15v-3.25c1.81 2.08 4.23 3.25 7 3.25z"></path></svg>
            - div.tx  @(112,777.5) 167x58
                flex-grow:1
              - p.ttl "Desaquecimento"  @(112,777.5) 167x20
                  font-size:14px; font-weight:600; line-height:20px
              - p.sub "Caminhada leve e respiração profunda"  @(112,799.5) 167x36
                  margin:2px 0px 0px; color:rgb(143, 147, 132); font-size:12.5px; line-height:18px
            - span.bd "5 min"  @(291,796.5) 46x20
                flex-shrink:0; padding:2px 8px; color:rgb(201, 162, 75); background-color:rgba(201, 162, 75, 0.14); border-radius:8px; font-size:11px; font-weight:700; line-height:16px; letter-spacing:0.13px
        - div.fade  @(44,611.5) 305x28
            position:absolute; background-image:linear-gradient(rgba(29, 33, 22, 0), rgb(29, 33, 22))
      - div.actions  @(44,659.5) 305x54
          display:grid; flex-shrink:0; gap:12px; margin:20px 0px 0px; grid-template-columns:146.5px 146.5px
        - button.btn.sec "Pular"  @(44,659.5) 146.5x54
            display:flex; position:relative; justify-content:center; align-items:center; padding:0px 24px; color:rgb(163, 181, 101); border-radius:27px; box-shadow:rgb(163, 181, 101) 0px 0px 0px 2px inset; font-weight:600; line-height:22px; text-align:center; transition:transform 0.1s cubic-bezier(0.4, 0, 0.2, 1)
        - button.btn.pri "Concluir"  @(202.5,659.5) 146.5x54
            display:flex; position:relative; justify-content:center; align-items:center; padding:0px 24px; color:rgb(14, 19, 6); background-color:rgb(163, 181, 101); border-radius:27px; font-weight:600; line-height:22px; text-align:center; transition:transform 0.1s cubic-bezier(0.4, 0, 0.2, 1)
      - div.actions-done  [display:none]
      - button.btn.txt "Fechar"  @(44,717.5) 305x54
          display:flex; position:relative; justify-content:center; align-items:center; padding:0px 24px; margin:4px 0px 0px; color:rgb(163, 181, 101); border-radius:27px; font-weight:600; line-height:22px; text-align:center; transition:transform 0.1s cubic-bezier(0.4, 0, 0.2, 1)
