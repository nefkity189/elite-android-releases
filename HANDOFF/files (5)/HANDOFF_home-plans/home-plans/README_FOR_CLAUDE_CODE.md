# Task for Claude Code: replicate the "home-plans" screen in Jetpack Compose (Kotlin)

Use the skill `html-to-native-replica` (in `.claude/skills/`, read its SKILL.md first and follow its 5 steps).
Read `SPEC.md` in this folder first: it holds the design intent and the exact component/animation list.

Reference material in this folder (look at the PNGs with your image reading before coding):
- screens/home-plans--cap-conquistas.png
- screens/home-plans--cap-livre.png
- screens/home-plans--cap-online.png
- screens/home-plans--cap-planos.png
- screens/home-plans--cap-ranking.png
- screens/home-plans--pausado.png
- screens/home-plans--reduced-motion.png
- screens/home-plans.png
- proto.html (renders with `scripts/render.py`), spec/*.md (measured dp values, tokens, fonts, animations)
- lint.txt (known issues in the prototype)

Rules
1. Keep the app's existing logic, data and navigation. Change only layout and visuals.
2. Fonts and theme first (bundle the font files listed in spec/*.md "Fonts used"), then components, then the screen.
3. Port flexible vs fixed sizes exactly as in the spec; port media-query rules as height-based conditionals.
4. Animations exactly as in the spec "Animations" section; nothing else animates at rest; honour reduced motion.
5. After building: run the app on an emulator (393x851dp), take a screenshot with `scripts/android_shot.sh`, run `scripts/compare.py` against the reference PNG and fix the largest differing region. Repeat until under ~1% (excluding live map/time/data) or 5 rounds.
6. Do not invent elements. If something is missing (icon, font, measurement) ask me.
7. Final report: diff % per screen, remaining differences, anything not verified.

## Notas específicas desta tela
- Copie `assets/home_hero.mp4` para `res/raw/home_hero.mp4` e `assets/home_hero_poster.png` para `res/drawable-nodpi/home_hero_poster.png`. Media3 ExoPlayer: `REPEAT_MODE_ONE`, `volume = 0f`, sem controles, PlayerView com resizeMode ZOOM alinhado ao topo (AndroidView). Pause ao sair da tela (lifecycle); com "reduzir animações" mostre só o poster.
- Capítulo, legenda e segmentos vêm da posição do player: capítulo = (posição / 4000 ms) mod 5. Leia as seções 4 e 6 do SPEC.md.
- O card "Competição online" deve ficar igual a `screens/REFERENCIA-original-cards.png`. Se esse card já existe no código (tag NOVO, selo PREMIUM, chips), reutilize-o; não recrie nem mude a navegação dele.
- Não mexa nos 4 cards existentes.
