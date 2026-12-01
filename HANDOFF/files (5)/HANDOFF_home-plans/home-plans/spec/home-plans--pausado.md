# Layout spec (dp = CSS px)

Screen: 393 x 851 dp

## Design tokens (:root)
- `--bg`: #0A0A0A
- `--surface`: #1A1A1A
- `--border`: #2C2C2C
- `--cream`: #EDE3CF
- `--on-card`: #F6F0E0
- `--muted`: #A8A294
- `--green`: #A5B867
- `--gold`: #CBA650
- `--red`: #D22B2B
- `--status-bar`: 28px
- `--pad`: 14px
- `--gap`: 14px
- `--radius-card`: 16px
- `--card-h`: 80px
- `--font`: 'Barlow Semi Condensed','Barlow Condensed','Liberation Sans Narrow','Arial Narrow',sans-serif

## Fonts used  (loaded=false means the browser fell back — install the real font files in the native app!)
- Barlow Semi Condensed  loaded=False

## Media queries (responsive rules to port)
- `@media (max-width: 480px)`
- `@media (prefers-reduced-motion: reduce)`

## Animations / transitions running or defined
- **seg0** on `span.hero-progress__fill`: 20000ms, delay 0ms, iterations infinite, easing `linear`, direction normal
    - keyframe {"offset": 0, "easing": "linear", "transform": "scaleX(0)"}
    - keyframe {"offset": 0.2, "easing": "linear", "transform": "scaleX(1)"}
    - keyframe {"offset": 0.9990000000000001, "easing": "linear", "transform": "scaleX(1)"}
    - keyframe {"offset": 1, "easing": "linear", "transform": "scaleX(0)"}
- **seg1** on `span.hero-progress__fill`: 20000ms, delay 0ms, iterations infinite, easing `linear`, direction normal
    - keyframe {"offset": 0, "easing": "linear", "transform": "scaleX(0)"}
    - keyframe {"offset": 0.2, "easing": "linear", "transform": "scaleX(0)"}
    - keyframe {"offset": 0.4, "easing": "linear", "transform": "scaleX(1)"}
    - keyframe {"offset": 0.9990000000000001, "easing": "linear", "transform": "scaleX(1)"}
    - keyframe {"offset": 1, "easing": "linear", "transform": "scaleX(0)"}
- **seg2** on `span.hero-progress__fill`: 20000ms, delay 0ms, iterations infinite, easing `linear`, direction normal
    - keyframe {"offset": 0, "easing": "linear", "transform": "scaleX(0)"}
    - keyframe {"offset": 0.4, "easing": "linear", "transform": "scaleX(0)"}
    - keyframe {"offset": 0.6, "easing": "linear", "transform": "scaleX(1)"}
    - keyframe {"offset": 0.9990000000000001, "easing": "linear", "transform": "scaleX(1)"}
    - keyframe {"offset": 1, "easing": "linear", "transform": "scaleX(0)"}
- **seg3** on `span.hero-progress__fill`: 20000ms, delay 0ms, iterations infinite, easing `linear`, direction normal
    - keyframe {"offset": 0, "easing": "linear", "transform": "scaleX(0)"}
    - keyframe {"offset": 0.6, "easing": "linear", "transform": "scaleX(0)"}
    - keyframe {"offset": 0.8, "easing": "linear", "transform": "scaleX(1)"}
    - keyframe {"offset": 0.9990000000000001, "easing": "linear", "transform": "scaleX(1)"}
    - keyframe {"offset": 1, "easing": "linear", "transform": "scaleX(0)"}
- **seg4** on `span.hero-progress__fill`: 20000ms, delay 0ms, iterations infinite, easing `linear`, direction normal
    - keyframe {"offset": 0, "easing": "linear", "transform": "scaleX(0)"}
    - keyframe {"offset": 0.8, "easing": "linear", "transform": "scaleX(0)"}
    - keyframe {"offset": 1, "easing": "linear", "transform": "scaleX(1)"}
- **scene** on `div.scene.scene--free`: 20000ms, delay 0ms, iterations infinite, easing `linear`, direction normal
    - keyframe {"offset": 0, "easing": "linear", "opacity": "0"}
    - keyframe {"offset": 0.016, "easing": "linear", "opacity": "1"}
    - keyframe {"offset": 0.184, "easing": "linear", "opacity": "1"}
    - keyframe {"offset": 0.2, "easing": "linear", "opacity": "0"}
    - keyframe {"offset": 1, "easing": "linear", "opacity": "0"}
- **countkm** on `div.num.num--xl.a.a-km`: 20000ms, delay 0ms, iterations infinite, easing `linear`, direction normal
    - keyframe {"offset": 0, "easing": "cubic-bezier(0.4, 0, 0.2, 1)"}
    - keyframe {"offset": 0.15, "easing": "cubic-bezier(0.4, 0, 0.2, 1)"}
    - keyframe {"offset": 0.19899999999999998, "easing": "cubic-bezier(0.4, 0, 0.2, 1)"}
    - keyframe {"offset": 0.19949999999999998, "easing": "cubic-bezier(0.4, 0, 0.2, 1)"}
    - keyframe {"offset": 1, "easing": "cubic-bezier(0.4, 0, 0.2, 1)"}
- **draw** on `path.route.a.a-draw`: 20000ms, delay 0ms, iterations infinite, easing `linear`, direction normal
    - keyframe {"offset": 0, "easing": "cubic-bezier(0.4, 0, 0.2, 1)", "strokeDashoffset": "1px"}
    - keyframe {"offset": 0.15, "easing": "cubic-bezier(0.4, 0, 0.2, 1)", "strokeDashoffset": "0px"}
    - keyframe {"offset": 0.19899999999999998, "easing": "cubic-bezier(0.4, 0, 0.2, 1)", "strokeDashoffset": "0px"}
    - keyframe {"offset": 0.19949999999999998, "easing": "cubic-bezier(0.4, 0, 0.2, 1)", "strokeDashoffset": "1px"}
    - keyframe {"offset": 1, "easing": "cubic-bezier(0.4, 0, 0.2, 1)", "strokeDashoffset": "1px"}
- **run** on `div.runner.a.a-run`: 20000ms, delay 0ms, iterations infinite, easing `linear`, direction normal
    - keyframe {"offset": 0, "easing": "cubic-bezier(0.4, 0, 0.2, 1)", "offsetDistance": "0%"}
    - keyframe {"offset": 0.15, "easing": "cubic-bezier(0.4, 0, 0.2, 1)", "offsetDistance": "100%"}
    - keyframe {"offset": 0.19899999999999998, "easing": "cubic-bezier(0.4, 0, 0.2, 1)", "offsetDistance": "100%"}
    - keyframe {"offset": 0.19949999999999998, "easing": "cubic-bezier(0.4, 0, 0.2, 1)", "offsetDistance": "0%"}
    - keyframe {"offset": 1, "easing": "cubic-bezier(0.4, 0, 0.2, 1)", "offsetDistance": "0%"}
- **scene** on `div.scene.scene--plans`: 20000ms, delay 4000ms, iterations infinite, easing `linear`, direction normal
    - keyframe {"offset": 0, "easing": "linear", "opacity": "0"}
    - keyframe {"offset": 0.016, "easing": "linear", "opacity": "1"}
    - keyframe {"offset": 0.184, "easing": "linear", "opacity": "1"}
    - keyframe {"offset": 0.2, "easing": "linear", "opacity": "0"}
    - keyframe {"offset": 1, "easing": "linear", "opacity": "0"}
- **rise** on `div.row.plan-row.a.a-rise`: 20000ms, delay 4000ms, iterations infinite, easing `linear`, direction normal
    - keyframe {"offset": 0, "easing": "cubic-bezier(0.2, 0.7, 0.2, 1)", "transform": "translateY(14px)", "opacity": "0"}
    - keyframe {"offset": 0.03, "easing": "cubic-bezier(0.2, 0.7, 0.2, 1)", "transform": "translateY(0px)", "opacity": "1"}
    - keyframe {"offset": 0.19899999999999998, "easing": "cubic-bezier(0.2, 0.7, 0.2, 1)", "transform": "translateY(0px)", "opacity": "1"}
    - keyframe {"offset": 0.19949999999999998, "easing": "cubic-bezier(0.2, 0.7, 0.2, 1)", "transform": "translateY(14px)", "opacity": "0"}
    - keyframe {"offset": 1, "easing": "cubic-bezier(0.2, 0.7, 0.2, 1)", "transform": "translateY(14px)", "opacity": "0"}
- **growx** on `span.plan-row__fill.a.a-growx`: 20000ms, delay 4500ms, iterations infinite, easing `linear`, direction normal
    - keyframe {"offset": 0, "easing": "cubic-bezier(0.2, 0.7, 0.2, 1)", "transform": "scaleX(0)"}
    - keyframe {"offset": 0.06, "easing": "cubic-bezier(0.2, 0.7, 0.2, 1)", "transform": "scaleX(0.35)"}
    - keyframe {"offset": 0.19899999999999998, "easing": "cubic-bezier(0.2, 0.7, 0.2, 1)", "transform": "scaleX(0.35)"}
    - keyframe {"offset": 0.19949999999999998, "easing": "cubic-bezier(0.2, 0.7, 0.2, 1)", "transform": "scaleX(0)"}
    - keyframe {"offset": 1, "easing": "cubic-bezier(0.2, 0.7, 0.2, 1)", "transform": "scaleX(0)"}
- **rise** on `div.row.plan-row.a.a-rise`: 20000ms, delay 4200ms, iterations infinite, easing `linear`, direction normal
    - keyframe {"offset": 0, "easing": "cubic-bezier(0.2, 0.7, 0.2, 1)", "transform": "translateY(14px)", "opacity": "0"}
    - keyframe {"offset": 0.03, "easing": "cubic-bezier(0.2, 0.7, 0.2, 1)", "transform": "translateY(0px)", "opacity": "1"}
    - keyframe {"offset": 0.19899999999999998, "easing": "cubic-bezier(0.2, 0.7, 0.2, 1)", "transform": "translateY(0px)", "opacity": "1"}
    - keyframe {"offset": 0.19949999999999998, "easing": "cubic-bezier(0.2, 0.7, 0.2, 1)", "transform": "translateY(14px)", "opacity": "0"}
    - keyframe {"offset": 1, "easing": "cubic-bezier(0.2, 0.7, 0.2, 1)", "transform": "translateY(14px)", "opacity": "0"}
- **growx** on `span.plan-row__fill.a.a-growx`: 20000ms, delay 4750ms, iterations infinite, easing `linear`, direction normal
    - keyframe {"offset": 0, "easing": "cubic-bezier(0.2, 0.7, 0.2, 1)", "transform": "scaleX(0)"}
    - keyframe {"offset": 0.06, "easing": "cubic-bezier(0.2, 0.7, 0.2, 1)", "transform": "scaleX(0.55)"}
    - keyframe {"offset": 0.19899999999999998, "easing": "cubic-bezier(0.2, 0.7, 0.2, 1)", "transform": "scaleX(0.55)"}
    - keyframe {"offset": 0.19949999999999998, "easing": "cubic-bezier(0.2, 0.7, 0.2, 1)", "transform": "scaleX(0)"}
    - keyframe {"offset": 1, "easing": "cubic-bezier(0.2, 0.7, 0.2, 1)", "transform": "scaleX(0)"}
- **rise** on `div.row.plan-row.a.a-rise`: 20000ms, delay 4400ms, iterations infinite, easing `linear`, direction normal
    - keyframe {"offset": 0, "easing": "cubic-bezier(0.2, 0.7, 0.2, 1)", "transform": "translateY(14px)", "opacity": "0"}
    - keyframe {"offset": 0.03, "easing": "cubic-bezier(0.2, 0.7, 0.2, 1)", "transform": "translateY(0px)", "opacity": "1"}
    - keyframe {"offset": 0.19899999999999998, "easing": "cubic-bezier(0.2, 0.7, 0.2, 1)", "transform": "translateY(0px)", "opacity": "1"}
    - keyframe {"offset": 0.19949999999999998, "easing": "cubic-bezier(0.2, 0.7, 0.2, 1)", "transform": "translateY(14px)", "opacity": "0"}
    - keyframe {"offset": 1, "easing": "cubic-bezier(0.2, 0.7, 0.2, 1)", "transform": "translateY(14px)", "opacity": "0"}
- **growx** on `span.plan-row__fill.a.a-growx`: 20000ms, delay 5000ms, iterations infinite, easing `linear`, direction normal
    - keyframe {"offset": 0, "easing": "cubic-bezier(0.2, 0.7, 0.2, 1)", "transform": "scaleX(0)"}
    - keyframe {"offset": 0.06, "easing": "cubic-bezier(0.2, 0.7, 0.2, 1)", "transform": "scaleX(0.12)"}
    - keyframe {"offset": 0.19899999999999998, "easing": "cubic-bezier(0.2, 0.7, 0.2, 1)", "transform": "scaleX(0.12)"}
    - keyframe {"offset": 0.19949999999999998, "easing": "cubic-bezier(0.2, 0.7, 0.2, 1)", "transform": "scaleX(0)"}
    - keyframe {"offset": 1, "easing": "cubic-bezier(0.2, 0.7, 0.2, 1)", "transform": "scaleX(0)"}
- **scene** on `div.scene.scene--online`: 20000ms, delay 8000ms, iterations infinite, easing `linear`, direction normal
    - keyframe {"offset": 0, "easing": "linear", "opacity": "0"}
    - keyframe {"offset": 0.016, "easing": "linear", "opacity": "1"}
    - keyframe {"offset": 0.184, "easing": "linear", "opacity": "1"}
    - keyframe {"offset": 0.2, "easing": "linear", "opacity": "0"}
    - keyframe {"offset": 1, "easing": "linear", "opacity": "0"}
- **countsec** on `span.a.a-sec`: 20000ms, delay 8000ms, iterations infinite, easing `linear`, direction normal
    - keyframe {"offset": 0, "easing": "linear"}
    - keyframe {"offset": 0.19899999999999998, "easing": "linear"}
    - keyframe {"offset": 0.19949999999999998, "easing": "linear"}
    - keyframe {"offset": 1, "easing": "linear"}
- **rise** on `div.row.mis-row.mis-row--me.a.a-rise`: 20000ms, delay 8600ms, iterations infinite, easing `linear`, direction normal
    - keyframe {"offset": 0, "easing": "cubic-bezier(0.2, 0.7, 0.2, 1)", "transform": "translateY(14px)", "opacity": "0"}
    - keyframe {"offset": 0.03, "easing": "cubic-bezier(0.2, 0.7, 0.2, 1)", "transform": "translateY(0px)", "opacity": "1"}
    - keyframe {"offset": 0.19899999999999998, "easing": "cubic-bezier(0.2, 0.7, 0.2, 1)", "transform": "translateY(0px)", "opacity": "1"}
    - keyframe {"offset": 0.19949999999999998, "easing": "cubic-bezier(0.2, 0.7, 0.2, 1)", "transform": "translateY(14px)", "opacity": "0"}
    - keyframe {"offset": 1, "easing": "cubic-bezier(0.2, 0.7, 0.2, 1)", "transform": "translateY(14px)", "opacity": "0"}
- **rise** on `div.row.mis-row.a.a-rise`: 20000ms, delay 8850ms, iterations infinite, easing `linear`, direction normal
    - keyframe {"offset": 0, "easing": "cubic-bezier(0.2, 0.7, 0.2, 1)", "transform": "translateY(14px)", "opacity": "0"}
    - keyframe {"offset": 0.03, "easing": "cubic-bezier(0.2, 0.7, 0.2, 1)", "transform": "translateY(0px)", "opacity": "1"}
    - keyframe {"offset": 0.19899999999999998, "easing": "cubic-bezier(0.2, 0.7, 0.2, 1)", "transform": "translateY(0px)", "opacity": "1"}
    - keyframe {"offset": 0.19949999999999998, "easing": "cubic-bezier(0.2, 0.7, 0.2, 1)", "transform": "translateY(14px)", "opacity": "0"}
    - keyframe {"offset": 1, "easing": "cubic-bezier(0.2, 0.7, 0.2, 1)", "transform": "translateY(14px)", "opacity": "0"}
- **rise** on `div.row.mis-row.a.a-rise`: 20000ms, delay 9100ms, iterations infinite, easing `linear`, direction normal
    - keyframe {"offset": 0, "easing": "cubic-bezier(0.2, 0.7, 0.2, 1)", "transform": "translateY(14px)", "opacity": "0"}
    - keyframe {"offset": 0.03, "easing": "cubic-bezier(0.2, 0.7, 0.2, 1)", "transform": "translateY(0px)", "opacity": "1"}
    - keyframe {"offset": 0.19899999999999998, "easing": "cubic-bezier(0.2, 0.7, 0.2, 1)", "transform": "translateY(0px)", "opacity": "1"}
    - keyframe {"offset": 0.19949999999999998, "easing": "cubic-bezier(0.2, 0.7, 0.2, 1)", "transform": "translateY(14px)", "opacity": "0"}
    - keyframe {"offset": 1, "easing": "cubic-bezier(0.2, 0.7, 0.2, 1)", "transform": "translateY(14px)", "opacity": "0"}
- **scene** on `div.scene.scene--rank`: 20000ms, delay 12000ms, iterations infinite, easing `linear`, direction normal
    - keyframe {"offset": 0, "easing": "linear", "opacity": "0"}
    - keyframe {"offset": 0.016, "easing": "linear", "opacity": "1"}
    - keyframe {"offset": 0.184, "easing": "linear", "opacity": "1"}
    - keyframe {"offset": 0.2, "easing": "linear", "opacity": "0"}
    - keyframe {"offset": 1, "easing": "linear", "opacity": "0"}
- **growx** on `span.liga-fill.a.a-growx`: 20000ms, delay 12300ms, iterations infinite, easing `linear`, direction normal
    - keyframe {"offset": 0, "easing": "cubic-bezier(0.2, 0.7, 0.2, 1)", "transform": "scaleX(0)"}
    - keyframe {"offset": 0.06, "easing": "cubic-bezier(0.2, 0.7, 0.2, 1)", "transform": "scaleX(0.78)"}
    - keyframe {"offset": 0.19899999999999998, "easing": "cubic-bezier(0.2, 0.7, 0.2, 1)", "transform": "scaleX(0.78)"}
    - keyframe {"offset": 0.19949999999999998, "easing": "cubic-bezier(0.2, 0.7, 0.2, 1)", "transform": "scaleX(0)"}
    - keyframe {"offset": 1, "easing": "cubic-bezier(0.2, 0.7, 0.2, 1)", "transform": "scaleX(0)"}
- **rise** on `div.row.rank-row.a.a-rise`: 20000ms, delay 12500ms, iterations infinite, easing `linear`, direction normal
    - keyframe {"offset": 0, "easing": "cubic-bezier(0.2, 0.7, 0.2, 1)", "transform": "translateY(14px)", "opacity": "0"}
    - keyframe {"offset": 0.03, "easing": "cubic-bezier(0.2, 0.7, 0.2, 1)", "transform": "translateY(0px)", "opacity": "1"}
    - keyframe {"offset": 0.19899999999999998, "easing": "cubic-bezier(0.2, 0.7, 0.2, 1)", "transform": "translateY(0px)", "opacity": "1"}
    - keyframe {"offset": 0.19949999999999998, "easing": "cubic-bezier(0.2, 0.7, 0.2, 1)", "transform": "translateY(14px)", "opacity": "0"}
    - keyframe {"offset": 1, "easing": "cubic-bezier(0.2, 0.7, 0.2, 1)", "transform": "translateY(14px)", "opacity": "0"}
- **rise** on `div.row.rank-row.a.a-rise`: 20000ms, delay 12700ms, iterations infinite, easing `linear`, direction normal
    - keyframe {"offset": 0, "easing": "cubic-bezier(0.2, 0.7, 0.2, 1)", "transform": "translateY(14px)", "opacity": "0"}
    - keyframe {"offset": 0.03, "easing": "cubic-bezier(0.2, 0.7, 0.2, 1)", "transform": "translateY(0px)", "opacity": "1"}
    - keyframe {"offset": 0.19899999999999998, "easing": "cubic-bezier(0.2, 0.7, 0.2, 1)", "transform": "translateY(0px)", "opacity": "1"}
    - keyframe {"offset": 0.19949999999999998, "easing": "cubic-bezier(0.2, 0.7, 0.2, 1)", "transform": "translateY(14px)", "opacity": "0"}
    - keyframe {"offset": 1, "easing": "cubic-bezier(0.2, 0.7, 0.2, 1)", "transform": "translateY(14px)", "opacity": "0"}
- **rise** on `div.row.rank-row.a.a-rise`: 20000ms, delay 12900ms, iterations infinite, easing `linear`, direction normal
    - keyframe {"offset": 0, "easing": "cubic-bezier(0.2, 0.7, 0.2, 1)", "transform": "translateY(14px)", "opacity": "0"}
    - keyframe {"offset": 0.03, "easing": "cubic-bezier(0.2, 0.7, 0.2, 1)", "transform": "translateY(0px)", "opacity": "1"}
    - keyframe {"offset": 0.19899999999999998, "easing": "cubic-bezier(0.2, 0.7, 0.2, 1)", "transform": "translateY(0px)", "opacity": "1"}
    - keyframe {"offset": 0.19949999999999998, "easing": "cubic-bezier(0.2, 0.7, 0.2, 1)", "transform": "translateY(14px)", "opacity": "0"}
    - keyframe {"offset": 1, "easing": "cubic-bezier(0.2, 0.7, 0.2, 1)", "transform": "translateY(14px)", "opacity": "0"}
- **rise** on `div.row.rank-row.rank-row--me.a.a-rise`: 20000ms, delay 13100ms, iterations infinite, easing `linear`, direction normal
    - keyframe {"offset": 0, "easing": "cubic-bezier(0.2, 0.7, 0.2, 1)", "transform": "translateY(14px)", "opacity": "0"}
    - keyframe {"offset": 0.03, "easing": "cubic-bezier(0.2, 0.7, 0.2, 1)", "transform": "translateY(0px)", "opacity": "1"}
    - keyframe {"offset": 0.19899999999999998, "easing": "cubic-bezier(0.2, 0.7, 0.2, 1)", "transform": "translateY(0px)", "opacity": "1"}
    - keyframe {"offset": 0.19949999999999998, "easing": "cubic-bezier(0.2, 0.7, 0.2, 1)", "transform": "translateY(14px)", "opacity": "0"}
    - keyframe {"offset": 1, "easing": "cubic-bezier(0.2, 0.7, 0.2, 1)", "transform": "translateY(14px)", "opacity": "0"}
- **scene** on `div.scene.scene--ach`: 20000ms, delay 16000ms, iterations infinite, easing `linear`, direction normal
    - keyframe {"offset": 0, "easing": "linear", "opacity": "0"}
    - keyframe {"offset": 0.016, "easing": "linear", "opacity": "1"}
    - keyframe {"offset": 0.184, "easing": "linear", "opacity": "1"}
    - keyframe {"offset": 0.2, "easing": "linear", "opacity": "0"}
    - keyframe {"offset": 1, "easing": "linear", "opacity": "0"}
- **pop** on `div.medal.a.a-pop`: 20000ms, delay 16000ms, iterations infinite, easing `linear`, direction normal
    - keyframe {"offset": 0, "easing": "cubic-bezier(0.2, 0.7, 0.2, 1)", "transform": "scale(0.6)", "opacity": "0"}
    - keyframe {"offset": 0.025, "easing": "cubic-bezier(0.2, 0.7, 0.2, 1)", "transform": "scale(1)", "opacity": "1"}
    - keyframe {"offset": 0.19899999999999998, "easing": "cubic-bezier(0.2, 0.7, 0.2, 1)", "transform": "scale(1)", "opacity": "1"}
    - keyframe {"offset": 0.19949999999999998, "easing": "cubic-bezier(0.2, 0.7, 0.2, 1)", "transform": "scale(0.6)", "opacity": "0"}
    - keyframe {"offset": 1, "easing": "cubic-bezier(0.2, 0.7, 0.2, 1)", "transform": "scale(0.6)", "opacity": "0"}
- **rise** on `div.pod-title.a.a-rise`: 20000ms, delay 16300ms, iterations infinite, easing `linear`, direction normal
    - keyframe {"offset": 0, "easing": "cubic-bezier(0.2, 0.7, 0.2, 1)", "transform": "translateY(14px)", "opacity": "0"}
    - keyframe {"offset": 0.03, "easing": "cubic-bezier(0.2, 0.7, 0.2, 1)", "transform": "translateY(0px)", "opacity": "1"}
    - keyframe {"offset": 0.19899999999999998, "easing": "cubic-bezier(0.2, 0.7, 0.2, 1)", "transform": "translateY(0px)", "opacity": "1"}
    - keyframe {"offset": 0.19949999999999998, "easing": "cubic-bezier(0.2, 0.7, 0.2, 1)", "transform": "translateY(14px)", "opacity": "0"}
    - keyframe {"offset": 1, "easing": "cubic-bezier(0.2, 0.7, 0.2, 1)", "transform": "translateY(14px)", "opacity": "0"}
- **rise** on `div.pod-sub.lbl.a.a-rise`: 20000ms, delay 16400ms, iterations infinite, easing `linear`, direction normal
    - keyframe {"offset": 0, "easing": "cubic-bezier(0.2, 0.7, 0.2, 1)", "transform": "translateY(14px)", "opacity": "0"}
    - keyframe {"offset": 0.03, "easing": "cubic-bezier(0.2, 0.7, 0.2, 1)", "transform": "translateY(0px)", "opacity": "1"}
    - keyframe {"offset": 0.19899999999999998, "easing": "cubic-bezier(0.2, 0.7, 0.2, 1)", "transform": "translateY(0px)", "opacity": "1"}
    - keyframe {"offset": 0.19949999999999998, "easing": "cubic-bezier(0.2, 0.7, 0.2, 1)", "transform": "translateY(14px)", "opacity": "0"}
    - keyframe {"offset": 1, "easing": "cubic-bezier(0.2, 0.7, 0.2, 1)", "transform": "translateY(14px)", "opacity": "0"}
- **rise** on `div.row.ach-row.a.a-rise`: 20000ms, delay 16700ms, iterations infinite, easing `linear`, direction normal
    - keyframe {"offset": 0, "easing": "cubic-bezier(0.2, 0.7, 0.2, 1)", "transform": "translateY(14px)", "opacity": "0"}
    - keyframe {"offset": 0.03, "easing": "cubic-bezier(0.2, 0.7, 0.2, 1)", "transform": "translateY(0px)", "opacity": "1"}
    - keyframe {"offset": 0.19899999999999998, "easing": "cubic-bezier(0.2, 0.7, 0.2, 1)", "transform": "translateY(0px)", "opacity": "1"}
    - keyframe {"offset": 0.19949999999999998, "easing": "cubic-bezier(0.2, 0.7, 0.2, 1)", "transform": "translateY(14px)", "opacity": "0"}
    - keyframe {"offset": 1, "easing": "cubic-bezier(0.2, 0.7, 0.2, 1)", "transform": "translateY(14px)", "opacity": "0"}
- **rise** on `div.row.ach-row.a.a-rise`: 20000ms, delay 17000ms, iterations infinite, easing `linear`, direction normal
    - keyframe {"offset": 0, "easing": "cubic-bezier(0.2, 0.7, 0.2, 1)", "transform": "translateY(14px)", "opacity": "0"}
    - keyframe {"offset": 0.03, "easing": "cubic-bezier(0.2, 0.7, 0.2, 1)", "transform": "translateY(0px)", "opacity": "1"}
    - keyframe {"offset": 0.19899999999999998, "easing": "cubic-bezier(0.2, 0.7, 0.2, 1)", "transform": "translateY(0px)", "opacity": "1"}
    - keyframe {"offset": 0.19949999999999998, "easing": "cubic-bezier(0.2, 0.7, 0.2, 1)", "transform": "translateY(14px)", "opacity": "0"}
    - keyframe {"offset": 1, "easing": "cubic-bezier(0.2, 0.7, 0.2, 1)", "transform": "translateY(14px)", "opacity": "0"}
- **rise** on `div.row.ach-row.a.a-rise`: 20000ms, delay 17300ms, iterations infinite, easing `linear`, direction normal
    - keyframe {"offset": 0, "easing": "cubic-bezier(0.2, 0.7, 0.2, 1)", "transform": "translateY(14px)", "opacity": "0"}
    - keyframe {"offset": 0.03, "easing": "cubic-bezier(0.2, 0.7, 0.2, 1)", "transform": "translateY(0px)", "opacity": "1"}
    - keyframe {"offset": 0.19899999999999998, "easing": "cubic-bezier(0.2, 0.7, 0.2, 1)", "transform": "translateY(0px)", "opacity": "1"}
    - keyframe {"offset": 0.19949999999999998, "easing": "cubic-bezier(0.2, 0.7, 0.2, 1)", "transform": "translateY(14px)", "opacity": "0"}
    - keyframe {"offset": 1, "easing": "cubic-bezier(0.2, 0.7, 0.2, 1)", "transform": "translateY(14px)", "opacity": "0"}
- **scene** on `div.caption.caption--free`: 20000ms, delay 0ms, iterations infinite, easing `linear`, direction normal
    - keyframe {"offset": 0, "easing": "linear", "opacity": "0"}
    - keyframe {"offset": 0.016, "easing": "linear", "opacity": "1"}
    - keyframe {"offset": 0.184, "easing": "linear", "opacity": "1"}
    - keyframe {"offset": 0.2, "easing": "linear", "opacity": "0"}
    - keyframe {"offset": 1, "easing": "linear", "opacity": "0"}
- **scene** on `div.caption.caption--plans`: 20000ms, delay 4000ms, iterations infinite, easing `linear`, direction normal
    - keyframe {"offset": 0, "easing": "linear", "opacity": "0"}
    - keyframe {"offset": 0.016, "easing": "linear", "opacity": "1"}
    - keyframe {"offset": 0.184, "easing": "linear", "opacity": "1"}
    - keyframe {"offset": 0.2, "easing": "linear", "opacity": "0"}
    - keyframe {"offset": 1, "easing": "linear", "opacity": "0"}
- **scene** on `div.caption.caption--online`: 20000ms, delay 8000ms, iterations infinite, easing `linear`, direction normal
    - keyframe {"offset": 0, "easing": "linear", "opacity": "0"}
    - keyframe {"offset": 0.016, "easing": "linear", "opacity": "1"}
    - keyframe {"offset": 0.184, "easing": "linear", "opacity": "1"}
    - keyframe {"offset": 0.2, "easing": "linear", "opacity": "0"}
    - keyframe {"offset": 1, "easing": "linear", "opacity": "0"}
- **scene** on `div.caption.caption--rank`: 20000ms, delay 12000ms, iterations infinite, easing `linear`, direction normal
    - keyframe {"offset": 0, "easing": "linear", "opacity": "0"}
    - keyframe {"offset": 0.016, "easing": "linear", "opacity": "1"}
    - keyframe {"offset": 0.184, "easing": "linear", "opacity": "1"}
    - keyframe {"offset": 0.2, "easing": "linear", "opacity": "0"}
    - keyframe {"offset": 1, "easing": "linear", "opacity": "0"}
- **scene** on `div.caption.caption--ach`: 20000ms, delay 16000ms, iterations infinite, easing `linear`, direction normal
    - keyframe {"offset": 0, "easing": "linear", "opacity": "0"}
    - keyframe {"offset": 0.016, "easing": "linear", "opacity": "1"}
    - keyframe {"offset": 0.184, "easing": "linear", "opacity": "1"}
    - keyframe {"offset": 0.2, "easing": "linear", "opacity": "0"}
    - keyframe {"offset": 1, "easing": "linear", "opacity": "0"}

## Element tree (indent = nesting; x,y relative to screen)
- main.phone.is-paused  @(0,0) 393x851
    display:flex; position:relative; flex-direction:column; color:rgb(237, 227, 207); background-color:rgb(10, 10, 10); font-family:"Barlow Semi Condensed", "Barlow Condensed", "Liberation Sans Narrow", "Arial Narrow", sans-serif; overflow:hidden
  - section.hero-video aria="Vídeo de apresentação do app"  @(0,0) 393x492
      position:relative; flex-grow:1; background-color:rgb(17, 17, 17); overflow:hidden
    - div.hero-progress  @(14,0) 365x43
        display:flex; position:absolute; gap:6px; padding:40px 0px 0px; z-index:4
      - span.hero-progress__seg  @(14,40) 68.2x3
          flex-grow:1; background-color:rgba(255, 255, 255, 0.22); border-radius:2px; overflow:hidden
        - span.hero-progress__fill  @(14,40) 46.3x3
            background-color:rgb(237, 227, 207); transform:matrix(0.679166, 0, 0, 1, 0, 0); animation:20s linear infinite backwards paused seg0
      - span.hero-progress__seg  @(88.2,40) 68.2x3
          flex-grow:1; background-color:rgba(255, 255, 255, 0.22); border-radius:2px; overflow:hidden
        - span.hero-progress__fill  @(88.2,40) 0x3
            background-color:rgb(237, 227, 207); transform:matrix(0, 0, 0, 1, 0, 0); animation:20s linear infinite backwards paused seg1
      - span.hero-progress__seg  @(162.4,40) 68.2x3
          flex-grow:1; background-color:rgba(255, 255, 255, 0.22); border-radius:2px; overflow:hidden
        - span.hero-progress__fill  @(162.4,40) 0x3
            background-color:rgb(237, 227, 207); transform:matrix(0, 0, 0, 1, 0, 0); animation:20s linear infinite backwards paused seg2
      - span.hero-progress__seg  @(236.6,40) 68.2x3
          flex-grow:1; background-color:rgba(255, 255, 255, 0.22); border-radius:2px; overflow:hidden
        - span.hero-progress__fill  @(236.6,40) 0x3
            background-color:rgb(237, 227, 207); transform:matrix(0, 0, 0, 1, 0, 0); animation:20s linear infinite backwards paused seg3
      - span.hero-progress__seg  @(310.8,40) 68.2x3
          flex-grow:1; background-color:rgba(255, 255, 255, 0.22); border-radius:2px; overflow:hidden
        - span.hero-progress__fill  @(310.8,40) 0x3
            background-color:rgb(237, 227, 207); transform:matrix(0, 0, 0, 1, 0, 0); animation:20s linear infinite backwards paused seg4
    - div.scene.scene--free  @(0,56) 393x340
        position:absolute; z-index:1; animation:20s linear infinite backwards paused scene
      - div.free-stats  @(20,56) 259.5x118
          display:flex; position:absolute; align-items:flex-end; gap:28px
        - div  @(20,72) 164.3x102
          - div.lbl "Distância"  @(20,72) 164.3x20
              color:rgb(168, 162, 148); font-weight:500; line-height:20px
          - div.num.num--xl.a.a-km ","  @(20,92) 164.3x82
              font-size:84px; font-weight:600; line-height:82px; font-variant-numeric:tabular-nums; animation:20s cubic-bezier(0.4, 0, 0.2, 1) infinite backwards paused countkm
            - span.cnt-km  @(20,93) 38.3x79
              - span.cnt-km::before  size autoxauto (pseudo; inset auto)
                  content:counter(ck)
            - span.cnt-dec  @(77.5,93) 76.6x79
              - span.cnt-dec::before  size autoxauto (pseudo; inset auto)
                  content:counter(cd, decimal-leading-zero)
            - span.unit "km"  @(158.1,138) 26.3x22
                margin:0px 0px 0px 4px; color:rgb(168, 162, 148); font-size:24px; font-weight:500; line-height:28px
        - div.free-side  @(212.3,56) 67.1x118
            display:flex; flex-direction:column; gap:6px
          - div  @(212.3,56) 67.1x56
            - div.lbl "Ritmo"  @(212.3,56) 67.1x20
                color:rgb(168, 162, 148); font-weight:500; line-height:20px
            - div.num.num--md "5:18"  @(212.3,76) 67.1x36
                font-size:32px; font-weight:600; line-height:36px; font-variant-numeric:tabular-nums
          - div  @(212.3,118) 67.1x56
            - div.lbl "Tempo"  @(212.3,118) 67.1x20
                color:rgb(168, 162, 148); font-weight:500; line-height:20px
            - div.num.num--md "28:42"  @(212.3,138) 67.1x36
                font-size:32px; font-weight:600; line-height:36px; font-variant-numeric:tabular-nums
      - div.free-map  @(0,188) 393x190
          position:absolute
        - svg  @(0,188) 393x190
            position:absolute; overflow:hidden
            svg: <svg viewBox="0 0 393 190" aria-hidden="true"><path class="grid" d="M0 32H393M0 80H393M0 128H393M0 176H393M60 0V190M150 0V190M240 0V190M330 0V190"></path><path class="route a a-draw" style="--s:0" pathLength="1" d="M36 170C70 120 50 70 120 62S200 120 245 70S330 28 352 46"></path></svg>
        - div.runner.a.a-run  @(339.2,221.5) 22.4x22.4
            position:absolute; background-color:rgb(237, 227, 207); border-radius:8px; animation:20s cubic-bezier(0.4, 0, 0.2, 1) infinite backwards paused run
    - div.scene.scene--plans  @(0,56) 393x340
        position:absolute; opacity:0; z-index:1; animation:20s linear 4s infinite backwards paused scene
      - div.plan-rows  @(20,64) 353x264
          display:flex; position:absolute; flex-direction:column; gap:12px
        - div.row.plan-row.a.a-rise  @(20,78) 353x80
            position:relative; align-items:center; padding:12px 16px; background-color:rgb(26, 26, 26); border-radius:14px; opacity:0; transform:matrix(1, 0, 0, 1, 0, 14); animation:20s cubic-bezier(0.2, 0.7, 0.2, 1) 4s infinite backwards paused rise
          - div.plan-row__top  @(36,90) 321x29
              display:flex; justify-content:space-between
            - span.plan-row__label "Treino 2.5k"  @(36,90) 102.8x28
                font-size:24px; font-weight:600; line-height:28px
            - span.plan-row__km "2,5 km"  @(305.9,91) 51.1x28
                color:rgb(168, 162, 148); font-size:20px; font-weight:600; line-height:28px; font-variant-numeric:tabular-nums
          - div.plan-row__meta "Semana 2 de 6"  @(36,119) 321x18
              color:rgb(168, 162, 148); font-size:15px; font-weight:500; line-height:18px
          - span.plan-row__track  @(36,140) 321x6
              position:absolute; background-color:rgba(255, 255, 255, 0.1); border-radius:3px; overflow:hidden
            - span.plan-row__fill.a.a-growx  @(36,140) 0x6
                background-color:rgb(203, 166, 80); border-radius:3px; transform:matrix(0, 0, 0, 1, 0, 0); animation:20s cubic-bezier(0.2, 0.7, 0.2, 1) 4.5s infinite backwards paused growx
        - div.row.plan-row.a.a-rise  @(20,170) 353x80
            position:relative; align-items:center; padding:12px 16px; background-color:rgb(26, 26, 26); border-radius:14px; opacity:0; transform:matrix(1, 0, 0, 1, 0, 14); animation:20s cubic-bezier(0.2, 0.7, 0.2, 1) 4.2s infinite backwards paused rise
          - div.plan-row__top  @(36,182) 321x29
              display:flex; justify-content:space-between
            - span.plan-row__label "Treino 5k"  @(36,182) 86.4x28
                font-size:24px; font-weight:600; line-height:28px
            - span.plan-row__km "5 km"  @(319.6,183) 37.4x28
                color:rgb(168, 162, 148); font-size:20px; font-weight:600; line-height:28px; font-variant-numeric:tabular-nums
          - div.plan-row__meta "Semana 4 de 8"  @(36,211) 321x18
              color:rgb(168, 162, 148); font-size:15px; font-weight:500; line-height:18px
          - span.plan-row__track  @(36,232) 321x6
              position:absolute; background-color:rgba(255, 255, 255, 0.1); border-radius:3px; overflow:hidden
            - span.plan-row__fill.a.a-growx  @(36,232) 0x6
                background-color:rgb(210, 43, 43); border-radius:3px; transform:matrix(0, 0, 0, 1, 0, 0); animation:20s cubic-bezier(0.2, 0.7, 0.2, 1) 4.75s infinite backwards paused growx
        - div.row.plan-row.a.a-rise  @(20,262) 353x80
            position:relative; align-items:center; padding:12px 16px; background-color:rgb(26, 26, 26); border-radius:14px; opacity:0; transform:matrix(1, 0, 0, 1, 0, 14); animation:20s cubic-bezier(0.2, 0.7, 0.2, 1) 4.4s infinite backwards paused rise
          - div.plan-row__top  @(36,274) 321x29
              display:flex; justify-content:space-between
            - span.plan-row__label "Treino 10k"  @(36,274) 97.4x28
                font-size:24px; font-weight:600; line-height:28px
            - span.plan-row__km "10 km"  @(310.5,275) 46.5x28
                color:rgb(168, 162, 148); font-size:20px; font-weight:600; line-height:28px; font-variant-numeric:tabular-nums
          - div.plan-row__meta "Semana 1 de 12"  @(36,303) 321x18
              color:rgb(168, 162, 148); font-size:15px; font-weight:500; line-height:18px
          - span.plan-row__track  @(36,324) 321x6
              position:absolute; background-color:rgba(255, 255, 255, 0.1); border-radius:3px; overflow:hidden
            - span.plan-row__fill.a.a-growx  @(36,324) 0x6
                background-color:rgb(203, 166, 80); border-radius:3px; transform:matrix(0, 0, 0, 1, 0, 0); animation:20s cubic-bezier(0.2, 0.7, 0.2, 1) 5s infinite backwards paused growx
    - div.scene.scene--online  @(0,56) 393x340
        position:absolute; opacity:0; z-index:1; animation:20s linear 8s infinite backwards paused scene
      - div.mis-head  @(20,56) 353x28
          display:flex; position:absolute; justify-content:space-between
        - span.mis-title "Missão 5K das 13:00"  @(20,56) 192.5x28
            font-size:24px; font-weight:600; line-height:28px
        - span.lbl "3 na sala"  @(319.7,62) 53.3x20
            color:rgb(168, 162, 148); font-weight:500; line-height:20px
      - div.mis-count  @(20,96) 176.2x102
          position:absolute
        - div.lbl "Começa em"  @(20,96) 176.2x20
            color:rgb(168, 162, 148); font-weight:500; line-height:20px
        - div.num.num--xl "18:"  @(20,116) 176.2x82
            font-size:84px; font-weight:600; line-height:82px; font-variant-numeric:tabular-nums
          - span.a.a-sec  @(119.5,117) 76.6x79
              animation:20s linear 8s infinite backwards paused countsec
            - span.cnt-sec  @(119.5,117) 76.6x79
              - span.cnt-sec::before  size autoxauto (pseudo; inset auto)
                  content:counter(cs, decimal-leading-zero)
      - div.mis-rows  @(20,218) 353x172
          display:flex; position:absolute; flex-direction:column; gap:8px
        - div.row.mis-row.mis-row--me.a.a-rise  @(20,232) 353x52
            display:flex; align-items:center; gap:12px; padding:0px 14px; background-color:rgb(26, 26, 26); border:1px solid rgb(165, 184, 103); border-radius:14px; opacity:0; transform:matrix(1, 0, 0, 1, 0, 14); animation:20s cubic-bezier(0.2, 0.7, 0.2, 1) 8.6s infinite backwards paused rise
          - span.avatar "VC"  @(35,242) 32x32
              color:rgb(10, 10, 10); background-color:rgb(165, 184, 103); border-radius:16px; font-size:14px; font-weight:600; line-height:32px; text-align:center
          - span.mis-name "Você"  @(79,247) 222.5x22
              flex-grow:1; font-size:20px; font-weight:600
          - span.mis-state "Na sala"  @(313.5,249.5) 44.5x17
              color:rgb(165, 184, 103); font-weight:500
        - div.row.mis-row.a.a-rise  @(20,292) 353x52
            display:flex; align-items:center; gap:12px; padding:0px 14px; background-color:rgb(26, 26, 26); border-radius:14px; opacity:0; transform:matrix(1, 0, 0, 1, 0, 14); animation:20s cubic-bezier(0.2, 0.7, 0.2, 1) 8.85s infinite backwards paused rise
          - span.avatar "RM"  @(34,302) 32x32
              background-color:rgb(42, 42, 42); border-radius:16px; font-size:14px; font-weight:600; line-height:32px; text-align:center
          - span.mis-name "Rafael M."  @(78,307) 224.5x22
              flex-grow:1; font-size:20px; font-weight:600
          - span.mis-state "Na sala"  @(314.5,309.5) 44.5x17
              color:rgb(165, 184, 103); font-weight:500
        - div.row.mis-row.a.a-rise  @(20,352) 353x52
            display:flex; align-items:center; gap:12px; padding:0px 14px; background-color:rgb(26, 26, 26); border-radius:14px; opacity:0; transform:matrix(1, 0, 0, 1, 0, 14); animation:20s cubic-bezier(0.2, 0.7, 0.2, 1) 9.1s infinite backwards paused rise
          - span.avatar "CS"  @(34,362) 32x32
              background-color:rgb(42, 42, 42); border-radius:16px; font-size:14px; font-weight:600; line-height:32px; text-align:center
          - span.mis-name "Camila S."  @(78,367) 224.5x22
              flex-grow:1; font-size:20px; font-weight:600
          - span.mis-state "Na sala"  @(314.5,369.5) 44.5x17
              color:rgb(165, 184, 103); font-weight:500
    - div.scene.scene--rank  @(0,56) 393x340
        position:absolute; opacity:0; z-index:1; animation:20s linear 12s infinite backwards paused scene
      - div.liga-title "Liga Ouro II"  @(20,56) 155x38
          position:absolute; font-size:34px; font-weight:600; line-height:38px
      - div.liga-sub.lbl "Faltam 58 pontos para subir de divisão"  @(20,98) 226.1x20
          position:absolute; color:rgb(168, 162, 148); font-weight:500; line-height:20px
      - span.liga-track  @(20,132) 353x8
          position:absolute; background-color:rgba(255, 255, 255, 0.1); border-radius:4px; overflow:hidden
        - span.liga-fill.a.a-growx  @(20,132) 0x8
            background-color:rgb(203, 166, 80); border-radius:4px; transform:matrix(0, 0, 0, 1, 0, 0); animation:20s cubic-bezier(0.2, 0.7, 0.2, 1) 12.3s infinite backwards paused growx
      - div.rank-rows  @(20,162) 353x232
          display:flex; position:absolute; flex-direction:column; gap:8px
        - div.row.rank-row.a.a-rise  @(20,176) 353x52
            display:flex; align-items:center; gap:14px; padding:0px 14px; background-color:rgb(26, 26, 26); border:1px solid rgb(44, 44, 44); border-radius:14px; opacity:0; transform:matrix(1, 0, 0, 1, 0, 14); animation:20s cubic-bezier(0.2, 0.7, 0.2, 1) 12.5s infinite backwards paused rise
          - span.rank-pos "1"  @(35,190) 20x24
              color:rgb(168, 162, 148); font-size:22px; font-weight:600; font-variant-numeric:tabular-nums
          - span.rank-name "Bruno A."  @(69,191) 204.8x22
              flex-grow:1; font-size:20px; font-weight:600
          - span.rank-pts "3.120 pts"  @(287.8,191) 70.2x22
              font-size:20px; font-weight:600; font-variant-numeric:tabular-nums
        - div.row.rank-row.a.a-rise  @(20,236) 353x52
            display:flex; align-items:center; gap:14px; padding:0px 14px; background-color:rgb(26, 26, 26); border:1px solid rgb(44, 44, 44); border-radius:14px; opacity:0; transform:matrix(1, 0, 0, 1, 0, 14); animation:20s cubic-bezier(0.2, 0.7, 0.2, 1) 12.7s infinite backwards paused rise
          - span.rank-pos "2"  @(35,250) 20x24
              color:rgb(168, 162, 148); font-size:22px; font-weight:600; font-variant-numeric:tabular-nums
          - span.rank-name "Camila S."  @(69,251) 204.8x22
              flex-grow:1; font-size:20px; font-weight:600
          - span.rank-pts "2.940 pts"  @(287.8,251) 70.2x22
              font-size:20px; font-weight:600; font-variant-numeric:tabular-nums
        - div.row.rank-row.a.a-rise  @(20,296) 353x52
            display:flex; align-items:center; gap:14px; padding:0px 14px; background-color:rgb(26, 26, 26); border:1px solid rgb(44, 44, 44); border-radius:14px; opacity:0; transform:matrix(1, 0, 0, 1, 0, 14); animation:20s cubic-bezier(0.2, 0.7, 0.2, 1) 12.9s infinite backwards paused rise
          - span.rank-pos "3"  @(35,310) 20x24
              color:rgb(168, 162, 148); font-size:22px; font-weight:600; font-variant-numeric:tabular-nums
          - span.rank-name "Rafael M."  @(69,311) 204.8x22
              flex-grow:1; font-size:20px; font-weight:600
          - span.rank-pts "2.815 pts"  @(287.8,311) 70.2x22
              font-size:20px; font-weight:600; font-variant-numeric:tabular-nums
        - div.row.rank-row.rank-row--me.a.a-rise  @(20,356) 353x52
            display:flex; align-items:center; gap:14px; padding:0px 14px; background-color:rgb(26, 26, 26); border:1px solid rgb(165, 184, 103); border-radius:14px; opacity:0; transform:matrix(1, 0, 0, 1, 0, 14); animation:20s cubic-bezier(0.2, 0.7, 0.2, 1) 13.1s infinite backwards paused rise
          - span.rank-pos "4"  @(35,370) 20x24
              color:rgb(165, 184, 103); font-size:22px; font-weight:600; font-variant-numeric:tabular-nums
          - span.rank-name "Você"  @(69,371) 204.8x22
              flex-grow:1; font-size:20px; font-weight:600
          - span.rank-pts "2.402 pts"  @(287.8,371) 70.2x22
              font-size:20px; font-weight:600; font-variant-numeric:tabular-nums
    - div.scene.scene--ach  @(0,56) 393x340
        position:absolute; opacity:0; z-index:1; animation:20s linear 16s infinite backwards paused scene
      - div.medal.a.a-pop "2º"  @(39.2,75.2) 57.6x57.6
          display:flex; position:absolute; justify-content:center; align-items:center; color:rgb(203, 166, 80); border:5px solid rgb(203, 166, 80); border-radius:48px; opacity:0; font-size:48px; font-weight:600; transform:matrix(0.6, 0, 0, 0.6, 0, 0); animation:20s cubic-bezier(0.2, 0.7, 0.2, 1) 16s infinite backwards paused pop
      - div.pod-title.a.a-rise "Pódio estadual"  @(136,88) 175x34
          position:absolute; opacity:0; font-size:30px; font-weight:600; line-height:34px; transform:matrix(1, 0, 0, 1, 0, 14); animation:20s cubic-bezier(0.2, 0.7, 0.2, 1) 16.3s infinite backwards paused rise
      - div.pod-sub.lbl.a.a-rise "Segundo lugar na missão"  @(136,126) 148.8x20
          position:absolute; color:rgb(168, 162, 148); opacity:0; font-weight:500; line-height:20px; transform:matrix(1, 0, 0, 1, 0, 14); animation:20s cubic-bezier(0.2, 0.7, 0.2, 1) 16.4s infinite backwards paused rise
      - div.ach-rows  @(20,178) 353x206
          display:flex; position:absolute; flex-direction:column; gap:10px
        - div.row.ach-row.a.a-rise  @(20,192) 353x62
            display:flex; align-items:center; gap:14px; padding:0px 14px; background-color:rgb(26, 26, 26); border-radius:14px; opacity:0; transform:matrix(1, 0, 0, 1, 0, 14); animation:20s cubic-bezier(0.2, 0.7, 0.2, 1) 16.7s infinite backwards paused rise
          - span.ach-check  @(34,208) 30x30
              display:flex; justify-content:center; align-items:center; background-color:rgb(165, 184, 103); border-radius:15px
            - svg  @(40,214) 18x18
                overflow:hidden
                svg: <svg viewBox="0 0 24 24"><path d="M5 12.5l4.5 4.5L19 7.5"></path></svg>
          - div  @(78,203) 205.1x40
            - div.ach-title "Primeira missão cumprida"  @(78,203) 205.1x22
                font-size:20px; font-weight:600; line-height:22px
            - div.ach-sub "Conclua sua primeira missão."  @(78,225) 205.1x18
                color:rgb(168, 162, 148); font-size:15px; font-weight:500; line-height:18px
        - div.row.ach-row.a.a-rise  @(20,264) 353x62
            display:flex; align-items:center; gap:14px; padding:0px 14px; background-color:rgb(26, 26, 26); border-radius:14px; opacity:0; transform:matrix(1, 0, 0, 1, 0, 14); animation:20s cubic-bezier(0.2, 0.7, 0.2, 1) 17s infinite backwards paused rise
          - span.ach-check  @(34,280) 30x30
              display:flex; justify-content:center; align-items:center; background-color:rgb(165, 184, 103); border-radius:15px
            - svg  @(40,286) 18x18
                overflow:hidden
                svg: <svg viewBox="0 0 24 24"><path d="M5 12.5l4.5 4.5L19 7.5"></path></svg>
          - div  @(78,275) 176x40
            - div.ach-title "Sequência de missões"  @(78,275) 176x22
                font-size:20px; font-weight:600; line-height:22px
            - div.ach-sub "Cumpra 5 missões seguidas."  @(78,297) 176x18
                color:rgb(168, 162, 148); font-size:15px; font-weight:500; line-height:18px
        - div.row.ach-row.a.a-rise  @(20,336) 353x62
            display:flex; align-items:center; gap:14px; padding:0px 14px; background-color:rgb(26, 26, 26); border-radius:14px; opacity:0; transform:matrix(1, 0, 0, 1, 0, 14); animation:20s cubic-bezier(0.2, 0.7, 0.2, 1) 17.3s infinite backwards paused rise
          - span.ach-check  @(34,352) 30x30
              display:flex; justify-content:center; align-items:center; background-color:rgb(165, 184, 103); border-radius:15px
            - svg  @(40,358) 18x18
                overflow:hidden
                svg: <svg viewBox="0 0 24 24"><path d="M5 12.5l4.5 4.5L19 7.5"></path></svg>
          - div  @(78,347) 133.7x40
            - div.ach-title "Top 10 do estado"  @(78,347) 133.7x22
                font-size:20px; font-weight:600; line-height:22px
            - div.ach-sub "Entre nos dez primeiros."  @(78,369) 133.7x18
                color:rgb(168, 162, 148); font-size:15px; font-weight:500; line-height:18px
    - div.hero-scrim  @(0,342) 393x150
        position:absolute; background-image:linear-gradient(rgba(10, 10, 10, 0) 0%, rgb(10, 10, 10) 100%); z-index:2
    - div.caption.caption--free  @(20,408) 289x58
        position:absolute; z-index:3; animation:20s linear infinite backwards paused scene
      - div.caption__title "Corrida livre"  @(20,408) 289x34
          font-size:32px; font-weight:600; line-height:34px
      - div.caption__sub "Distância, ritmo e percurso em tempo real"  @(20,446) 289x20
          margin:4px 0px 0px; color:rgb(168, 162, 148); font-weight:500; line-height:20px
    - div.caption.caption--plans  @(20,408) 289x58
        position:absolute; opacity:0; z-index:3; animation:20s linear 4s infinite backwards paused scene
      - div.caption__title "Planos de treino"  @(20,408) 289x34
          font-size:32px; font-weight:600; line-height:34px
      - div.caption__sub "Treinos de 2.5k, 5k e 10k por semana"  @(20,446) 289x20
          margin:4px 0px 0px; color:rgb(168, 162, 148); font-weight:500; line-height:20px
    - div.caption.caption--online  @(20,408) 289x58
        position:absolute; opacity:0; z-index:3; animation:20s linear 8s infinite backwards paused scene
      - div.caption__title "Corrida online"  @(20,408) 289x34
          font-size:32px; font-weight:600; line-height:34px
      - div.caption__sub "Entre na sala e espere a contagem da largada"  @(20,446) 289x20
          margin:4px 0px 0px; color:rgb(168, 162, 148); font-weight:500; line-height:20px
    - div.caption.caption--rank  @(20,408) 289x58
        position:absolute; opacity:0; z-index:3; animation:20s linear 12s infinite backwards paused scene
      - div.caption__title "Ranking e ligas"  @(20,408) 289x34
          font-size:32px; font-weight:600; line-height:34px
      - div.caption__sub "Cada corrida vale pontos na temporada"  @(20,446) 289x20
          margin:4px 0px 0px; color:rgb(168, 162, 148); font-weight:500; line-height:20px
    - div.caption.caption--ach  @(20,408) 289x58
        position:absolute; opacity:0; z-index:3; animation:20s linear 16s infinite backwards paused scene
      - div.caption__title "Conquistas"  @(20,408) 289x34
          font-size:32px; font-weight:600; line-height:34px
      - div.caption__sub "Medalhas e pódio estadual"  @(20,446) 289x20
          margin:4px 0px 0px; color:rgb(168, 162, 148); font-weight:500; line-height:20px
    - button#hero-toggle.hero-toggle aria="Reproduzir vídeo"  @(331,414) 48x48
        display:flex; position:absolute; justify-content:center; align-items:center; background-color:rgba(10, 10, 10, 0.6); border:1px solid rgba(255, 255, 255, 0.2); border-radius:24px; z-index:5
      - svg.i-pause  [display:none]
      - svg.i-play  @(344,427) 22x22
          overflow:hidden
          svg: <svg class="i-play" viewBox="0 0 24 24"><path d="M7 4.5v15l12-7.5z"></path></svg>
  - section.plans  @(0,492) 393x359
      padding:6px 14px 24px
    - h1.plans__title "Escolha seu plano"  @(14,498) 365x30
        margin:0px 0px 12px; font-size:26px; font-weight:600; line-height:30px
    - div.plan-grid  @(14,540) 365x287
        display:grid; gap:14px; grid-template-columns:175.5px 175.5px
      - button#card-free.plan-card.plan-card--free  @(14,540) 175.5x80
          display:flex; position:relative; flex-direction:column; justify-content:space-between; padding:12px 14px; color:rgb(246, 240, 224); background-color:rgb(165, 184, 103); border-radius:16px; overflow:hidden
        - svg.plan-card__mark  @(129.5,553) 54x54
            position:absolute; z-index:0; overflow:hidden
            svg: <svg class="plan-card__mark" aria-hidden="true"><use href="#i-run"></use></svg>
        - svg.plan-card__icon  @(28,552) 26x26
            position:relative; z-index:1; overflow:hidden
            svg: <svg class="plan-card__icon" aria-hidden="true"><use href="#i-run"></use></svg>
        - span.plan-card__label "Corrida livre"  @(28,586) 147.5x22
            position:relative; font-size:19px; font-weight:600; line-height:22px; z-index:1
      - button#card-25.plan-card.plan-card--25  @(203.5,540) 175.5x80
          display:flex; position:relative; flex-direction:column; justify-content:space-between; padding:12px 14px; color:rgb(246, 240, 224); background-color:rgb(203, 166, 80); border-radius:16px; overflow:hidden
        - svg.plan-card__mark  @(319,553) 54x54
            position:absolute; z-index:0; overflow:hidden
            svg: <svg class="plan-card__mark" aria-hidden="true"><use href="#i-flag"></use></svg>
        - svg.plan-card__icon  @(217.5,552) 26x26
            position:relative; z-index:1; overflow:hidden
            svg: <svg class="plan-card__icon" aria-hidden="true"><use href="#i-flag"></use></svg>
        - span.plan-card__label "Treino 2.5k"  @(217.5,586) 147.5x22
            position:relative; font-size:19px; font-weight:600; line-height:22px; z-index:1
      - button#card-5.plan-card.plan-card--5  @(14,634) 175.5x80
          display:flex; position:relative; flex-direction:column; justify-content:space-between; padding:12px 14px; color:rgb(246, 240, 224); background-color:rgb(210, 43, 43); border-radius:16px; overflow:hidden
        - svg.plan-card__mark  @(129.5,647) 54x54
            position:absolute; z-index:0; overflow:hidden
            svg: <svg class="plan-card__mark" aria-hidden="true"><use href="#i-timer"></use></svg>
        - svg.plan-card__icon  @(28,646) 26x26
            position:relative; z-index:1; overflow:hidden
            svg: <svg class="plan-card__icon" aria-hidden="true"><use href="#i-timer"></use></svg>
        - span.plan-card__label "Treino 5k"  @(28,680) 147.5x22
            position:relative; font-size:19px; font-weight:600; line-height:22px; z-index:1
      - button#card-10.plan-card.plan-card--10  @(203.5,634) 175.5x80
          display:flex; position:relative; flex-direction:column; justify-content:space-between; padding:12px 14px; color:rgb(246, 240, 224); background-color:rgb(203, 166, 80); border-radius:16px; overflow:hidden
        - svg.plan-card__mark  @(319,647) 54x54
            position:absolute; z-index:0; overflow:hidden
            svg: <svg class="plan-card__mark" aria-hidden="true"><use href="#i-gauge"></use></svg>
        - svg.plan-card__icon  @(217.5,646) 26x26
            position:relative; z-index:1; overflow:hidden
            svg: <svg class="plan-card__icon" aria-hidden="true"><use href="#i-gauge"></use></svg>
        - span.plan-card__label "Treino 10k"  @(217.5,680) 147.5x22
            position:relative; font-size:19px; font-weight:600; line-height:22px; z-index:1
      - button#card-online.plan-card.plan-card--online aria="Competição online, Premium, toda hora, 02h às 21h, ranking e ligas"  @(14,734) 365x93
          position:relative; flex-direction:column; justify-content:space-between; margin:6px 0px 0px; background-image:linear-gradient(to right, rgb(43, 36, 21) 0%, rgb(23, 20, 13) 100%); border:1px solid rgb(203, 166, 80); border-radius:16px
        - span.online-deco  @(15,735) 363x91
            position:absolute; border-radius:14px; z-index:0; overflow:hidden
          - span.online-deco::after  size 150pxx150px (pseudo; inset -56px -44px -3px 257px)
              position:absolute; background-color:rgb(46, 37, 20); border-radius:75px
              content:""
        - span.online-tag "NOVO"  @(36,724) 47x18
            position:absolute; padding:0px 9px; color:rgb(255, 255, 255); background-color:rgb(210, 43, 43); border-radius:9px; font-size:11px; font-weight:700; line-height:18px; letter-spacing:0.6px; z-index:2
        - span.online-trophy  @(30,754) 43x43
            display:flex; position:absolute; justify-content:center; align-items:center; background-color:rgb(203, 166, 80); border-radius:22px; z-index:1
          - svg  @(39.5,763.5) 24x24
              overflow:hidden
              svg: <svg viewBox="0 0 24 24"><path d="M8 4h8v5a4 4 0 0 1-8 0zM8 6H4.5c0 3 1.5 4.500 3.500 4.500M16 6h3.500c0 3-1.500 4.500-3.500 4.500M12 13v4M8.500 20h7M10 17h4"></path></svg>
        - span.online-body  @(84,749) 234x68.5
            position:absolute; z-index:1
          - span.online-premium "PREMIUM"  @(84,749) 74.2x15
              display:inline-flex; align-items:center; gap:4px; padding:0px 8px; color:rgb(43, 36, 21); background-color:rgb(203, 166, 80); border-radius:8px; font-size:10.5px; font-weight:700; line-height:15px; letter-spacing:0.5px
            - svg  @(92,751.5) 10x10
                overflow:hidden
                svg: <svg viewBox="0 0 24 24"><circle cx="12" cy="9" r="5"></circle><path d="M8.500 13.500L7 21l5-3 5 3-1.500-7.500"></path></svg>
          - span.online-title "COMPETIÇÃO ONLINE"  @(84,769.5) 234x26
              margin:3px 0px 0px; font-size:23px; font-weight:700; line-height:26px
          - span.online-chips  @(84,798.5) 234x19
              display:flex; gap:6px; margin:3px 0px 0px
            - span.online-chip "Toda hora, 02h–21h"  @(84,798.5) 111.3x19
                display:flex; align-items:center; gap:4px; padding:0px 8px; background-color:rgba(255, 255, 255, 0.08); border-radius:10px; font-size:11px; font-weight:500; line-height:19px
              - svg  @(92,802.5) 11x11
                  overflow:hidden
                  svg: <svg viewBox="0 0 24 24"><circle cx="12" cy="12" r="9"></circle><path d="M12 7v5l3 2"></path></svg>
            - span.online-chip "Ranking e ligas"  @(201.3,798.5) 92.7x19
                display:flex; align-items:center; gap:4px; padding:0px 8px; background-color:rgba(255, 255, 255, 0.08); border-radius:10px; font-size:11px; font-weight:500; line-height:19px
              - svg  @(209.3,802.5) 11x11
                  overflow:hidden
                  svg: <svg viewBox="0 0 24 24"><path d="M6 20v-7M12 20V5M18 20v-10"></path></svg>
        - span.online-go  @(335,768) 28x28
            display:flex; position:absolute; justify-content:center; align-items:center; border:1px solid rgb(203, 166, 80); border-radius:14px; z-index:1
          - svg  @(342,775) 14x14
              overflow:hidden
              svg: <svg viewBox="0 0 24 24"><path d="M9 5l7 7-7 7"></path></svg>
