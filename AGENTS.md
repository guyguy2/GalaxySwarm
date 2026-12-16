# Galaxy Swarm - AGENTS.md

Repo-specific contract for **Galaxy Swarm**. Workspace rules in [../AGENTS.md](../AGENTS.md) also apply.

## Identity
- **Package ID:** `com.happypuppy.galaxyswarm`
- **Stack:** libGDX (Kotlin, JVM 17); `minSdk = 26`, `compileSdk = 36`, `targetSdk = 36`; `sensorPortrait` (`ExtendViewport(540f, 960f)`, Y-up); zero `INTERNET` permission

## Architecture & Invariants
- `sim/` (`SwarmModels`, `SectorCatalog`, `SplinePaths`, `FighterController`, `TractorBeamSystem`, `FormationAndWaveAi`, `DeluxeShopAndDrops`, `SwarmSimulation`, `SwarmEngine`, `SwarmSaveCodec`) MUST have zero `android.*` or `com.badlogic.gdx.*` imports so JVM tests run deterministically.
- `render/` (`SwarmSprites`, `StarfieldRenderer`, `SwarmRenderer`), `input/` (`SwarmInputController`), `audio/` (`SwarmAudioController` - tractor beam loop lifecycle & 3 music modes), `ui/` (`GameUiPrimitives`, `StartupSplashController`, `SwarmHudAndModals`), and `data/` (`GameRepository`).
- Preserve `DELUXE` vs `CLASSIC ARCADE` rulesets and pointer-isolated thumb-drag / classic-button inputs.

## Build & Verify
See [README.md](README.md) (`emulator-5564` for `Pixel_10`).

## Agent Execution

- Use subagents (`invoke_subagent`, `run_workflow`, `/swarm`) and/or Rex panes running separate `agy` instances (`rex split` / `rex window new ... -- agy -i "..."` or `agy -p "..."`) as needed when parallelism, context isolation, or a live monitorable session makes sense. Skip delegation for trivial edits; isolate concurrent writers via `workspace: "share"` or `git worktree add`, and follow `/Users/guy/dev/android/AGENTS.md` (Section 4) and `android-orchestration`.
- Prompt the user **one decision or action at a time** (multiple choice via `ask_question` when available, with `(Recommended)` first and a brief reason; see `/Users/guy/dev/android/AGENTS.md` Section 5).
- **UI Controls:** Prefer clear, recognizable icons over text labels in buttons, toolbars, and compact controls whenever the meaning is obvious (pair icon-only controls with localized `contentDescription`, tooltips where helpful, and `>= 48.dp` touch targets; keep concise text only when an icon alone would be ambiguous).
