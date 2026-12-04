# Galaxy Swarm

A 16-bit libGDX (Kotlin) spiritual successor to Namco's 1981 arcade classic *Galaga* and Edgar Vigdal's 1993-1995 Amiga classic *Deluxe Galaga*, built for Android (`minSdk 26`, `targetSdk 36`, 16 KB ELF page-aligned, 100% offline-first with zero ads or telemetry).

## Screenshots

| Title (Deluxe) | Gameplay (Thumb Drag) | Arcade Buttons |
|---|---|---|
| ![Title](screenshots/01_title_deluxe.png) | ![Gameplay](screenshots/03_gameplay_deluxe.png) | ![Buttons](screenshots/07_gameplay_buttons.png) |

| Paused | Settings | About |
|---|---|---|
| ![Paused](screenshots/04_paused.png) | ![Settings](screenshots/05_settings.png) | ![About](screenshots/06_about.png) |

## Features & Heritage
- **Two Selectable Modes (`DELUXE` & `CLASSIC ARCADE`):**
  - **DELUXE (Default):** Combines 40-enemy Bezier entry waves, Tractor Beam Dual Fighter rescues, and Challenging Stages with Collectible Credits, `E-X-T-R-A` letters (collect all 5 for 1-UP), Cursed Skulls (dodge or shoot 3x to shatter for a credit jackpot), Warp Capsules, Meteor Storm bonus rounds with Treasure Crates, 4 Sector Mothership Bosses, Veteran Loop 2+, and the **Space Outpost Shop** (4 Weapon Tiers, Volley Cap `2->8`, Thrusters, Energy Shields, Nova Smart Bombs, Extra Starfighters).
  - **CLASSIC ARCADE:** Purist 1981 ruleset with Tractor Beam Dual Fighter rescues, Escort formation combos (`400/800/1600`), Wave 4+ mid-dive Dragonfly/Scorpion morphing triads, and Challenging Stages (`40/40` Perfect Bonus) with a separate Classic High Score.
- **Controls (`sensorPortrait`):** Defaults to **1:1 Relative Thumb Drag + Auto-Fire** in a dedicated lower thumb deck so your finger never covers the fighter, plus an optional **Classic Arcade Buttons** layout (`<` / `>` / `FIRE`) and pointer-isolated `NOVA` smart bomb button, plus full hardware keyboard support.
- **16-Bit Art & Normalized Audio:** Custom 16-bit Amiga/SNES pixel-art sprites and 4 sector backdrops paired with 24 peak-normalized (`-0.7 dB`) WAV SFX and 4 music tracks (`-6.0 dB`), selectable across **16-Bit Arcade**, **Amiga Paula** (MOD-style title/shop tracks + SFX-forward waves), and **Off**.

## Architecture
- `app/src/main/java/com/happypuppy/galaxyswarm/sim/` - 100% pure Kotlin simulation (`SwarmModels.kt`, `SectorCatalog.kt`, `SplinePaths.kt`, `FighterController.kt`, `TractorBeamSystem.kt`, `FormationAndWaveAi.kt`, `DeluxeShopAndDrops.kt`, `SwarmSimulation.kt`, `SwarmEngine.kt`, `SwarmSaveCodec.kt`) with zero `android.*` or `com.badlogic.gdx.*` imports.
- `app/src/main/java/com/happypuppy/galaxyswarm/render/` - Centralized texture registry (`SwarmSprites.kt`), cover-aspect backdrops + 3-layer starfield (`StarfieldRenderer.kt`), and painter's-order 60 FPS renderer (`SwarmRenderer.kt`).
- `app/src/main/java/com/happypuppy/galaxyswarm/input/` - Multi-touch pointer-isolated controller (`SwarmInputController.kt`).
- `app/src/main/java/com/happypuppy/galaxyswarm/audio/` - Cooldown-throttled SFX pool, tractor beam loop lifecycle, 3 music modes, haptics, and reduced-motion trauma shake (`SwarmAudioController.kt`).
- `app/src/main/java/com/happypuppy/galaxyswarm/ui/` & `data/` - Option A dark-first HUD, modals, Space Outpost Shop, Settings, About (`GameUiPrimitives.kt`, `StartupSplashController.kt`, `SwarmHudAndModals.kt`), and corruption-safe `Preferences` (`GameRepository.kt`).

## Build & Verify
```bash
JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" \
  ./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleRelease
```

## License
Licensed under the [MIT](LICENSE) License.
