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

## Workflow & Agent Execution
Follow [../AGENTS.md](../AGENTS.md) for feature/bug workflows, icons-over-text controls, agent execution, and prompting; local CI/CD: `/Users/guy/dev/android/cicd/scripts/local-ci.sh`.
