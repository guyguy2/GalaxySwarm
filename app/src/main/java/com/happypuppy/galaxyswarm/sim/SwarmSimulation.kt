package com.happypuppy.galaxyswarm.sim

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Pure-Kotlin core 60 Hz simulation driving all modes, waves, bosses, Meteor Storm,
 * Tractor Beam, Dual Fighter, drops, scoring, extra lives, and shop transitions.
 * Zero android.* or com.badlogic.gdx.* imports.
 */
class SwarmSimulation(
    seed: Long = 0x5A7A_5EA2_1981_1995L,
) {
    val rng = SplitMix64(seed)
    val fighter = FighterController()
    val tractorBeam = TractorBeamSystem()
    val formationAi = FormationAndWaveAi()

    var mode: GameMode = GameMode.DELUXE
        private set
    var phase: GamePhase = GamePhase.READY
        private set

    val player = PlayerState()
    val captured = CapturedFighter()
    val enemies = mutableListOf<EnemyUnit>()
    val playerShots = mutableListOf<PlayerShot>()
    val enemyShots = mutableListOf<EnemyShot>()
    val meteors = mutableListOf<MeteorEntity>()
    val drops = mutableListOf<DropEntity>()
    val explosions = mutableListOf<ExplosionFx>()
    val floatingTexts = mutableListOf<FloatingText>()

    var boss: BossState? = null
        private set

    var score: Int = 0
        private set
    var highScoreDeluxe: Int = 0
    var highScoreClassic: Int = 0
    var isNewBest: Boolean = false
        private set

    var waveNumber: Int = 1
        private set
    var currentWaveSpec: WaveSpec = SectorCatalog.waveSpecFor(1, GameMode.DELUXE)
        private set
    var waveTime: Float = 0f
        private set
    var bannerText: String = ""
        private set
    var bannerTimer: Float = 0f
        private set

    var meteorStormTimer: Float = 0f
    var meteorSpawnCooldown: Float = 0.35f
    var stormCratesBroken: Int = 0
    var stormCreditsEarned: Int = 0

    var challengeHits: Int = 0
    var challengeTargetsTotal: Int = 40
    var lastChallengeSummary: ChallengeSummary? = null

    var novaFlashTimer: Float = 0f
    var pendingEvents = mutableListOf<SimEvent>()
    var visibleTopY: Float = SwarmConstants.WORLD_H
    var hudCeilingY: Float = SwarmConstants.HUD_BOTTOM_Y

    private var entityIdCounter: Int = 1
    private var nextExtraLifeThreshold: Int = SwarmConstants.FIRST_EXTRA_LIFE_SCORE
    private var clearedWaveNumber: Int = 0
    private var waveClearedPendingAdvance: Boolean = false
    private var waveAdvanceDelayTimer: Float = 0f
    private var cachedShopOffers: List<ShopItemOffer> = emptyList()
    private var shopOffersDirty: Boolean = true

    private fun nextId(): Int = entityIdCounter++

    fun currentHighScore(): Int = if (mode == GameMode.DELUXE) highScoreDeluxe else highScoreClassic

    fun startNewRun(selectedMode: GameMode, startWave: Int = 1) {
        mode = selectedMode
        score = 0
        isNewBest = false
        nextExtraLifeThreshold = SwarmConstants.FIRST_EXTRA_LIFE_SCORE

        player.x = SwarmConstants.WORLD_W * 0.5f
        player.y = SwarmConstants.PLAYER_Y
        player.alive = true
        player.lives = SwarmConstants.INITIAL_LIVES
        player.isDualFighter = false
        player.weaponLevel = 1
        player.volleyCap = 2
        player.thrusterTier = 0
        player.shieldCharges = 0
        player.novaBombs = 0
        player.credits = 0
        player.extraLettersMask = 0
        player.scoreX2Timer = 0f
        player.rapidBoostTimer = 0f
        player.magnetTimer = 0f
        player.mirrorJamTimer = 0f
        player.respawnTimer = 0f
        player.respawnInvulnTimer = 1.2f
        player.fireCooldownTimer = 0f
        player.muzzleFlashTimer = 0f

        captured.state = CapturedShipState.NONE
        captured.commanderId = -1
        captured.pendingRejoinNextWave = false

        lastChallengeSummary = null
        explosions.clear()
        floatingTexts.clear()
        novaFlashTimer = 0f
        phase = GamePhase.PLAYING

        beginWave(startWave.coerceAtLeast(1))
    }

    fun beginWave(wave: Int) {
        waveNumber = wave.coerceAtLeast(1)
        currentWaveSpec = SectorCatalog.waveSpecFor(waveNumber, mode)
        waveTime = 0f
        waveClearedPendingAdvance = false
        waveAdvanceDelayTimer = 0f
        enemies.clear()
        playerShots.clear()
        enemyShots.clear()
        meteors.clear()
        drops.clear()
        boss = null

        tractorBeam.stopBeamAudioIfNeeded(pendingEvents)
        tractorBeam.resetForWave(firstAttemptSoon = true)

        if (captured.state != CapturedShipState.NONE) {
            captured.state = CapturedShipState.NONE
            captured.commanderId = -1
            captured.stateTimer = 0f
            captured.pendingRejoinNextWave = true
        }

        bannerText = currentWaveSpec.titleBanner
        bannerTimer = 2.1f

        when (currentWaveSpec.kind) {
            WaveKind.STANDARD -> {
                formationAi.spawnStandardWave(waveNumber, enemies, captured, rng, ::nextId, spawnTopY = visibleTopY)
            }
            WaveKind.CHALLENGE -> {
                challengeHits = 0
                challengeTargetsTotal = 40
                formationAi.spawnChallengeWave(enemies, ::nextId, spawnTopY = visibleTopY)
                pendingEvents.add(SimEvent.ChallengeStart)
            }
            WaveKind.METEOR_STORM -> {
                meteorStormTimer = SwarmConstants.METEOR_STORM_DURATION
                meteorSpawnCooldown = 0.25f
                stormCratesBroken = 0
                stormCreditsEarned = 0
                challengeHits = 0
                pendingEvents.add(SimEvent.ChallengeStart)
            }
            WaveKind.BOSS -> {
                spawnBoss(currentWaveSpec)
            }
        }
    }

    private fun spawnBoss(spec: WaveSpec) {
        val pods = mutableListOf<BossPod>()
        if (spec.sector.bossType == BossType.DREADNOUGHT_CARRIER) {
            pods.add(BossPod(nextId(), offsetX = -62f, offsetY = -14f, hp = 80, maxHp = 80))
            pods.add(BossPod(nextId(), offsetX = 62f, offsetY = -14f, hp = 80, maxHp = 80))
        }
        boss = BossState(
            type = spec.sector.bossType,
            name = spec.sector.bossName,
            x = SwarmConstants.WORLD_W * 0.5f,
            y = maxOf(SwarmConstants.WORLD_H, visibleTopY) + 80f,
            targetY = 740f,
            hp = spec.bossHp,
            maxHp = spec.bossHp,
            pods = pods,
        )
    }

    fun step(input: SimInput, dt: Float) {
        if (phase != GamePhase.PLAYING) return

        waveTime += dt
        if (bannerTimer > 0f) bannerTimer = (bannerTimer - dt).coerceAtLeast(0f)
        if (novaFlashTimer > 0f) novaFlashTimer = (novaFlashTimer - dt).coerceAtLeast(0f)

        // Update player movement & firing
        fighter.updatePlayer(
            player = player,
            mode = mode,
            input = input,
            shots = playerShots,
            enemyShots = enemyShots,
            events = pendingEvents,
            nextId = ::nextId,
            dt = dt,
        )

        // Nova Smart Bomb trigger (Deluxe mode)
        if (input.triggerNova) {
            triggerNovaBomb()
        }

        // Update player projectiles & enemy projectiles
        updateProjectiles(dt)

        // Wave-specific AI & entity updates
        when (currentWaveSpec.kind) {
            WaveKind.STANDARD -> stepStandardWave(dt)
            WaveKind.CHALLENGE -> stepChallengeWave(dt)
            WaveKind.METEOR_STORM -> stepMeteorStorm(dt)
            WaveKind.BOSS -> stepBossWave(dt)
        }

        // Collectible drops
        DeluxeShopAndDrops.updateDrops(drops, player, dt)
        if (resolveDropPickups()) {
            updateVfx(dt)
            return
        }

        // Collisions: player shots vs enemies / bosses / meteors / skulls / captured ship
        resolvePlayerShotCollisions()

        // Collisions: enemy shots & bodies vs player
        resolvePlayerHazardCollisions()

        // Decay explosions & floating texts
        updateVfx(dt)
    }

    private fun stepStandardWave(dt: Float) {
        formationAi.updateStandardEnemies(
            waveNumber = waveNumber,
            waveTime = waveTime,
            velocityScale = currentWaveSpec.velocityScale,
            player = player,
            enemies = enemies,
            enemyShots = enemyShots,
            captured = captured,
            rng = rng,
            events = pendingEvents,
            nextId = ::nextId,
            dt = dt,
            spawnTopY = visibleTopY,
        )

        val captureGameOver = tractorBeam.update(
            player = player,
            enemies = enemies,
            captured = captured,
            waveTime = waveTime,
            velocityScale = currentWaveSpec.velocityScale,
            events = pendingEvents,
            onAwardScore = { pts, x, y, txt, accent -> awardScore(pts, x, y, txt, accent) },
            dt = dt,
        )
        if (captureGameOver) {
            triggerGameOver()
            return
        }

        var anyAlive = false
        for (i in enemies.indices) {
            if (enemies[i].alive) {
                anyAlive = true
                break
            }
        }
        val rescueBusy = captured.state == CapturedShipState.RESCUE_DESCENDING ||
            captured.state == CapturedShipState.BEING_PULLED ||
            captured.state == CapturedShipState.ROGUE_DESCENDING
        if (!anyAlive && !rescueBusy) {
            if (!waveClearedPendingAdvance) {
                waveClearedPendingAdvance = true
                waveAdvanceDelayTimer = 0.85f
            } else {
                waveAdvanceDelayTimer -= dt
                if (waveAdvanceDelayTimer <= 0f) {
                    onWaveCompleted()
                }
            }
        }
    }

    private fun stepChallengeWave(dt: Float) {
        val finished = formationAi.updateChallengeEnemies(currentWaveSpec.velocityScale, enemies, dt, spawnTopY = visibleTopY)
        if (finished) {
            val isPerfect = challengeHits >= challengeTargetsTotal
            val bonus = challengeHits * 100 + if (isPerfect) 10_000 else 0
            if (isPerfect) {
                awardScore(10_000, SwarmConstants.WORLD_W * 0.5f, 520f, "PERFECT +10000!", true)
                pendingEvents.add(SimEvent.ChallengePerfect)
            }
            lastChallengeSummary = ChallengeSummary(
                waveNumber = waveNumber,
                isMeteorStorm = false,
                hits = challengeHits,
                totalTargets = challengeTargetsTotal,
                cratesBroken = 0,
                creditsEarned = 0,
                bonusPoints = bonus,
                isPerfect = isPerfect,
            )
            clearedWaveNumber = waveNumber
            phase = GamePhase.CHALLENGE_SUMMARY
        }
    }

    private fun stepMeteorStorm(dt: Float) {
        meteorStormTimer = (meteorStormTimer - dt).coerceAtLeast(0f)
        meteorSpawnCooldown -= dt
        if (meteorSpawnCooldown <= 0f && meteorStormTimer > 1.2f) {
            spawnStormObject()
            meteorSpawnCooldown = 0.34f + rng.nextFloat() * 0.24f
        }

        var i = meteors.lastIndex
        while (i >= 0) {
            val m = meteors[i]
            if (!m.alive) {
                meteors.removeAt(i)
                i--
                continue
            }
            if (m.hitFlashTimer > 0f) m.hitFlashTimer = (m.hitFlashTimer - dt).coerceAtLeast(0f)
            m.x += m.vx * dt
            m.y += m.vy * dt
            m.rotationDeg = (m.rotationDeg + m.rotSpeedDeg * dt) % 360f
            if (m.y < -60f) {
                meteors.removeAt(i)
            }
            i--
        }

        if (meteorStormTimer <= 0f && meteors.isEmpty()) {
            lastChallengeSummary = ChallengeSummary(
                waveNumber = waveNumber,
                isMeteorStorm = true,
                hits = challengeHits,
                totalTargets = challengeHits,
                cratesBroken = stormCratesBroken,
                creditsEarned = stormCreditsEarned,
                bonusPoints = challengeHits * 100,
                isPerfect = stormCratesBroken >= 3,
            )
            clearedWaveNumber = waveNumber
            phase = GamePhase.CHALLENGE_SUMMARY
        }
    }

    private fun spawnStormObject() {
        val isCrate = rng.nextFloat() < 0.16f
        val isLarge = !isCrate && rng.nextFloat() < 0.38f
        val hp = when {
            isCrate -> 2
            isLarge -> 3
            else -> 1
        }
        val radius = when {
            isCrate -> 22f
            isLarge -> 28f
            else -> 18f
        }
        val vy = -(185f + rng.nextFloat() * 95f) * currentWaveSpec.velocityScale
        val vx = rng.nextRange(-38f, 38f)
        meteors.add(
            MeteorEntity(
                id = nextId(),
                x = rng.nextRange(42f, SwarmConstants.WORLD_W - 42f),
                y = maxOf(SwarmConstants.WORLD_H, visibleTopY) + 36f,
                vx = vx,
                vy = vy,
                radius = radius,
                hp = hp,
                maxHp = hp,
                isTreasureCrate = isCrate,
                rotSpeedDeg = if (isCrate) 18f else rng.nextRange(-80f, 80f),
            ),
        )
    }

    private fun stepBossWave(dt: Float) {
        val b = boss ?: return
        if (!b.alive) {
            if (!waveClearedPendingAdvance) {
                waveClearedPendingAdvance = true
                waveAdvanceDelayTimer = 1.2f
            } else {
                waveAdvanceDelayTimer -= dt
                if (waveAdvanceDelayTimer <= 0f) {
                    clearedWaveNumber = waveNumber
                    val creditsReward = if (mode == GameMode.DELUXE) 300 else 0
                    if (creditsReward > 0) player.credits += creditsReward
                    if (DeluxeShopAndDrops.shouldOpenShop(mode, clearedWaveNumber, player.credits)) {
                        shopOffersDirty = true
                        phase = GamePhase.SHOP
                    } else {
                        phase = GamePhase.SECTOR_CLEAR
                    }
                }
            }
            return
        }

        if (b.hitFlashTimer > 0f) b.hitFlashTimer = (b.hitFlashTimer - dt).coerceAtLeast(0f)
        for (i in b.pods.indices) {
            if (b.pods[i].hitFlashTimer > 0f) {
                b.pods[i].hitFlashTimer = (b.pods[i].hitFlashTimer - dt).coerceAtLeast(0f)
            }
        }

        // Entry descent
        if (!b.hasEntered) {
            if (b.y > b.targetY) {
                b.y = (b.y - 140f * dt).coerceAtLeast(b.targetY)
                if (b.y <= b.targetY) b.hasEntered = true
                return
            }
            b.hasEntered = true
        }

        val speedMul = currentWaveSpec.velocityScale * (if (b.hp * 2 <= b.maxHp) 1.25f else 1f)
        b.movePhase += dt * 1.1f * speedMul
        b.x = SwarmConstants.WORLD_W * 0.5f + sin(b.movePhase) * 145f

        b.fireTimer -= dt
        b.secondaryTimer -= dt

        when (b.type) {
            BossType.DREADNOUGHT_CARRIER -> {
                if (b.fireTimer <= 0f) {
                    fireBossSpread(b.x, b.y - 44f, count = 3, spreadDeg = 28f, speed = 240f * speedMul)
                    b.fireTimer = 1.35f
                }
                if (b.secondaryTimer <= 0f) {
                    for (pod in b.pods) {
                        if (pod.alive) {
                            fireAimedBossShot(b.x + pod.offsetX, b.y + pod.offsetY, 230f * speedMul)
                        }
                    }
                    b.secondaryTimer = 2.1f
                }
            }
            BossType.HIVE_QUEEN_MANTIS -> {
                b.y = b.targetY + sin(b.movePhase * 1.8f) * 28f
                if (b.fireTimer <= 0f) {
                    fireBossSpread(b.x, b.y - 42f, count = 4, spreadDeg = 38f, speed = 250f * speedMul)
                    b.fireTimer = 1.2f
                }
                if (b.secondaryTimer <= 0f) {
                    var aliveMinions = 0
                    for (ei in enemies.indices) {
                        if (enemies[ei].alive) aliveMinions++
                    }
                    if (aliveMinions < 4) {
                        for (dx in floatArrayOf(-54f, 54f)) {
                            enemies.add(
                                EnemyUnit(
                                    id = nextId(),
                                    type = EnemyType.DRONE,
                                    slotIndex = 20,
                                    squadIndex = 0,
                                    orderInSquad = 0,
                                    hp = 1,
                                    maxHp = 1,
                                    state = EnemyState.DIVING,
                                    x = (b.x + dx).coerceIn(32f, SwarmConstants.WORLD_W - 32f),
                                    y = b.y - 36f,
                                    diveStartX = b.x + dx,
                                    diveStartY = b.y - 36f,
                                    diveTargetX = player.x,
                                    diveDuration = 2.2f,
                                    diveSwaySign = if (dx < 0f) -1f else 1f,
                                ),
                            )
                        }
                    }
                    b.secondaryTimer = 4.2f
                }
            }
            BossType.SIEGE_CRUISER_LEVIATHAN -> {
                b.barrierTimer -= dt
                if (b.barrierTimer <= 0f) {
                    b.barrierActive = !b.barrierActive
                    b.barrierTimer = if (b.barrierActive) 2.4f else 4.2f
                }
                if (b.beamTelegraphTimer > 0f) {
                    b.beamTelegraphTimer -= dt
                    if (b.beamTelegraphTimer <= 0f) {
                        b.beamActiveTimer = 1.0f
                    }
                } else if (b.beamActiveTimer > 0f) {
                    b.beamActiveTimer -= dt
                    if (player.alive && abs(player.x - b.beamX) <= 28f) {
                        val gameOver = fighter.applyPlayerHit(player, mode, enemyShots, explosions, pendingEvents)
                        if (gameOver) {
                            triggerGameOver()
                            return
                        }
                    }
                } else if (b.secondaryTimer <= 0f) {
                    b.beamX = player.x.coerceIn(48f, SwarmConstants.WORLD_W - 48f)
                    b.beamTelegraphTimer = 0.85f
                    b.secondaryTimer = 4.4f
                }
                if (b.fireTimer <= 0f) {
                    fireBossSpread(b.x, b.y - 44f, count = 3, spreadDeg = 24f, speed = 255f * speedMul)
                    b.fireTimer = 1.4f
                }
            }
            BossType.OVERMIND_CORE -> {
                if (b.fireTimer <= 0f) {
                    val count = if (b.hp * 2 <= b.maxHp) 7 else 5
                    fireBossSpread(b.x, b.y - 46f, count = count, spreadDeg = 64f, speed = 265f * speedMul)
                    b.fireTimer = if (b.hp * 2 <= b.maxHp) 0.95f else 1.25f
                }
                if (b.secondaryTimer <= 0f) {
                    fireAimedBossShot(b.x - 38f, b.y - 26f, 275f * speedMul)
                    fireAimedBossShot(b.x + 38f, b.y - 26f, 275f * speedMul)
                    b.secondaryTimer = 1.85f
                }
            }
        }

        // Update mini-swarm drones spawned by Hive Queen
        if (enemies.isNotEmpty()) {
            formationAi.updateStandardEnemies(
                waveNumber = waveNumber,
                waveTime = waveTime,
                velocityScale = currentWaveSpec.velocityScale,
                player = player,
                enemies = enemies,
                enemyShots = enemyShots,
                captured = captured,
                rng = rng,
                events = pendingEvents,
                nextId = ::nextId,
                dt = dt,
                spawnTopY = visibleTopY,
            )
        }
    }

    private fun fireBossSpread(ox: Float, oy: Float, count: Int, spreadDeg: Float, speed: Float) {
        val half = (count - 1) * 0.5f
        for (i in 0 until count) {
            val angleDeg = (i - half) * (spreadDeg / maxOf(1f, half))
            val rad = angleDeg * (PI.toFloat() / 180f)
            enemyShots.add(
                EnemyShot(
                    x = ox,
                    y = oy,
                    vx = sin(rad) * speed,
                    vy = -cos(rad) * speed,
                ),
            )
        }
    }

    private fun fireAimedBossShot(ox: Float, oy: Float, speed: Float) {
        val dx = player.x - ox
        val dy = (player.y - oy).coerceAtMost(-40f)
        val dist = hypot(dx, dy).coerceAtLeast(1f)
        enemyShots.add(EnemyShot(ox, oy, (dx / dist) * speed, (dy / dist) * speed))
    }

    private fun updateProjectiles(dt: Float) {
        val playerShotCeiling = maxOf(SwarmConstants.HUD_BOTTOM_Y, hudCeilingY) + 20f
        var pi = playerShots.lastIndex
        while (pi >= 0) {
            val s = playerShots[pi]
            if (!s.alive) {
                playerShots.removeAt(pi)
                pi--
                continue
            }
            s.x += s.vx * dt
            s.y += s.vy * dt
            if (s.y > playerShotCeiling || s.x < -20f || s.x > SwarmConstants.WORLD_W + 20f) {
                playerShots.removeAt(pi)
            }
            pi--
        }

        val enemyShotTop = maxOf(SwarmConstants.WORLD_H, visibleTopY) + 30f
        var ei = enemyShots.lastIndex
        while (ei >= 0) {
            val s = enemyShots[ei]
            if (!s.alive) {
                enemyShots.removeAt(ei)
                ei--
                continue
            }
            s.x += s.vx * dt
            s.y += s.vy * dt
            if (s.y < -20f || s.y > enemyShotTop || s.x < -30f || s.x > SwarmConstants.WORLD_W + 30f) {
                enemyShots.removeAt(ei)
            }
            ei--
        }
    }

    private fun resolveDropPickups(): Boolean {
        if (!player.alive) return false
        for (i in drops.indices) {
            val d = drops[i]
            if (!d.alive) continue
            if (fighter.overlapsPlayerHull(player, d.x, d.y, 16f, 16f)) {
                d.alive = false
                if (applyDropPickup(d)) return true
            }
        }
        return false
    }

    private fun applyDropPickup(d: DropEntity): Boolean {
        when (d.type) {
            DropType.CREDIT_50 -> {
                player.credits += 50
                stormCreditsEarned += 50
                awardScore(50, d.x, d.y, "+50 CR", false)
                pendingEvents.add(SimEvent.CreditPickup)
            }
            DropType.CREDIT_100 -> {
                player.credits += 100
                stormCreditsEarned += 100
                awardScore(100, d.x, d.y, "+100 CR", false)
                pendingEvents.add(SimEvent.CreditPickup)
            }
            DropType.CREDIT_250 -> {
                player.credits += 250
                stormCreditsEarned += 250
                awardScore(250, d.x, d.y, "+250 CR", true)
                pendingEvents.add(SimEvent.CreditPickup)
            }
            DropType.EXTRA_LETTER -> {
                val bit = 1 shl d.letterIndex.coerceIn(0, 4)
                player.extraLettersMask = player.extraLettersMask or bit
                pendingEvents.add(SimEvent.ExtraLetter(d.letterIndex))
                val letterChar = "EXTRA"[d.letterIndex.coerceIn(0, 4)]
                awardScore(150, d.x, d.y, "LETTER $letterChar", true)
                if (player.extraLettersMask == 0b11111) {
                    player.extraLettersMask = 0
                    if (player.lives < SwarmConstants.MAX_LIVES) {
                        player.lives += 1
                    }
                    awardScore(2_000, player.x, player.y + 42f, "E-X-T-R-A 1UP!", true)
                    pendingEvents.add(SimEvent.ExtraLife)
                }
            }
            DropType.SCORE_X2 -> {
                player.scoreX2Timer = 12.0f
                awardScore(100, d.x, d.y, "SCORE 2X!", true)
                pendingEvents.add(SimEvent.PowerupPickup)
            }
            DropType.RAPID_BOOST -> {
                player.rapidBoostTimer = 10.0f
                awardScore(100, d.x, d.y, "RAPID FIRE!", true)
                pendingEvents.add(SimEvent.PowerupPickup)
            }
            DropType.SHIELD_ORB -> {
                player.shieldCharges = (player.shieldCharges + 1).coerceAtMost(SwarmConstants.MAX_SHIELDS)
                awardScore(100, d.x, d.y, "SHIELD +1", true)
                pendingEvents.add(SimEvent.PowerupPickup)
            }
            DropType.MAGNET_PULSE -> {
                player.magnetTimer = 12.0f
                awardScore(100, d.x, d.y, "MAGNET!", true)
                pendingEvents.add(SimEvent.PowerupPickup)
            }
            DropType.WARP_CAPSULE -> {
                awardScore(2_500, d.x, d.y, "WARP +2 WAVES!", true)
                pendingEvents.add(SimEvent.PowerupPickup)
                val targetWave = waveNumber + 3 // skips current + 2 full waves
                beginWave(targetWave)
                return true
            }
            DropType.CURSED_SKULL -> {
                player.mirrorJamTimer = 5.0f
                bannerText = "MIRROR JAM!"
                bannerTimer = 2.0f
                pendingEvents.add(SimEvent.SkullWarning)
                pendingEvents.add(SimEvent.ScorePopup(player.x, player.y + 38f, "MIRROR JAM!", true))
            }
        }
        return false
    }

    private fun resolvePlayerShotCollisions() {
        for (si in playerShots.indices) {
            val shot = playerShots[si]
            if (!shot.alive) continue

            // 1. Friendly fire check against captured fighter
            if (captured.state == CapturedShipState.DOCKED_ABOVE_COMMANDER ||
                captured.state == CapturedShipState.ROGUE_DESCENDING
            ) {
                if (abs(shot.x - captured.x) <= 18f && abs(shot.y - captured.y) <= 18f) {
                    shot.alive = false
                    tractorBeam.onFriendlyFireCapturedShip(
                        captured = captured,
                        explosions = explosions,
                        events = pendingEvents,
                        onAwardScore = { pts, x, y, txt, accent -> awardScore(pts, x, y, txt, accent) },
                    )
                    continue
                }
            }

            // 2. Shootable Cursed Skulls (3 hits shatter for jackpot)
            var hitDrop = false
            for (di in drops.indices) {
                val drop = drops[di]
                if (!drop.alive || drop.type != DropType.CURSED_SKULL) continue
                if (abs(shot.x - drop.x) <= 18f && abs(shot.y - drop.y) <= 18f) {
                    shot.alive = false
                    drop.hp -= 1
                    drop.hitFlashTimer = 0.12f
                    if (drop.hp <= 0) {
                        drop.alive = false
                        player.credits += 150
                        awardScore(500, drop.x, drop.y, "SKULL +500 / 150CR", true)
                        explosions.add(ExplosionFx(drop.x, drop.y, scale = 1.1f))
                        pendingEvents.add(SimEvent.SkullShatter)
                    } else {
                        pendingEvents.add(SimEvent.EnemyHit)
                    }
                    hitDrop = true
                    break
                }
            }
            if (hitDrop) continue

            // 3. Boss pods & Boss core
            val b = boss
            if (b != null && b.alive && b.y <= b.targetY + 30f) {
                var hitPod = false
                for (pi in b.pods.indices) {
                    val pod = b.pods[pi]
                    if (!pod.alive) continue
                    val px = b.x + pod.offsetX
                    val py = b.y + pod.offsetY
                    if (abs(shot.x - px) <= 24f && abs(shot.y - py) <= 24f) {
                        shot.alive = false
                        pod.hp -= shot.damage
                        pod.hitFlashTimer = 0.1f
                        if (pod.hp <= 0) {
                            pod.alive = false
                            explosions.add(ExplosionFx(px, py, scale = 1.2f))
                            pendingEvents.add(SimEvent.ExplosionLarge)
                            awardScore(400, px, py, "+400", true)
                        } else {
                            pendingEvents.add(SimEvent.EnemyHit)
                        }
                        hitPod = true
                        break
                    }
                }
                if (hitPod) continue

                if (abs(shot.x - b.x) <= 58f && abs(shot.y - b.y) <= 44f) {
                    shot.alive = false
                    if (b.barrierActive) {
                        pendingEvents.add(SimEvent.CommanderArmorHit)
                    } else {
                        b.hp -= shot.damage
                        b.hitFlashTimer = 0.08f
                        if (b.hp <= 0) {
                            onBossDefeated(b)
                        } else {
                            pendingEvents.add(SimEvent.EnemyHit)
                        }
                    }
                    continue
                }
            }

            // 4. Meteor Storm meteors & Treasure Crates
            var hitMeteor = false
            for (mi in meteors.indices) {
                val m = meteors[mi]
                if (!m.alive) continue
                val hitR = m.radius + 7f
                if (abs(shot.x - m.x) <= hitR && abs(shot.y - m.y) <= hitR) {
                    shot.alive = false
                    m.hp -= 1
                    m.hitFlashTimer = 0.1f
                    if (m.hp <= 0) {
                        m.alive = false
                        challengeHits += 1
                        explosions.add(ExplosionFx(m.x, m.y, scale = if (m.isTreasureCrate) 1.15f else 0.95f))
                        if (m.isTreasureCrate) {
                            stormCratesBroken += 1
                            pendingEvents.add(SimEvent.PowerupPickup)
                            awardScore(250, m.x, m.y, "CRATE +250", true)
                            drops.add(DropEntity(nextId(), DropType.CREDIT_100, x = (m.x - 16f).coerceIn(28f, SwarmConstants.WORLD_W - 28f), y = m.y))
                            val letterIdx = DeluxeShopAndDrops.nextMissingLetterIndex(player.extraLettersMask)
                            drops.add(DropEntity(nextId(), DropType.EXTRA_LETTER, letterIndex = letterIdx, x = (m.x + 16f).coerceIn(28f, SwarmConstants.WORLD_W - 28f), y = m.y))
                        } else {
                            pendingEvents.add(SimEvent.MeteorCrack)
                            awardScore(100, m.x, m.y, "+100", false)
                            if (rng.nextFloat() < 0.30f) {
                                drops.add(DropEntity(nextId(), DropType.CREDIT_50, x = m.x, y = m.y))
                            }
                        }
                    } else {
                        pendingEvents.add(SimEvent.MeteorCrack)
                    }
                    hitMeteor = true
                    break
                }
            }
            if (hitMeteor) continue

            // 5. Enemies (standard armada, morphers, challenge ships)
            for (ei in enemies.indices) {
                val e = enemies[ei]
                if (!e.alive || e.state == EnemyState.QUEUED) continue
                val hitR = if (e.type == EnemyType.COMMANDER) 24f else 20f
                if (abs(shot.x - e.x) <= hitR && abs(shot.y - e.y) <= hitR) {
                    shot.alive = false
                    damageEnemy(e, shot.damage)
                    if (shot.isPlasma && shot.splashRadius > 0f) {
                        applyPlasmaSplash(shot.x, shot.y, shot.splashRadius, e.id)
                    }
                    break
                }
            }
        }
    }

    private fun applyPlasmaSplash(sx: Float, sy: Float, radius: Float, alreadyHitId: Int) {
        val r2 = radius * radius
        for (i in enemies.indices) {
            val other = enemies[i]
            if (!other.alive || other.id == alreadyHitId || other.state == EnemyState.QUEUED) continue
            val dx = other.x - sx
            val dy = other.y - sy
            if (dx * dx + dy * dy <= r2) {
                damageEnemy(other, 6)
            }
        }
    }

    private fun damageEnemy(e: EnemyUnit, damage: Int) {
        val dmgUnits = (damage / 10).coerceAtLeast(1)
        e.hp -= dmgUnits
        e.hitFlashTimer = 0.1f
        if (e.hp > 0) {
            pendingEvents.add(SimEvent.CommanderArmorHit)
            return
        }

        e.alive = false
        if (e.isChallengeUnit) {
            challengeHits += 1
        }
        val (pts, label) = formationAi.scoreForEnemyKill(e, enemies)
        awardScore(pts, e.x, e.y, label ?: "+$pts", label != null)

        val largeBlast = e.type == EnemyType.COMMANDER || e.type == EnemyType.DRAGONFLY || e.type == EnemyType.SCORPION
        explosions.add(ExplosionFx(e.x, e.y, scale = if (largeBlast) 1.25f else 0.95f))
        pendingEvents.add(if (largeBlast) SimEvent.ExplosionLarge else SimEvent.ExplosionSmall)

        if (e.type == EnemyType.COMMANDER) {
            tractorBeam.onCaptorDestroyed(e, captured, pendingEvents)
        }

        if (!e.isChallengeUnit) {
            val drop = DeluxeShopAndDrops.rollDrop(
                mode = mode,
                waveNumber = waveNumber,
                enemyType = e.type,
                player = player,
                rng = rng,
                nextId = ::nextId,
                x = e.x,
                y = e.y,
            )
            if (drop != null) drops.add(drop)
        }
    }

    private fun onBossDefeated(b: BossState) {
        b.alive = false
        b.hp = 0
        enemyShots.clear()
        enemies.clear()
        val basePts = 3_000 + currentWaveSpec.sector.index * 1_000
        awardScore(basePts, b.x, b.y, "SECTOR CLEAR +$basePts", true)
        explosions.add(ExplosionFx(b.x, b.y, duration = 0.7f, scale = 2.6f))
        explosions.add(ExplosionFx(b.x - 44f, b.y - 18f, duration = 0.55f, scale = 1.8f))
        explosions.add(ExplosionFx(b.x + 44f, b.y + 14f, duration = 0.55f, scale = 1.8f))
        pendingEvents.add(SimEvent.BossExplode)
    }

    private fun resolvePlayerHazardCollisions() {
        if (!player.alive || player.respawnInvulnTimer > 0f) return

        // Enemy bullets
        for (i in enemyShots.indices) {
            val s = enemyShots[i]
            if (!s.alive) continue
            if (fighter.overlapsPlayerHull(player, s.x, s.y, 5f, 6f)) {
                s.alive = false
                if (fighter.applyPlayerHit(player, mode, enemyShots, explosions, pendingEvents)) {
                    triggerGameOver()
                }
                return
            }
        }

        // Rogue captured fighter
        if (captured.state == CapturedShipState.ROGUE_DESCENDING) {
            if (fighter.overlapsPlayerHull(player, captured.x, captured.y, 14f, 14f)) {
                captured.state = CapturedShipState.NONE
                captured.commanderId = -1
                if (fighter.applyPlayerHit(player, mode, enemyShots, explosions, pendingEvents)) {
                    triggerGameOver()
                }
                return
            }
        }

        // Diving / entering enemy collision
        for (i in enemies.indices) {
            val e = enemies[i]
            if (!e.alive || e.state == EnemyState.QUEUED) continue
            if (fighter.overlapsPlayerHull(player, e.x, e.y, 15f, 15f)) {
                e.alive = false
                explosions.add(ExplosionFx(e.x, e.y, scale = 1.0f))
                if (e.type == EnemyType.COMMANDER) {
                    tractorBeam.onCaptorDestroyed(e, captured, pendingEvents)
                }
                if (fighter.applyPlayerHit(player, mode, enemyShots, explosions, pendingEvents)) {
                    triggerGameOver()
                }
                return
            }
        }

        // Meteor storm collision
        for (i in meteors.indices) {
            val m = meteors[i]
            if (!m.alive) continue
            val half = m.radius * 0.72f
            if (fighter.overlapsPlayerHull(player, m.x, m.y, half, half)) {
                m.alive = false
                explosions.add(ExplosionFx(m.x, m.y, scale = 1.1f))
                if (fighter.applyPlayerHit(player, mode, enemyShots, explosions, pendingEvents)) {
                    triggerGameOver()
                }
                return
            }
        }
    }

    fun triggerNovaBomb(): Boolean {
        if (mode != GameMode.DELUXE || phase != GamePhase.PLAYING || !player.alive) return false
        if (player.novaBombs <= 0) return false

        player.novaBombs -= 1
        novaFlashTimer = 0.28f
        enemyShots.clear()
        pendingEvents.add(SimEvent.NovaBomb)

        // Wipe all non-boss enemies & meteors
        for (i in enemies.indices) {
            val e = enemies[i]
            if (!e.alive || e.state == EnemyState.QUEUED) continue
            damageEnemy(e, 999)
        }
        for (i in meteors.indices) {
            val m = meteors[i]
            if (!m.alive) continue
            m.alive = false
            challengeHits += 1
            explosions.add(ExplosionFx(m.x, m.y, scale = 1.0f))
            awardScore(100, m.x, m.y, "+100", false)
        }
        val b = boss
        if (b != null && b.alive) {
            b.hp -= 120
            b.hitFlashTimer = 0.2f
            if (b.hp <= 0) {
                onBossDefeated(b)
            }
        }
        return true
    }

    fun awardScore(rawPoints: Int, x: Float, y: Float, popupText: String? = null, isAccent: Boolean = false) {
        val x2 = if (player.scoreX2Timer > 0f) 2f else 1f
        val finalPts = (rawPoints * currentWaveSpec.scoreMultiplier * x2).toInt().coerceAtLeast(1)
        score += finalPts

        if (mode == GameMode.DELUXE) {
            if (score > highScoreDeluxe) {
                highScoreDeluxe = score
                isNewBest = true
            }
        } else {
            if (score > highScoreClassic) {
                highScoreClassic = score
                isNewBest = true
            }
        }

        while (score >= nextExtraLifeThreshold) {
            if (player.lives < SwarmConstants.MAX_LIVES) {
                player.lives += 1
                pendingEvents.add(SimEvent.ExtraLife)
                floatingTexts.add(FloatingText(player.x, player.y + 44f, "1UP!", isAccent = true))
            }
            nextExtraLifeThreshold = if (nextExtraLifeThreshold == SwarmConstants.FIRST_EXTRA_LIFE_SCORE) {
                SwarmConstants.SECOND_EXTRA_LIFE_SCORE
            } else {
                nextExtraLifeThreshold + SwarmConstants.RECURRING_EXTRA_LIFE_STEP
            }
        }

        if (!popupText.isNullOrBlank()) {
            floatingTexts.add(FloatingText(x, y, popupText, isAccent = isAccent))
        }
    }

    private fun onWaveCompleted() {
        clearedWaveNumber = waveNumber
        if (DeluxeShopAndDrops.shouldOpenShop(mode, clearedWaveNumber, player.credits)) {
            shopOffersDirty = true
            phase = GamePhase.SHOP
        } else {
            beginWave(waveNumber + 1)
        }
    }

    fun continueFromChallengeSummary() {
        if (phase != GamePhase.CHALLENGE_SUMMARY) return
        phase = GamePhase.PLAYING
        if (DeluxeShopAndDrops.shouldOpenShop(mode, clearedWaveNumber, player.credits)) {
            shopOffersDirty = true
            phase = GamePhase.SHOP
        } else {
            beginWave(clearedWaveNumber + 1)
        }
    }

    fun continueFromSectorClear() {
        if (phase != GamePhase.SECTOR_CLEAR) return
        phase = GamePhase.PLAYING
        beginWave(clearedWaveNumber + 1)
    }

    fun buyShopItem(itemId: ShopItemId): Boolean {
        if (phase != GamePhase.SHOP) return false
        val ok = DeluxeShopAndDrops.purchase(itemId, player)
        if (ok) {
            shopOffersDirty = true
            pendingEvents.add(SimEvent.ShopBuy)
        }
        return ok
    }

    fun finishShopping() {
        if (phase != GamePhase.SHOP) return
        cachedShopOffers = emptyList()
        shopOffersDirty = true
        phase = GamePhase.PLAYING
        beginWave(clearedWaveNumber + 1)
    }

    fun setPhaseDirect(newPhase: GamePhase) {
        if (newPhase == GamePhase.PAUSED || newPhase == GamePhase.GAME_OVER || newPhase == GamePhase.READY) {
            tractorBeam.stopBeamAudioIfNeeded(pendingEvents)
        }
        if (newPhase == GamePhase.SHOP) {
            shopOffersDirty = true
        }
        phase = newPhase
    }

    private fun triggerGameOver() {
        tractorBeam.stopBeamAudioIfNeeded(pendingEvents)
        phase = GamePhase.GAME_OVER
    }

    private fun updateVfx(dt: Float) {
        var ei = explosions.lastIndex
        while (ei >= 0) {
            val ex = explosions[ei]
            ex.age += dt
            if (ex.age >= ex.duration) explosions.removeAt(ei)
            ei--
        }

        var fi = floatingTexts.lastIndex
        while (fi >= 0) {
            val ft = floatingTexts[fi]
            ft.age += dt
            ft.y += 28f * dt
            if (ft.age >= ft.duration) floatingTexts.removeAt(fi)
            fi--
        }
    }

    fun fillHudSnapshot(out: HudSnapshot): HudSnapshot {
        val b = boss
        if (phase == GamePhase.SHOP) {
            if (shopOffersDirty) {
                cachedShopOffers = DeluxeShopAndDrops.buildShopOffers(player)
                shopOffersDirty = false
            }
        } else if (cachedShopOffers.isNotEmpty()) {
            cachedShopOffers = emptyList()
            shopOffersDirty = true
        }
        out.phase = phase
        out.mode = mode
        out.score = score
        out.highScore = currentHighScore()
        out.highScoreDeluxe = highScoreDeluxe
        out.highScoreClassic = highScoreClassic
        out.isNewBest = isNewBest
        out.waveNumber = waveNumber
        out.loopNumber = currentWaveSpec.loopNumber
        out.sectorIndex = currentWaveSpec.sector.index
        out.sectorName = currentWaveSpec.sector.name
        out.waveKind = currentWaveSpec.kind
        out.lives = player.lives
        out.credits = player.credits
        out.extraLettersMask = player.extraLettersMask
        out.weaponLevel = player.weaponLevel
        out.volleyCap = player.effectiveVolleyCap(mode)
        out.thrusterTier = player.thrusterTier
        out.shieldCharges = player.shieldCharges
        out.novaBombs = player.novaBombs
        out.isDualFighter = player.isDualFighter
        out.scoreX2Timer = player.scoreX2Timer
        out.rapidBoostTimer = player.rapidBoostTimer
        out.magnetTimer = player.magnetTimer
        out.mirrorJamTimer = player.mirrorJamTimer
        out.bannerText = bannerText
        out.bannerTimer = bannerTimer
        out.bossName = b?.name ?: ""
        out.bossHp = b?.hp ?: 0
        out.bossMaxHp = b?.maxHp ?: 0
        out.bossBarrierActive = b?.barrierActive ?: false
        out.challengeSummary = lastChallengeSummary
        out.shopOffers = cachedShopOffers
        return out
    }

    fun buildHudSnapshot(): HudSnapshot = fillHudSnapshot(HudSnapshot())
}
