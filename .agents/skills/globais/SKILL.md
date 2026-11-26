---
name: "globais"
description: "Skill to manage Global Achievements (Conquistas Globais) in the Elite app project. Handles the 'Globais' tab, triggers `__setState('padrao')`, shows 9 global cards, highlights new 'Pódio' achievement, and scales share actions."
---

# Globais

This skill provides functionality for **global achievements** (`Conquistas Globais`) of the competition app.

## Purpose
- Configure the app's global tab ("Globais") via `eval: __setState('padrao')`.
- Trigger 9 global cards when a new global achievement is unlocked.
- Highlight "Nova conquista: Pódio" + 9 global cards.
- Show progress (`3/5`) and access to Ranking.

## How it works (from project files)
- `app/src/main/java/com/elite/sch/app/ui/screens/competition/CompetitionSecondaryScreens.kt:315`: `ScopeTabs(local, "Globais", "Locais / Estado") { onLocal(it) }`
- `HANDOFF/competicao-online/08-conquistas/states.json:2`: `{ "name": "globais", "eval": "__setState('padrao')", "wait": 200 }`
- `work/spec/competition/08-conquistas.json:494`: button text `"Globais"`.
- `screen.html:182-183`: navigation buttons `Globais` and `Locais / Estado`.

## Steps to install
1. Place the skill folder at `D:\Aplicativos_RODANDO\AISLE_Proj\.agents\skills\globais`.
2. Invoke the skill with `/skills globais` (or run `skill "globais"`).
3. Ensure `MainViewModel.selectModality` updates `_globalSession.value.lastActiveModality` and other session fields.
4. On launch, call `eval: __setState('padrao')` to activate global tab.

## References
- HANDOFF/competicao-online/08-conquistas/HANDOFF.md
- HANDOFF/competicao-online/08-conquistas/states.json
- work/spec/competition/08-conquistas.json
- work/spec/competition/08-conquistas.md

## Notes
- Global settings are non‑plan specific (see `WorkspaceState.kt:137`).
- Share global achievement via `ach.new.share` (press `ach.new.share`).
- Wait time after trigger: 200 ms for global tab load.

---

*Created to support the "Globais" tab and global achievement feature.*