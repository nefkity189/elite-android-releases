# Task for Claude Code: replicate the "entrada-online" screen in Jetpack Compose (Kotlin)

Use the skill `html-to-native-replica` (in `.claude/skills/`, read its SKILL.md first and follow its 5 steps).
Read `SPEC.md` in this folder first: it holds the design intent and the exact component/animation list.

Reference material in this folder (look at the PNGs with your image reading before coding):
- screens/entrada-online--aviso-in-other-room.png
- screens/entrada-online--aviso-not-signed-in.png
- screens/entrada-online--aviso-offline.png
- screens/entrada-online--aviso-other-race-open.png
- screens/entrada-online--aviso-run-in-progress.png
- screens/entrada-online--aviso-state-missing.png
- screens/entrada-online--motivo-empty-room-expired.png
- screens/entrada-online--motivo-in-other-room.png
- screens/entrada-online--motivo-late-window.png
- screens/entrada-online--motivo-mission-invalid.png
- screens/entrada-online--motivo-not-signed-in.png
- screens/entrada-online--motivo-offline.png
- screens/entrada-online--motivo-other-device.png
- screens/entrada-online--motivo-other-race-open.png
- screens/entrada-online--motivo-other-state.png
- screens/entrada-online--motivo-permission-denied.png
- screens/entrada-online--motivo-room-full.png
- screens/entrada-online--motivo-run-in-progress.png
- screens/entrada-online--motivo-state-missing.png
- screens/entrada-online--motivo-withdrawn.png
- screens/entrada-online--reduced-motion.png
- screens/entrada-online.png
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
