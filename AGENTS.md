# Galaxy Swarm - AGENTS.md

Repo-specific contracts for **Galaxy Swarm** (`/Users/guy/dev/android/games/galaxy-swarm/`). Workspace rules in [../AGENTS.md](../AGENTS.md) and [../../AGENTS.md](../../AGENTS.md) also apply.

## Identity & Toolchain
- **Package ID:** `com.happypuppy.galaxyswarm`
- **Engine:** libGDX `1.14.2` (Kotlin, JVM 17)
- **Gradle / AGP:** Gradle `9.9.2`, AGP `9.5.2` (built-in Kotlin; never apply `org.jetbrains.kotlin.android`), `gradle-daemon-jvm.properties` JDK 21
- **Android SDK:** `minSdk = 26`, `compileSdk = 36`, `targetSdk = 36`
- **Orientation:** `sensorPortrait` (`540 x 960` virtual world via `ExtendViewport`, Y-up)
- **Emulator Port:** `emulator-5564` (`Pixel_10`, 16 KB ELF image). Never target physical devices or bare `adb`.

## Architecture
- `sim/` - 100% pure Kotlin simulation (`SwarmModels.kt`, `SectorCatalog.kt`, `SplinePaths.kt`, `FighterController.kt`, `TractorBeamSystem.kt`, `FormationAndWaveAi.kt`, `DeluxeShopAndDrops.kt`, `SwarmSimulation.kt`, `SwarmEngine.kt`, `SwarmSaveCodec.kt`). Zero `android.*` or `com.badlogic.gdx.*` imports.
- `render/` - Asset loader (`SwarmSprites.kt`), cover-aspect backdrops + 3-layer starfield (`StarfieldRenderer.kt`), and painter's-order 60 FPS renderer (`SwarmRenderer.kt`).
- `input/` - Multi-touch pointer-isolated Relative Thumb Drag + Classic Arcade Buttons + Nova Bomb + hardware keyboard (`SwarmInputController.kt`).
- `audio/` - Cooldown-throttled 24-SFX WAV pool, tractor beam loop lifecycle, 3 music modes (`16-Bit Arcade`, `Amiga Paula`, `Off`), haptics, and reduced-motion trauma shake (`SwarmAudioController.kt`).
- `ui/` & `data/` - HappyPuppyApps Option A dark-first HUD, modals, Space Outpost Shop, Settings, About (`GameUiPrimitives.kt`, `StartupSplashController.kt`, `SwarmHudAndModals.kt`), and corruption-safe `Preferences` (`GameRepository.kt`).

## Build & Verify
```bash
JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" \
  ./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleRelease
```

## Emulator Targeting
Always target `-s emulator-5564` with `-read-only` when running parallel `Pixel_10` instances; never use bare `adb` or install test builds on physical phones.
