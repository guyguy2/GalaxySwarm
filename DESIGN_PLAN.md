# Galaxy Swarm - 16-Bit Galaga & Deluxe Galaga Spiritual Successor Design & Implementation Plan

## 1. Galaga Research Summary (1981 Arcade & 1993-1995 Amiga Deluxe Galaga)

### 1.1 1981 Arcade Original (Namco)
*Galaga* (released by Namco in 1981 as the successor to 1979's *Galaxian*) is one of the defining fixed-screen space shooters of the golden age of arcade games. Its design revolves around tight horizontal dodging, high-risk/high-reward rescues, and rhythmic wave choreography:
- **40-Enemy Armada & Sweeping Entry Curves:** Unlike static grids, each standard stage brings 40 enemies onto the screen in staggered, looping flight squads that trace graceful curved trajectories before locking into a pulsing 5-row upper formation (`4` Armored Commanders / Boss Galagas on the top row, `16` Mid-Tier Escorts / Butterflies in rows 2-3, and `20` Foot-Soldier Drones / Bees in rows 4-5).
- **2-Hit Armored Commanders & Escort Formation Combos:** Commanders take two hits to destroy (turning from green/cyan to blue/crimson on the first hit) and peel out of formation accompanied by 1 or 2 Escorts. Destroying a diving Commander yields `400` points alone, `800` with 1 Escort, and `1,600` with 2 Escorts.
- **Signature Tractor Beam & Dual Fighter Mechanic:** Commanders periodically descend to mid-screen and emit a pulsing tractor beam. If the player's ship enters the beam, it is pulled up and docked above that Commander in formation as a captured ship (costing 1 life). Destroying the captor Commander while it dives later frees the captured fighter, which descends and docks side-by-side to form the **Dual Fighter** - doubling firepower at the cost of a wider horizontal hitbox. Taking a single hit as a Dual Fighter destroys only one hull and reverts the player cleanly to a single fighter.
- **Mid-Dive Transformations (Stage 4+):** Certain diving drones flash and split mid-dive into fast 3-ship insectoid triads (Dragonflies and Scorpions), awarding a triad-clear bonus when all 3 are wiped out.
- **Challenging Stages:** Every third wave (Stages 3, 7, 11, etc.), 40 non-firing enemies fly choreographed swoops across the screen. Accuracy is tallied at the end, and a `40/40` sweep awards a `10,000`-point Perfect Clear bonus.
- **Audio Heritage (Nobuyuki Ohnogi):** Iconic analog-synthesized sound cues: the fluttering dive warble, rising tractor-beam sweep, sharp twin laser snaps, capture distress tone, and triumphant rescue/start fanfares.

### 1.2 1993-1995 Amiga Classic (*Deluxe Galaga* by Edgar M. Vigdal)
Created by Norwegian developer Edgar M. Vigdal (v1.0 in 1993 through v2.6 in 1995, later inspiring *Warblade*), *Deluxe Galaga* supercharged Namco's arcade loop with 16-bit Amiga pixel art, an in-game upgrade economy, collectible secrets, and bonus mini-games:
- **Credit Economy & Space-Shop:** Defeated enemies, bonus chests, and mini-games drop collectible credits. Every fourth wave, players with enough credits enter the **Space Tax-Free Shop** to purchase weapon upgrades (Double, Triple, Quad, Plasma/Fireball), Extra Bullets (raising the simultaneous on-screen shot cap), Thruster Speed, Shields, Smart Bombs, and Extra Lives.
- **Collectible Drops, `E-X-T-R-A` Letters & Risk Modifiers:** Enemies drop glowing capsules including `E-X-T-R-A` letters (collecting all 5 grants an extra life), score multipliers (`2x`), rapid-fire boosts, magnet pickups, Warp capsules (leaping ahead waves), and playful **Cursed Skulls** that impose temporary control/stat penalties if touched.
- **Meteor Storm & Sector Bosses:** Interspersed bonus rounds send players through high-speed **Meteor Storms** filled with destructible rocks and cash treasure crates, alongside multi-phase alien mothership bosses and rank promotions.
- **Amiga Paula Audio Philosophy:** Crisp sampled combat sound effects paired with 4-channel MOD-style title and shop music, with effortless toggling between full soundtrack and SFX-forward combat.

### 1.3 How Galaxy Swarm Honors Both Classics
**Galaxy Swarm** fuses the tight, deterministic formation choreography and Dual Fighter risk/reward of 1981 *Galaga* with the addictive upgrade loop, secret drops, Meteor Storms, and 16-bit polish of Amiga *Deluxe Galaga*:
1. **Two Selectable Modes on the Title Screen:**
   - **`DELUXE` (Recommended Default):** Full 16-bit spiritual successor combining 40-enemy Bezier entry waves, Tractor Beam + Dual Fighter rescue, and Challenging Stages with Credit Drops, the **Space Outpost Shop**, 4 Weapon Tiers, Volley Cap upgrades, `E-X-T-R-A` letter capsules, Meteor Storm rounds, Warp capsules, Cursed Skulls, and 4 Sector Mothership Bosses.
   - **`CLASSIC ARCADE`:** Purist 1981 ruleset (no shop, no weapon drops, max 2 volleys per fighter or 4 as Dual Fighter, pure Tractor Beam + Challenging Stages + mid-dive morphing) with its own separate Classic High Score.
2. **Dual Audio Modes (`16-Bit Arcade` vs `Amiga Paula` vs `Off`):** Defaults to **16-Bit Arcade** (full title, wave, boss, and shop music plus crisp synthesized SFX) with an **Amiga Paula** option in Settings that plays MOD-inspired Title and Space-Shop tracks while letting combat SFX dominate cleanly in-wave.

---

## 2. Project Identity, Recommended Decisions & Toolchain

- **Title:** Galaxy Swarm
- **Repository Directory:** `/Users/guy/dev/android/games/galaxy-swarm/`
- **Package ID:** `com.happypuppy.galaxyswarm`
- **Engine & Language:** libGDX `1.14.2` (Kotlin, JVM `17` target)
- **Recommended Design & UX Decisions:**
  1. **Play-Safe Original IP Naming:** Uses `Galaxy Swarm`, `Vanguard-7` Starfighter, `Vespa Drones`, `Mantis Escorts`, `Scarab Commanders`, `Space Outpost Shop`, and 4 original Sector Mothership Bosses (`Dreadnought Carrier`, `Hive Queen Mantis`, `Siege Cruiser Leviathan`, `Overmind Core`) with zero Bandai Namco trademarks.
  2. **16-Bit Amiga/SNES Pixel Art:** Custom cohesive sprites generated on flat `#FF00FF` magenta and alpha-cut via `scripts/process_sprites.py`, paired with 4 portrait deep-space sector backdrops and a 3-layer procedural parallax starfield.
  3. **Portrait Ergonomics & Controls (`sensorPortrait`):** Defaults to **1:1 Relative Thumb Drag + Auto-Fire** in a dedicated lower thumb deck (`y = 0..124`) so the player's finger never covers the fighter (`y = 160`), with a one-tap **Classic Buttons** layout option in Settings (`LEFT` / `RIGHT` + `FIRE` + `NOVA`) plus full hardware keyboard support.
  4. **Audio Experience:** Peak-normalized 16-bit mono PCM `.wav` assets (`-0.7 dB` SFX, `-6.0 dB` music) with `16-Bit Arcade`, `Amiga Paula`, and `Off` music modes.
  5. **Modes:** `DELUXE` (default) and `CLASSIC ARCADE` selectable directly on the Title Launch card with separate persisted high scores.
- **Build & Google Play Compliance:**
  - Gradle `9.9.2`, Android Gradle Plugin `9.5.2` (built-in Kotlin; do not apply `org.jetbrains.kotlin.android`), Gradle daemon pinned to JDK 21 via `gradle/gradle-daemon-jvm.properties`, and test tasks configured with Java 21 toolchain.
  - `minSdk = 26`, `compileSdk = 36`, `targetSdk = 36` (enforced via `androidComponents` release variant policy gate).
  - `abiFilters += listOf("arm64-v8a", "x86_64")`.
  - Extract `natives-arm64-v8a` and `natives-x86_64` `.so` files into git-ignored `app/src/main/jniLibs/` via `:app:copyAndroidNatives`, with `packaging.jniLibs.useLegacyPackaging = false` for 16 KB ELF page alignment.
  - Release build: `isMinifyEnabled = true`, `isShrinkResources = true`, explicit `app/proguard-rules.pro` keeping `com.badlogic.gdx.**` and native methods, `ndk.debugSymbolLevel = "SYMBOL_TABLE"`.
  - Zero `INTERNET` permission in `AndroidManifest.xml` (100% offline-first, no ads, no analytics, no telemetry).
  - Dependencies: `androidx.core:core-splashscreen:1.2.0`, `com.badlogicgames.gdx:gdx:1.14.2`, `com.badlogicgames.gdx:gdx-backend-android:1.14.2`, `junit:junit:4.13.2`.
  - Workspace compliance: MIT `LICENSE` (`Copyright (c) 2026 guyguy2`), `AGENTS.md` + `CLAUDE.md -> AGENTS.md` symlink, and shared skills synced via:
    ```bash
    bash /Users/guy/dev/android/android-hub/scripts/sync-skills.sh --repo /Users/guy/dev/android/games/galaxy-swarm
    ```
- **Orientation, Viewport & Playfield Geometry (`540 x 960` Y-up):**
  - Orientation: `sensorPortrait`
  - Viewport: `ExtendViewport(540f, 960f)` (Y-up virtual world coordinates; backdrops scaled with cover aspect so tall 20:9 displays like `Pixel_10` have zero black pillarboxes).
  - Top HUD Bar: `y = 892..960` (`68` virtual units tall, inset clear of top display cutout/status bar), tabular numerals (`SCORE`, `HI`, `WAVE`, `CREDITS` + mini `E X T R A` bar in Deluxe, `LIVES`) + `>= 48` unit `PAUSE` button in top-right.
  - Upper Formation Zone: `y = 580..850` (10 columns x 5 rows breathing formation with horizontal sway and rhythmic expansion).
  - Dive & Tractor Beam Combat Zone: `y = 220..580`.
  - Player Starfighter Rail: `y = 160` (`x in [36..504]` single fighter; `[54..486]` Dual Fighter so both hulls stay inside safe screen bounds).
  - Lower Thumb Control Deck: `y = 0..124` (subtle deck divider line, drag pad or Left/Right + Fire buttons + optional Nova Bomb trigger, zero finger occlusion of the ship).
- **Reference Templates:**
  - `/Users/guy/dev/android/games/meadow-sweep/` (portrait `540x960` layout, Gradle `9.9.2` / AGP `9.5.2` / JDK 21 `gradle-daemon-jvm.properties`, splash wiring)
  - `/Users/guy/dev/android/games/simple-dig/` (16-bit sprite/SFX scripts, Option A modals, R8 rules, `proguard-rules.pro`)
  - `/Users/guy/dev/android/games/root-beer-rush/` (16-bit sprite pipeline, normalized `.wav` SFX/BGM)
  - `/Users/guy/dev/android/games/common_ui/STANDARDS.md`, `/Users/guy/dev/android/games/common_ui/ASSET_PIPELINE.md`, `/Users/guy/dev/android/games/common_ui/libgdx/LIBGDX_GUIDE.md`
- **Canonical Emulator:** `Pixel_10` on `emulator-5564` (always pass `-s emulator-5564`, use `-read-only` for parallel instances, never use bare `adb`, never install test builds on physical phones).

---

## 3. Gameplay Mechanics & Pure-Kotlin Simulation (`sim/`)

All simulation rules, spline paths, tractor beam states, shop economy, boss phases, scoring, and save codecs live in 100% pure Kotlin under `app/src/main/java/com/happypuppy/galaxyswarm/sim/` with zero `android.*` or `com.badlogic.gdx.*` imports so `./gradlew :app:testDebugUnitTest` executes deterministically on the JVM in under a second.

### 3.1 Fixed-Timestep Engine & Determinism (`SwarmEngine.kt`)
- **Fixed Step:** `STEP = 1f / 60f` (`60 Hz`), `dt` clamped at `<= 0.05f`, maximum `4` substeps per render frame.
- **Deterministic PRNG:** Pure-Kotlin `SplitMix64` seeded per wave/run so unit tests can reproduce exact entry timings, dive targets, drop rolls, morph splits, and Meteor Storm asteroid spawns deterministically.

### 3.2 Player Starfighter, Tractor Beam & Dual Fighter (`FighterController.kt`, `TractorBeamSystem.kt`)
- **Movement & Hitbox:**
  - Base horizontal speed `290 u/s` along `y = 160` (upgradable in Deluxe Shop by `+12%` per Thruster tier up to `~394 u/s` at Tier 3).
  - Forgiving core hitbox (`22 x 24` single ship; two side-by-side `22 x 24` hitboxes spaced `32 u` apart when docked as a Dual Fighter).
- **Tractor Beam Capture & Rescue State Machine:**
  - Eligible `COMMANDER` breaks formation, dives to `y = 335`, pauses `0.45 s` with rising audio cue, and projects a `68 u`-wide pulsing beam cone down to `y = 130` for `2.6 s`.
  - **Capture:** If a single fighter enters the active beam cone (and no other ship is currently captured):
    - If `lives == 1`, capture ends the run (`GAME_OVER`, matching arcade Galaga).
    - If `lives > 1`, the fighter is pulled upward (`CAPTURED` spin state), loses `1` reserve life, docks `34 u` above the captor Commander as a red-tinted `CAPTURED_FIGHTER`, and returns with the Commander to formation while the next reserve fighter spawns after `1.6 s`.
  - **Rescue vs. Friendly Fire:**
    - **Destroying the captor Commander while it is diving:** Immediately releases the `CAPTURED_FIGHTER`! It spins down cleanly to `y = 160` and docks side-by-side with the player's ship to form the **Dual Fighter**, awarding `+1,000` Rescue Bonus and playing `ship_rescued_fanfare.wav`.
    - **Destroying the captor Commander while still parked in top formation:** Releases the `CAPTURED_FIGHTER` into a rogue downward loop pass (cannot be docked mid-parked pass, matching classic Galaga's encouragement to bait the Commander into diving first; if it escapes undamaged off the bottom, it rejoins the fleet on the next wave as an extra rescue opportunity).
    - **Friendly Fire:** Shooting your own `CAPTURED_FIGHTER` directly while it is bound above the Commander or descending in rogue pass destroys it for `1,000` points and forfeits the rescue.
  - **Dual Fighter Combat & Downgrade:**
    - Fires synchronized paired volleys from both hulls (respecting volley cap, which doubles cleanly in Classic mode from `2` to `4` shots).
    - If one hull of a Dual Fighter is hit (without an active Energy Shield), only that hull explodes, granting `1.2 s` invulnerability grace and reverting smoothly to a Single Fighter without deducting a reserve life.

### 3.3 40-Enemy Formations, Bezier Entry Curves & Morphing (`FormationAndWaveAi.kt`, `SplinePaths.kt`)

| Enemy ID | Formation Count | HP & Visual Cue | Behavior & Scoring |
|---|---|---|---|
| `DRONE` (Vespa Bee) | `20` (Rows 3-4) | `1 HP` (amber/cyan insectoid) | Dives in swooping curves, fires aimed plasma shots, loops below bottom and re-enters top if missed. `50` pts parked / `100` pts diving. |
| `ESCORT` (Mantis Wing) | `16` (Rows 1-2) | `1 HP` (cobalt/emerald wing) | Dives alone or as 1-2 wingmen flanking a `COMMANDER`. `80` pts parked / `160` pts diving. |
| `COMMANDER` (Scarab) | `4` (Row 0) | `2 HP` (emerald/cyan intact -> crimson/gold damaged) | Absorbs 2 hits; initiates Tractor Beam when eligible. `150` pts parked / `400` diving alone / `800` with 1 Escort / `1,600` with 2 Escorts. |
| `DRAGONFLY` / `SCORPION` | Morph Triad (`3`) | `1 HP` (fast glowing insectoids) | Starting Wave 4, selected diving `DRONE` units flash gold and split mid-dive into 3 fast swoopers (`160` pts each; wiping all 3 awards `+1,000` Triad Clear bonus). |

- **Cubic Bezier Entry Choreography:** Each standard wave spawns 5 staggered squads of 8 enemies entering along smooth authored cubic Bezier splines (top-left/right loops, center figure-eights, bottom side-hooks) before snapping smoothly into their breathing formation grid (`x = baseX + swayX`, `y = baseY + pulseOffset`).
- **Last-Enemies Escalation:** Once `<= 5` enemies remain in a standard wave, remaining units switch into continuous aggressive dive cycles so waves never stall waiting on passive stragglers.

### 3.4 Deluxe Economy, Weapon Tiers, Drops & Space Outpost Shop (`DeluxeShopAndDrops.kt`)
*Active in `DELUXE` mode (`CLASSIC ARCADE` disables drops, shop, and Nova bombs).*

- **Weapon Tiers (`LVL 1 -> LVL 4`):**
  - **LVL 1 (Default):** Single fast Twin-Bolt Laser (`10` dmg).
  - **LVL 2:** Heavy Dual Pulse (`10` dmg x 2 parallel bolts).
  - **LVL 3:** Triple Spread Fan (`10` dmg x 3 bolts at `-10 / 0 / +10 deg`).
  - **LVL 4:** Plasma Overdrive (`12` dmg x 3 plasma cores + `18 u` splash shockwave on impact).
- **Simultaneous Volley Cap (`MAX_SHOTS`):** Starts at `2` active volleys on screen (preserving classic Galaga shot pacing), upgradable via Shop to `4`, `6`, and `8`.
- **In-Wave Collectible Drops (Falling at `115 u/s`):**
  - `CREDIT_CHIP`: `+50` / `+100` / `+250` Credits.
  - `EXTRA_LETTER`: Cycles through uncollected letters of `E-X-T-R-A`. Completing all 5 grants `+1` Extra Life + `+2,000` bonus points and resets the word.
  - `SCORE_X2`: `2x` score multiplier for `12.0 s`.
  - `RAPID_BOOST`: `1.45x` fire cadence for `10.0 s`.
  - `SHIELD_ORB`: Adds `1` Energy Shield charge (max `2` held; blocks next lethal hit cleanly with `1.4 s` blink grace).
  - `MAGNET_PULSE`: Pulls Credits and `E-X-T-R-A` capsules toward the player fighter for `12.0 s`.
  - `WARP_CAPSULE`: Rare drop from Wave 5 onward; collecting skips `+2` standard waves cleanly and awards `+2,500` Warp Bonus.
  - `CURSED_SKULL`: Crimson pulsing skull hazard. Players can **dodge it** OR **shoot it `3` times** to shatter it for a `+500` pts / `+150` Credits jackpot! Catching it triggers a playful `5.0 s` **Mirror Jam** (inverted horizontal steering with clear `"MIRROR JAM!"` HUD alert).
- **Space Outpost Shop (Opens automatically after Waves 4, 8, 12, 16... if `credits >= 150`):**

| Upgrade Item | Tiers / Cap | Credit Cost | Effect |
|---|---|---|---|
| `WEAPON UPGRADE` | LVL `1 -> 4` | `300 / 600 / 1,000` | Advances weapon tier (`Dual -> Spread -> Plasma`) |
| `VOLLEY CAP +2` | `2 -> 4 -> 6 -> 8` | `200 / 450 / 800` | +2 max simultaneous volleys on screen |
| `THRUSTER SPEED` | Tier `0 -> 3` | `180 / 360 / 600` | +12% horizontal thruster agility per tier |
| `ENERGY SHIELD` | Max `2` held | `250` | Adds 1 rechargeable hit-absorbing shield charge |
| `NOVA SMART BOMB` | Max `3` held | `300` | Screen-clearing EMP blast (`120` boss dmg, clears enemy fire) |
| `EXTRA STARFIGHTER` | Max `5` lives | `900` | +1 reserve starfighter life |

### 3.5 Space Sectors, Bonus Rounds & 4 Mothership Bosses (`SectorCatalog.kt`)
Waves progress `1 -> 16` across 4 visual space sectors, then loop endlessly into **Veteran Loop 2+** (`+20%` dive/bullet velocity, `+50%` score multiplier):
1. **Sector 1 (Waves 1-4) - Orion Nebula:**
   - Wave 3: **Challenging Stage #1** (40 non-firing ships across 5 choreographed Bezier squads; `100` pts/hit + `10,000` Perfect `40/40` bonus).
   - Wave 4 Boss: **Dreadnought Carrier** (`420` HP; twin destructible wing plasma pods + pulsing central tractor-wave volley).
2. **Sector 2 (Waves 5-8) - Ceres Asteroid Belt:**
   - Wave 6 (Deluxe): **Meteor Storm #1** (`22 s` high-speed rock dodging & blasting gauntlet with `1-3` HP cracked meteors and golden **Treasure Crates** showering Credits + guaranteed `E-X-T-R-A` letter). *(Classic mode runs Challenging Stage every 4th/3rd classic cadence: Waves 3, 7, 11, 15).*
   - Wave 8 Boss: **Hive Queen Mantis** (`580` HP; sweeping lateral pincer arcs + spawns mini-drone squadrons).
3. **Sector 3 (Waves 9-12) - Crimson Supernova:**
   - Wave 9: **Challenging Stage #2** (`40` faster criss-cross swoopers).
   - Wave 12 Boss: **Siege Cruiser Leviathan** (`740` HP; alternating armored barrier shields + telegraphed vertical plasma beam lane).
4. **Sector 4 (Waves 13-16) - Hyper-Void Citadel:**
   - Wave 15: **Challenging Stage #3** (or **Meteor Storm #2** on Wave 12/14/18: every 6th Deluxe wave alternates Meteor Storm and Challenging Stage on every 3rd wave: `3=Challenge, 6=Meteor, 9=Challenge, 12=Meteor+Boss`? Keep boss waves clean on `4, 8, 12, 16` and bonus rounds cleanly on `3, 6, 9, 14`? Even cleaner: **Waves 3, 9, 15 = Challenging Stage**; **Waves 6, 13, 18 = Meteor Storm**? Better yet, keep the classic 3-wave rhythm cleanly decoupled from 4-wave bosses by using a **5-wave sector cadence** OR keep 4-wave bosses on `4, 8, 12, 16` and place bonus rounds at `3 (Challenge), 6 (Meteor), 10 (Challenge), 14 (Meteor)`! That way no boss wave ever collides with a bonus wave, and every 2-3 standard waves gives a fresh change of pace:
     - Waves `1, 2` Standard -> Wave `3` **Challenging Stage** -> Wave `4` **Sector 1 Boss + Shop**
     - Wave `5` Standard -> Wave `6` **Meteor Storm** -> Wave `7` Standard -> Wave `8` **Sector 2 Boss + Shop**
     - Wave `9` Standard -> Wave `10` **Challenging Stage** -> Wave `11` Standard -> Wave `12` **Sector 3 Boss + Shop**
     - Wave `13` Standard -> Wave `14` **Meteor Storm** -> Wave `15` Standard -> Wave `16` **Sector 4 Boss + Shop -> Loop 2+!**
     - And in `CLASSIC ARCADE`: Waves `3, 7, 11, 15` = **Challenging Stage** with no shop or bosses, matching authentic 1981 pacing!)

### 3.6 Canonical `GamePhase` State Machine, Lives & Save Codec
```text
INTRO ---> READY (Mode Select) ---> PLAYING <---> PAUSED
                                       |
                                       +---> CHALLENGE_SUMMARY ---> PLAYING / SHOP
                                       +---> SHOP (Deluxe) -------> PLAYING
                                       +---> SECTOR_CLEAR --------> PLAYING
                                       +---> GAME_OVER -----------> (PLAY AGAIN / MODE SELECT)
```
- **Lives & Extra Lives:** Starts with `3` lives (cap `5`). Extra `+1` life awarded at `20,000`, `70,000`, and every `+70,000` points thereafter (plus `E-X-T-R-A` letter completion and Shop purchase in Deluxe).
- **Respawn Rule:** On non-shielded single-ship hit (`lives > 0`), enemy projectiles within `160 u` of player spawn clear out, weapon/volley upgrades drop by max `1` step (minimum `LVL 1` / `2` volleys) in Deluxe, and fighter respawns with `2.4 s` blink invulnerability (`respawnInvulnTimer = 2.4f`).
- **Corruption-Safe Persistence (`SwarmSaveCodec.kt`):** Pure-Kotlin string serialization for separate `highScoreDeluxe` and `highScoreClassic`, plus all settings toggles; malformed values fall back safely to clean defaults without crashing.

---

## 4. 16-Bit Art Direction, Asset Manifest & Audio Pipeline

Follow `/Users/guy/dev/android/games/common_ui/ASSET_PIPELINE.md` strictly so all art and sound are 100% original, cohesive, license-safe, and QA-verified before integration.

### 4.1 Visual Asset Direction & Processing (`scripts/process_sprites.py`)
- **Unified Style Prefix (`image-generator` subagents):**
  > `1990s 16-bit Amiga/SNES arcade space shooter pixel art, crisp dark outlines, luminous metallic sci-fi shading, high-contrast silhouettes, strictly NO text, NO letters, NO numbers, NO watermarks, NO UI chrome.`
- **Chroma-Key Rules:** All foreground sprites generated `1:1` on flat solid `#FF00FF` magenta with generous margins, zero floor shadows, explicit top-down vertical orientation (`facing UP` for player fighter/projectiles; `facing DOWN` for enemies, meteors, and bosses), and **strictly no pink or magenta colors anywhere on hulls, wings, or glowing cores** (use cyan, cobalt, emerald, amber-gold, crimson-red, and gunmetal silver).
- **Post-Processing & QA:**
  - `scripts/process_sprites.py` runs via `uv run --no-project --with pillow --with numpy` to perform corner-seeded 4-neighbor BFS flood-fill alpha-cut, enclosed interior cutout pass, 2px magenta edge despill, tight-crop + resize, and dark checkerboard (`#1C1412` / `#2C201C`) contact-sheet rendering.
  - Visually inspect the contact sheet before Phase 3 to guarantee zero uncut magenta pockets and zero clipped wingtips.

### 4.2 Complete Visual Asset Manifest (`app/src/main/assets/`)
- **4 Portrait Space Backdrops (`sprites/bg_*.png`, `576 x 1024`, `0.68x` attenuated brightness + edge vignette, scaled with cover aspect + overlaid with 3-depth procedural twinkling starfield):**
  - `bg_nebula.png` (Orion Nebula deep teal-indigo cosmic clouds)
  - `bg_asteroids.png` (Ceres Asteroid Belt distant amber-slate rings)
  - `bg_supernova.png` (Crimson Supernova glowing horizon embers)
  - `bg_void_citadel.png` (Hyper-Void Citadel dark metallic monolith horizon)
- **Player Starfighter & Shields (`sprites/`):**
  - `ship_player_1.png`, `ship_player_2.png` (Vanguard-7 with thruster flicker frames, `64` h)
  - `ship_captured.png` (crimson-tinted captured fighter silhouette, `56` h)
  - `shield_hex.png` (translucent cyan hexagonal energy barrier)
- **Alien Armada & Morphers (`sprites/`, 2 wing-flap frames each):**
  - `enemy_drone_1.png`, `enemy_drone_2.png` (Vespa Bee Drone, `44` h)
  - `enemy_escort_1.png`, `enemy_escort_2.png` (Mantis Wing Escort, `48` h)
  - `enemy_commander_full_1.png`, `enemy_commander_full_2.png` (Emerald/Cyan Scarab Commander, `56` h)
  - `enemy_commander_dmg_1.png`, `enemy_commander_dmg_2.png` (Crimson/Gold damaged Commander, `56` h)
  - `enemy_dragonfly_1.png`, `enemy_dragonfly_2.png` (Morphed Dragonfly triad, `46` h)
  - `enemy_scorpion_1.png`, `enemy_scorpion_2.png` (Morphed Scorpion triad, `46` h)
- **4 Sector Mothership Bosses (`sprites/`):**
  - `boss_dreadnought.png`, `boss_hive_queen.png`, `boss_leviathan.png`, `boss_overmind.png` (`180-200` w)
- **Meteor Storm, Drops, Projectiles & VFX (`sprites/`):**
  - `meteor_small.png`, `meteor_large.png`, `crate_treasure.png`
  - `drop_credit.png`, `drop_letter_capsule.png`, `drop_shield.png`, `drop_x2.png`, `drop_rapid.png`, `drop_magnet.png`, `drop_warp.png`, `drop_skull.png`
  - `shot_laser.png`, `shot_plasma.png`, `shot_enemy.png`
  - `fx_explosion_1.png`, `fx_explosion_2.png`, `fx_explosion_3.png`
- **Branding, Fonts & System Splash:**
  - `fonts/arcade_ui.fnt` + `fonts/arcade_ui.png` (tabular monospace numerals + UI glyph set)
  - `images/happy_puppy_logo.png` (copied from `/Users/guy/dev/android/common/puppy_logo_w_word.png` for `INTRO` & `ABOUT`)
  - `res/drawable-xxxhdpi/splash_branding_happy_puppy.webp` (`800x320`) + `values/styles.xml` `#0B1020` Android 12+ system splash + adaptive vector launcher icon (`res/mipmap-anydpi-v26/`).

### 4.3 Audio Manifest (`scripts/generate_sfx.py`)
Synthesize all audio as `22050 Hz` 16-bit mono PCM `.wav` files (zero external licensing risk, instant `SoundPool` decode, verified with `ffmpeg -af volumedetect`):
- **24 Peak-Normalized SFX (`-0.7 dB` peak):**
  1. `laser_shot.wav` (crisp retro Galaga pulse; pitch-varied slightly for Dual Fighter/Rapid)
  2. `plasma_shot.wav` (deep heavy spread/plasma burst)
  3. `enemy_dive_warble.wav` (signature Galaga fluttering dive trill)
  4. `enemy_hit.wav` (punchy armor crunch)
  5. `commander_armor_hit.wav` (metallic ricochet ping on Hit 1 of 2-hit Commander)
  6. `explosion_small.wav` (crisp arcade enemy pop)
  7. `explosion_large.wav` (deep booming blast for Commanders/Drops/Dual split)
  8. `boss_explode.wav` (multi-stage mothership detonation)
  9. `tractor_beam_loop.wav` (rising harmonic beam warble; cleanly stopped on pause/destroy)
  10. `ship_captured.wav` (urgent alarm descend when caught in tractor beam)
  11. `ship_rescued_fanfare.wav` (joyful Dual Fighter rescue & dock jingle)
  12. `challenge_start.wav` (upbeat fanfare announcing Challenging Stage / Meteor Storm)
  13. `challenge_perfect.wav` (40/40 Perfect Clear triumph chord)
  14. `meteor_crack.wav` (stony asteroid crunch)
  15. `credit_pickup.wav` (bright coin/chip chime)
  16. `extra_letter.wav` (ascending synth note per `E-X-T-R-A` letter)
  17. `powerup_pickup.wav` (shimmering shield/boost/crate activation chord)
  18. `skull_warning.wav` (low mischievous buzz when a Cursed Skull drops or jams controls)
  19. `skull_shatter.wav` (glass/crystal shatter jackpot chime on 3-hit skull clear)
  20. `nova_bomb.wav` (screen-wide EMP bass sweep)
  21. `shop_buy.wav` (tactile cash-register/upgrade confirm chime)
  22. `extra_life.wav` (classic 1-UP arcade arpeggio)
  23. `player_die.wav` (dramatic retro ship explosion)
  24. `ui_click.wav` (crisp UI button tap)
- **4 Peak-Normalized Music Tracks (`-6.0 dB` peak):**
  1. `music/title_theme.wav` - 100% original heroic 16-bit synth-space anthem
  2. `music/wave_theme.wav` - driving energetic cosmic arcade bassline + arpeggio loop
  3. `music/boss_theme.wav` - high-tempo urgent mothership battle theme
  4. `music/shop_theme.wav` - upbeat funky Amiga Space-Shop synth groove
- **Music Mode Selector in Settings:**
  - `16-Bit Arcade` (Default): Plays `title_theme`, `wave_theme`, `boss_theme`, and `shop_theme`.
  - `Amiga Paula`: Plays `title_theme` and `shop_theme`, switching to **SFX-only** during active waves and boss fights so punchy combat SFX take center stage.
  - `Off`: Mutes all music while keeping SFX independently toggleable.

---

## 5. Controls, Option A Dark-First UI & Accessibility

### 5.1 Portrait Multi-Touch Controls (`SwarmInputController.kt`)
- **Default Layout (`Relative Thumb Drag + Auto-Fire`):**
  - Touching/dragging anywhere in the lower thumb deck (`y = 0..320`) translates horizontal finger deltas `1:1` (clamped to the ship's max thruster velocity) to glide the starfighter cleanly at `y = 160` with zero finger occlusion.
  - Auto-Fire pulses automatically whenever `autoFire == true` (toggled cleanly in Settings for purists who prefer tap/hold fire).
- **Optional Layout (`Classic Arcade Buttons`):**
  - Pointer-isolated `LEFT` and `RIGHT` tactile pads (`>= 74` u wide, `>= 64` u tall) in the lower-left deck, plus a `FIRE` button (`radius = 40` u) in the lower-right deck.
- **Nova Smart Bomb Button:**
  - Pointer-isolated `NOVA` EMP button (`>= 56` u diameter) displayed in the lower-right corner whenever `novaBombs > 0` in Deluxe Mode so triggering a smart bomb never interrupts steering.
- **Hardware Keyboard Support:** Left/Right arrows or `A`/`D` move, `Space`/`Z` fire, `X`/`Shift` Nova Bomb, `P`/`Esc`/Android `BACK` pause/resume cleanly.

### 5.2 HappyPuppyApps Option A Dark-First UI & Modals (`SwarmHudAndModals.kt`)
Follow `/Users/guy/dev/android/games/common_ui/STANDARDS.md`:
- **Shared Palette Tokens:**
  - `bg_canvas = #0B1020`, `surface_hud = #11182C` (95% alpha), `surface_card_elevated = #18223D`, `border_subtle = #2B3A5C`, `scrim_modal = #070B16` (72% alpha), `text_primary = #F8FAFC`, `text_secondary = #94A3B8`, `accent_primary = #22D3EE`, `accent_warn = #F59E0B`, `accent_danger = #FB7185`, `accent_success = #34D399`.
- **Automated WCAG Contrast Verification:** `ThemeContrastTest.kt` asserts `>= 4.5:1` contrast for all text/background pairs and `>= 3.0:1` for UI accents.
- **Top HUD Bar (`68` u height):** Tabular numerals for `SCORE`, `HI`, `WAVE`, `CREDITS` + mini `E-X-T-R-A` lit progress strip (Deluxe), active Shield/x2/Rapid timer pills, Lives mini-ships (`<= 5`), and `>= 48` u `PAUSE` button.
- **Title Launch Card (`READY`):**
  - 2-option mode toggle (`DELUXE` vs `CLASSIC ARCADE`) showing per-mode High Score and quick rules summary.
  - Primary **`LAUNCH SORTIE`** CTA + **`SETTINGS`** + **`HOW TO PLAY`** (1 concise card explaining Tractor Beam -> Dual Fighter rescue, `E-X-T-R-A` letters, and Space Outpost Shop).
- **Space Outpost Shop Modal (`SHOP`, Deluxe):**
  - Option A grouped dark cards displaying current Credits, 6 upgrade cards with cost/tier pips and clear disabled styling when unaffordable, and **`NEXT SECTOR`** primary CTA.
- **Pause, Challenge/Meteor Summary, Sector Clear & Game Over Modals:**
  - Centered `radius_lg = 16`, `maxWidth = 420`, `24` inner padding over `72%` dark scrim, consuming 100% of pointer events with zero passthrough.
  - Auto-pause on Android `onPause()` / `ApplicationAdapter.pause()` and `BACK` key, immediately silencing `tractor_beam_loop.wav` and BGM.
- **Settings Screen (Option A Grouped Cards - Every Toggle Wired):**
  1. **Audio & Feedback:** Sound Effects (`On/Off`), Music Mode (`16-Bit Arcade` / `Amiga Paula` / `Off`), Haptics (`On/Off`).
  2. **Controls & Gameplay:** Control Layout (`Drag` / `Buttons`), Auto-Fire (`On` / `Off`).
  3. **Accessibility:** Reduced Motion / Screen Shake (`Off` / `On`, OR'd with system `ANIMATOR_DURATION_SCALE == 0`).
  4. **Data & About:** Reset High Scores (guarded by confirmation dialog with **`Cancel`** safe default) and **About Galaxy Swarm** (`versionName (versionCode)`, Happy Puppy badge, `"Offline-first - No data collected"`, MIT License info).
- **Splash & Studio Intro (`StartupSplashController.kt`):**
  - Android 12+ system splash (`#0B1020`, vector icon, `splash_branding_happy_puppy.webp`), transitioning cleanly into the `~1.1 s` tap-to-skip Happy Puppy Presents + Galaxy Swarm emblem intro.

---

## 6. Kotlin + libGDX Architecture & Exact File Layout

```text
/Users/guy/dev/android/games/galaxy-swarm/
├── AGENTS.md
├── CLAUDE.md -> AGENTS.md
├── LICENSE                                  # MIT License (Copyright (c) 2026 guyguy2)
├── README.md
├── build.gradle.kts
├── settings.gradle.kts
├── gradle.properties
├── gradle/
│   └── gradle-daemon-jvm.properties         # Toolchain pinned to JDK 21
├── screenshots/                             # Verified Pixel_10 emulator captures
├── scripts/
│   ├── process_sprites.py                   # Alpha-cut, interior cutout, 2px despill, contact sheet
│   └── generate_sfx.py                      # 24 SFX + 4 music WAV synthesis + volumedetect audit
└── app/
    ├── build.gradle.kts                     # libGDX 1.14.2, targetSdk = 36, copyAndroidNatives, R8
    ├── proguard-rules.pro
    └── src/
        ├── main/
        │   ├── AndroidManifest.xml          # sensorPortrait, exported launcher, zero INTERNET perm
        │   ├── assets/
        │   │   ├── fonts/                   # arcade_ui.fnt + arcade_ui.png
        │   │   ├── images/                  # happy_puppy_logo.png
        │   │   ├── music/                   # title_theme, wave_theme, boss_theme, shop_theme
        │   │   ├── sfx/                     # 24 peak-normalized WAV SFX
        │   │   └── sprites/                 # Backdrops, ships, enemies, bosses, drops, meteors, VFX
        │   ├── res/                         # Adaptive launcher icon + #0B1020 splash theme + strings.xml
        │   └── java/com/happypuppy/galaxyswarm/
        │       ├── AndroidLauncher.kt       # Splash hold, edge-to-edge dark bars, ANIMATOR_DURATION_SCALE
        │       ├── GalaxySwarmGdxGame.kt      # Thin ApplicationAdapter, ExtendViewport(540, 960), lifecycle
        │       ├── sim/                     # 100% PURE KOTLIN (zero android.* / com.badlogic.gdx.* imports)
        │       │   ├── SwarmModels.kt       # GameMode, GamePhase, EnemyType, DropType, Event, HudState
        │       │   ├── SectorCatalog.kt     # 4 sectors, wave cadence, Loop 2+ scaling, 4 boss configs
        │       │   ├── SplinePaths.kt       # Deterministic cubic Bezier entry & challenge stage splines
        │       │   ├── FighterController.kt # Horizontal drag/pad motion, weapon volleys, Dual Fighter
        │       │   ├── TractorBeamSystem.kt # Beam descent, capture, diving vs parked rescue, friendly fire
        │       │   ├── FormationAndWaveAi.kt # 40-ship grid, escort dives, Dragonfly/Scorpion morphing
        │       │   ├── DeluxeShopAndDrops.kt # Credits, E-X-T-R-A, Cursed Skull, Warp, Space Outpost Shop
        │       │   ├── SwarmSimulation.kt   # Core 60 Hz collision, Meteor Storm, bosses, extra lives
        │       │   ├── SwarmEngine.kt       # Fixed-timestep accumulator + event buffer + HUD snapshot
        │       │   └── SwarmSaveCodec.kt    # Corruption-safe high score & settings persistence codec
        │       ├── render/
        │       │   ├── SwarmSprites.kt      # Texture loader & centralized dispose()
        │       │   ├── StarfieldRenderer.kt # Cover-aspect sector backdrop + 3-layer twinkling starfield
        │       │   └── SwarmRenderer.kt     # Painter's order, tractor beam glow, pooled explosions, GL_BLEND
        │       ├── input/
        │       │   └── SwarmInputController.kt # Relative thumb drag, Classic buttons, Nova tap, keyboard
        │       ├── audio/
        │       │   └── SwarmAudioController.kt # Cooldown SFX pool, tractor beam loop, 3 music modes, haptics
        │       ├── ui/
        │       │   ├── GameUiPrimitives.kt  # Option A dark-first HUD bar, modal cards, buttons, hit-testing
        │       │   ├── StartupSplashController.kt # Tap-to-skip Happy Puppy intro controller
        │       │   └── SwarmHudAndModals.kt # HUD, Mode Select Title, Shop, Challenge Summary, Pause, Settings, About
        │       └── data/
        │           └── GameRepository.kt    # Local Preferences (Deluxe/Classic scores, music mode, toggles)
        └── test/java/com/happypuppy/galaxyswarm/sim/
            ├── FighterAndTractorBeamTest.kt # Capture, diving rescue -> Dual Fighter, parked/friendly-fire, downgrade
            ├── FormationAndMorphTest.kt     # 40-ship Bezier entry, Escort 400/800/1600 combos, Dragonfly/Scorpion
            ├── DeluxeShopAndDropsTest.kt    # Shop costs/caps, E-X-T-R-A 1-UP, Cursed Skull shatter vs Mirror Jam, Warp
            ├── ChallengeAndMeteorStormTest.kt # 40/40 Perfect Bonus, Meteor Storm crates, Classic vs Deluxe cadence
            ├── BossAndSimulationTest.kt     # All 4 Sector Bosses, Loop 2+, Nova bomb, extra lives, save codec
            └── ThemeContrastTest.kt         # WCAG >= 4.5:1 text & >= 3.0:1 UI accent contrast assertions
```

---

## 7. Phased Implementation & Verification Plan

### Phase 1: Repository Scaffold, Pure-Kotlin Simulation & JVM Tests
1. Create `/Users/guy/dev/android/games/galaxy-swarm/` with Gradle `9.9.2` / AGP `9.5.2` / libGDX `1.14.2` config (`targetSdk = 36`, `copyAndroidNatives`, `useLegacyPackaging = false`, `proguard-rules.pro`, `gradle-daemon-jvm.properties` JDK 21), `AGENTS.md`, `CLAUDE.md -> AGENTS.md`, MIT `LICENSE`, and sync shared skills.
2. Implement all `sim/` modules (`SwarmModels.kt`, `SectorCatalog.kt`, `SplinePaths.kt`, `FighterController.kt`, `TractorBeamSystem.kt`, `FormationAndWaveAi.kt`, `DeluxeShopAndDrops.kt`, `SwarmSimulation.kt`, `SwarmEngine.kt`, `SwarmSaveCodec.kt`) with zero Android/libGDX imports.
3. Write `>= 35` deterministic JVM unit tests verifying Tractor Beam capture/rescue/friendly-fire/Dual Fighter downgrade, 40-enemy Bezier formation entry & Escort combos (`400/800/1600`), mid-dive Dragonfly/Scorpion morphing, Classic vs Deluxe rulesets, Space Outpost Shop upgrades & caps, `E-X-T-R-A` 1-UP, Cursed Skull 3-hit shatter vs Mirror Jam, Challenging Stage 40/40 Perfect Bonus, Meteor Storm crates, 4 Sector Bosses + Loop 2+, corruption-safe save codec, and WCAG contrast ratios.

### Phase 2: Custom 16-Bit Art, Contact-Sheet QA & Normalized Audio
1. Launch parallel `image-generator` subagents using the unified 16-bit Amiga/SNES space shooter prefix to generate the 4 sector backdrops, player/captured ships, shield overlay, all alien armada & morpher animation frames, 4 mothership bosses, meteors/crates, drops, projectiles, and explosion frames.
2. Run `scripts/process_sprites.py` for BFS alpha-cut, interior cutout, 2px magenta despill, tight-crop/resize, and dark checkerboard contact-sheet generation; visually inspect the contact sheet and regenerate any sprite with artifacts or clipped wingtips.
3. Copy `/Users/guy/dev/android/common/puppy_logo_w_word.png` to `assets/images/happy_puppy_logo.png` and wire `arcade_ui.fnt/.png` plus adaptive launcher and `#0B1020` splash resources.
4. Run `scripts/generate_sfx.py` to synthesize all `24` SFX (`-0.7 dB` peak) and `4` music tracks (`-6.0 dB` peak) and verify loudness on every file via `ffmpeg -af volumedetect`.

### Phase 3: Rendering, Multi-Touch Controls, Audio & Option A UI
1. Implement `SwarmSprites.kt`, `StarfieldRenderer.kt` (cover-aspect backdrops + 3-depth parallax starfield), and `SwarmRenderer.kt` (strict painter's order, tractor beam glow, pooled particles/shots, `GL_BLEND` hygiene, zero per-frame allocations).
2. Implement `SwarmInputController.kt` (1:1 relative thumb drag, Classic buttons toggle, pointer-isolated Nova trigger, hardware keyboard) and `SwarmAudioController.kt` (cooldown-throttled SFX, `tractor_beam_loop` lifecycle, `16-Bit Arcade` / `Amiga Paula` / `Off` music modes, haptics, `reducedMotion` screen shake).
3. Implement `GameUiPrimitives.kt`, `StartupSplashController.kt`, `SwarmHudAndModals.kt`, `GameRepository.kt`, `GalaxySwarmGdxGame.kt`, and `AndroidLauncher.kt`.

### Phase 4: Full Verification Gate, `Pixel_10` Smoke Test & Local Commit
1. Run full Gradle verification:
   ```bash
   JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" \
     ./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleRelease
   ```
2. Verify `16 KB` ELF page alignment (`align 2**14` or `2**16`) on all `lib/arm64-v8a/*.so` and `x86_64` entries inside `app-release.apk` via `llvm-objdump -p`.
3. Install and smoke-test `app-release.apk` on `Pixel_10` (`-s emulator-5564`):
   - Measure cold start via `am start -W`.
   - Exercise Title (`DELUXE` vs `CLASSIC ARCADE`), live wave combat + Tractor Beam / Dual Fighter rescue, Space Outpost Shop, Challenging Stage / Meteor Storm, Boss encounter, Pause/Resume + `HOME` auto-pause, Settings (`Amiga Paula` mode + Drag/Buttons layout switch + Reduced Motion), and About screen.
   - Confirm clean `logcat` (zero crashes/ANRs/OpenGL errors) and capture verified screenshots into `screenshots/`.
4. Write `README.md` with screenshot gallery, Galaga & Deluxe Galaga heritage summary, architecture tree, and `[MIT](LICENSE)` link, then initialize local git and commit verified changes cleanly on `main` (never push to remote or publish to Google Play without explicit approval).
