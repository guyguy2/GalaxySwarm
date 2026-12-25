package com.happypuppy.galaxyswarm.sim

import kotlin.math.atan2
import kotlin.math.hypot

/**
 * Pure-Kotlin 40-ship formation wave builder, Bezier entry, Escort dive combos,
 * Wave 4+ Dragonfly/Scorpion mid-dive morphing, and Challenging Stage wave AI.
 * Zero android.* or com.badlogic.gdx.* imports.
 */
class FormationAndWaveAi {
    var diveTimer: Float = 2.6f
    private var nextGroupId: Int = 1
    private val spawnedMorphs = mutableListOf<EnemyUnit>()

    fun spawnStandardWave(
        waveNumber: Int,
        enemies: MutableList<EnemyUnit>,
        captured: CapturedFighter,
        rng: SplitMix64,
        nextId: () -> Int,
        spawnTopY: Float = SwarmConstants.WORLD_H,
    ) {
        enemies.clear()
        nextGroupId = 1
        diveTimer = 2.6f

        // 40 slots: 0..3 Commanders, 4..19 Escorts, 20..39 Drones
        for (slot in 0 until 40) {
            val type = when {
                slot < 4 -> EnemyType.COMMANDER
                slot < 20 -> EnemyType.ESCORT
                else -> EnemyType.DRONE
            }
            val squad = slot / 8
            val orderInSquad = slot % 8
            val delay = squad * 1.15f + orderInSquad * 0.13f
            val hp = if (type == EnemyType.COMMANDER) 2 else 1
            val canMorph = waveNumber >= 4 && type == EnemyType.DRONE && (slot % 5 == 0)

            val target = SplinePaths.formationSlotBasePosition(slot)
            val (startPos, startAngle) = SplinePaths.evaluateEntryPosition(squad, 0f, target.x, target.y, spawnTopY)
            enemies.add(
                EnemyUnit(
                    id = nextId(),
                    type = type,
                    slotIndex = slot,
                    squadIndex = squad,
                    orderInSquad = orderInSquad,
                    hp = hp,
                    maxHp = hp,
                    state = EnemyState.QUEUED,
                    x = startPos.x,
                    y = startPos.y,
                    headingDeg = startAngle,
                    entryDelay = delay,
                    pathProgress = 0f,
                    canMorph = canMorph,
                    diveSwaySign = if (rng.nextFloat() < 0.5f) -1f else 1f,
                ),
            )
        }

        // Re-dock rogue escaped captured ship onto a Commander on the next standard wave
        if (captured.pendingRejoinNextWave) {
            captured.pendingRejoinNextWave = false
            val cmd = enemies.firstOrNull { it.type == EnemyType.COMMANDER }
            if (cmd != null) {
                captured.state = CapturedShipState.DOCKED_ABOVE_COMMANDER
                captured.commanderId = cmd.id
                captured.x = cmd.x
                captured.y = cmd.y + 34f
            }
        }
    }

    fun spawnChallengeWave(
        enemies: MutableList<EnemyUnit>,
        nextId: () -> Int,
        spawnTopY: Float = SwarmConstants.WORLD_H,
    ) {
        enemies.clear()
        for (i in 0 until 40) {
            val squad = i / 8
            val order = i % 8
            val type = when (squad) {
                0, 4 -> EnemyType.DRONE
                1, 3 -> EnemyType.ESCORT
                else -> EnemyType.DRAGONFLY
            }
            val delay = squad * 2.1f + order * 0.16f
            val (startPos, startAngle) = SplinePaths.evaluateChallengePosition(squad, 0f, spawnTopY)
            enemies.add(
                EnemyUnit(
                    id = nextId(),
                    type = type,
                    slotIndex = i,
                    squadIndex = squad,
                    orderInSquad = order,
                    hp = 1,
                    maxHp = 1,
                    state = EnemyState.QUEUED,
                    x = startPos.x,
                    y = startPos.y,
                    headingDeg = startAngle,
                    entryDelay = delay,
                    pathProgress = 0f,
                    isChallengeUnit = true,
                    challengeVariant = squad,
                ),
            )
        }
    }

    fun updateStandardEnemies(
        waveNumber: Int,
        waveTime: Float,
        velocityScale: Float,
        player: PlayerState,
        enemies: MutableList<EnemyUnit>,
        enemyShots: MutableList<EnemyShot>,
        captured: CapturedFighter,
        rng: SplitMix64,
        events: MutableList<SimEvent>,
        nextId: () -> Int,
        dt: Float,
        spawnTopY: Float = SwarmConstants.WORLD_H,
    ) {
        var aliveCount = 0
        var enteringOrQueued = 0
        for (i in enemies.indices) {
            val e = enemies[i]
            if (!e.alive) continue
            aliveCount++
            if (e.state == EnemyState.QUEUED || e.state == EnemyState.ENTERING) {
                enteringOrQueued++
            }
            if (e.hitFlashTimer > 0f) e.hitFlashTimer = (e.hitFlashTimer - dt).coerceAtLeast(0f)
        }

        val escalated = aliveCount in 1..5 && enteringOrQueued == 0
        if (enteringOrQueued == 0 || waveTime > 6.5f) {
            diveTimer -= dt * (if (escalated) 2.2f else 1f)
            if (diveTimer <= 0f) {
                launchDiveWave(waveNumber, player.x, enemies, captured, rng, events)
                diveTimer = if (escalated) 0.85f else (2.4f / velocityScale).coerceAtLeast(1.1f)
            }
        }

        spawnedMorphs.clear()
        for (i in enemies.indices) {
            val e = enemies[i]
            if (!e.alive) continue

            when (e.state) {
                EnemyState.QUEUED -> {
                    e.entryDelay -= dt
                    if (e.entryDelay <= 0f) {
                        e.state = EnemyState.ENTERING
                        e.pathProgress = 0f
                    }
                }
                EnemyState.ENTERING -> {
                    e.pathProgress += dt * 0.72f * velocityScale
                    val target = SplinePaths.formationOffsetPosition(e.slotIndex, waveTime)
                    if (e.pathProgress >= 1f) {
                        e.state = EnemyState.FORMATION
                        e.x = target.x
                        e.y = target.y
                        e.headingDeg = 180f
                    } else {
                        val (pos, angle) = SplinePaths.evaluateEntryPosition(e.squadIndex, e.pathProgress, target.x, target.y, spawnTopY)
                        e.x = pos.x
                        e.y = pos.y
                        e.headingDeg = angle
                    }
                }
                EnemyState.FORMATION -> {
                    val target = SplinePaths.formationOffsetPosition(e.slotIndex, waveTime)
                    e.x = target.x
                    e.y = target.y
                    e.headingDeg = 180f
                }
                EnemyState.DIVING -> {
                    e.pathProgress += (dt / e.diveDuration) * velocityScale
                    val (pos, angle) = SplinePaths.evaluateDivePosition(
                        startX = e.diveStartX,
                        startY = e.diveStartY,
                        targetX = e.diveTargetX,
                        t = e.pathProgress,
                        swaySign = e.diveSwaySign,
                    )
                    e.x = pos.x
                    e.y = pos.y
                    e.headingDeg = angle

                    // Wave 4+ mid-dive morphing into Dragonfly or Scorpion triad
                    if (e.canMorph && !e.hasMorphed && e.pathProgress >= 0.22f && e.pathProgress <= 0.55f) {
                        if (e.morphTelegraphTimer <= 0f) {
                            e.morphTelegraphTimer = 0.28f
                        } else {
                            e.morphTelegraphTimer -= dt
                            if (e.morphTelegraphTimer <= 0f) {
                                e.hasMorphed = true
                                e.alive = false
                                spawnMorphTriad(e, waveNumber, spawnedMorphs, nextId)
                                events.add(SimEvent.EnemyDive)
                                continue
                            }
                        }
                    }

                    // Fire aimed shot around mid-dive
                    if (!e.diveShotFired && e.pathProgress >= 0.36f && e.y > 260f) {
                        e.diveShotFired = true
                        fireAimedShot(e.x, e.y - 12f, player.x, player.y, velocityScale, enemyShots)
                    }

                    if (e.pathProgress >= 1.05f || e.y < -30f) {
                        // Escaped bottom: wrap cleanly above visible top and glide back to formation
                        e.y = maxOf(SwarmConstants.WORLD_H, spawnTopY) + 34f
                        e.state = EnemyState.ENTERING
                        e.pathProgress = 0.65f
                        e.diveShotFired = false
                        e.escortGroupId = 0
                        e.initialEscortCount = 0
                    }
                }
                EnemyState.TRACTOR_DESCEND,
                EnemyState.TRACTOR_BEAMING,
                EnemyState.TRACTOR_RETURN,
                EnemyState.ROGUE_PASS -> Unit
            }
        }
        if (spawnedMorphs.isNotEmpty()) {
            enemies.addAll(spawnedMorphs)
        }
    }

    fun updateChallengeEnemies(
        velocityScale: Float,
        enemies: MutableList<EnemyUnit>,
        dt: Float,
        spawnTopY: Float = SwarmConstants.WORLD_H,
    ): Boolean {
        var anyPendingOrActive = false
        for (i in enemies.indices) {
            val e = enemies[i]
            if (!e.alive) continue
            anyPendingOrActive = true
            if (e.hitFlashTimer > 0f) e.hitFlashTimer = (e.hitFlashTimer - dt).coerceAtLeast(0f)

            when (e.state) {
                EnemyState.QUEUED -> {
                    e.entryDelay -= dt
                    if (e.entryDelay <= 0f) {
                        e.state = EnemyState.ENTERING
                        e.pathProgress = 0f
                    }
                }
                else -> {
                    e.pathProgress += dt * 0.42f * velocityScale
                    if (e.pathProgress >= 1f) {
                        e.alive = false
                    } else {
                        val (pos, angle) = SplinePaths.evaluateChallengePosition(e.challengeVariant, e.pathProgress, spawnTopY)
                        e.x = pos.x
                        e.y = pos.y
                        e.headingDeg = angle
                    }
                }
            }
        }
        return !anyPendingOrActive
    }

    fun launchDiveWave(
        waveNumber: Int,
        playerX: Float,
        enemies: MutableList<EnemyUnit>,
        captured: CapturedFighter,
        rng: SplitMix64,
        events: MutableList<SimEvent>,
    ) {
        val formationUnits = enemies.filter { it.alive && it.state == EnemyState.FORMATION }
        if (formationUnits.isEmpty()) return

        // Prefer launching a Commander + up to 2 Escorts when Commanders are available (35% chance)
        val commanders = formationUnits.filter { it.type == EnemyType.COMMANDER }
        if (commanders.isNotEmpty() && rng.nextFloat() < 0.38f) {
            val cmd = commanders[rng.nextInt(commanders.size)]
            val availableEscorts = formationUnits.filter { it.type == EnemyType.ESCORT }
            val escortCount = minOf(availableEscorts.size, if (waveNumber >= 2) 2 else 1)
            val groupId = nextGroupId++
            startDiveUnit(cmd, playerX, rng)
            cmd.escortGroupId = groupId
            cmd.initialEscortCount = escortCount

            val pickedEscorts = availableEscorts.sortedBy { kotlin.math.abs(it.x - cmd.x) }.take(escortCount)
            for (esc in pickedEscorts) {
                startDiveUnit(esc, playerX + (esc.x - cmd.x) * 0.3f, rng)
                esc.escortGroupId = groupId
            }

            // If this Commander carries a docked captured ship, it dives alongside it!
            if (captured.commanderId == cmd.id && captured.state == CapturedShipState.DOCKED_ABOVE_COMMANDER) {
                captured.x = cmd.x
                captured.y = cmd.y + 34f
            }
            events.add(SimEvent.EnemyDive)
            return
        }

        // Otherwise dive 1-2 Drones/Escorts
        val count = if (formationUnits.size >= 6) 2 else 1
        val chosen = mutableListOf<EnemyUnit>()
        for (k in 0 until count) {
            val pool = formationUnits.filter { it !in chosen }
            if (pool.isEmpty()) break
            val u = pool[rng.nextInt(pool.size)]
            startDiveUnit(u, playerX, rng)
            chosen.add(u)
        }
        if (chosen.isNotEmpty()) {
            events.add(SimEvent.EnemyDive)
        }
    }

    private fun startDiveUnit(u: EnemyUnit, targetX: Float, rng: SplitMix64) {
        u.state = EnemyState.DIVING
        u.pathProgress = 0f
        u.diveStartX = u.x
        u.diveStartY = u.y
        u.diveTargetX = targetX.coerceIn(40f, SwarmConstants.WORLD_W - 40f)
        u.diveDuration = 2.4f + rng.nextFloat() * 0.5f
        u.diveShotFired = false
        u.escortGroupId = 0
        u.initialEscortCount = 0
    }

    private fun spawnMorphTriad(
        source: EnemyUnit,
        waveNumber: Int,
        out: MutableList<EnemyUnit>,
        nextId: () -> Int,
    ) {
        val triadId = nextGroupId++
        val morphType = if (waveNumber % 2 == 0) EnemyType.DRAGONFLY else EnemyType.SCORPION
        val offsets = floatArrayOf(-26f, 0f, 26f)
        for (idx in offsets.indices) {
            val ox = offsets[idx]
            out.add(
                EnemyUnit(
                    id = nextId(),
                    type = morphType,
                    slotIndex = source.slotIndex,
                    squadIndex = source.squadIndex,
                    orderInSquad = idx,
                    hp = 1,
                    maxHp = 1,
                    state = EnemyState.DIVING,
                    x = (source.x + ox).coerceIn(28f, SwarmConstants.WORLD_W - 28f),
                    y = source.y,
                    headingDeg = 180f,
                    pathProgress = source.pathProgress,
                    diveDuration = 2.1f,
                    diveStartX = source.diveStartX + ox,
                    diveStartY = source.diveStartY,
                    diveTargetX = (source.diveTargetX + ox * 1.3f).coerceIn(30f, SwarmConstants.WORLD_W - 30f),
                    diveSwaySign = source.diveSwaySign * (if (idx == 1) 1f else -1f),
                    triadGroupId = triadId,
                    canMorph = false,
                    hasMorphed = true,
                ),
            )
        }
    }

    fun scoreForEnemyKill(
        killed: EnemyUnit,
        enemies: List<EnemyUnit>,
    ): Pair<Int, String?> {
        if (killed.isChallengeUnit) {
            return 100 to null
        }
        return when (killed.type) {
            EnemyType.DRONE -> (if (killed.state == EnemyState.FORMATION) 50 else 100) to null
            EnemyType.ESCORT -> (if (killed.state == EnemyState.FORMATION) 80 else 160) to null
            EnemyType.DRAGONFLY, EnemyType.SCORPION -> {
                val othersAlive = killed.triadGroupId != 0 &&
                    enemies.any { it.alive && it.id != killed.id && it.triadGroupId == killed.triadGroupId }
                if (!othersAlive && killed.triadGroupId != 0) {
                    1_160 to "TRIAD +1000"
                } else {
                    160 to null
                }
            }
            EnemyType.COMMANDER -> {
                if (killed.state == EnemyState.FORMATION) {
                    150 to null
                } else {
                    val escortsDestroyed = if (killed.escortGroupId != 0 && killed.initialEscortCount > 0) {
                        val remainingEscorts = enemies.count {
                            it.alive && it.id != killed.id && it.escortGroupId == killed.escortGroupId
                        }
                        (killed.initialEscortCount - remainingEscorts).coerceIn(0, 2)
                    } else {
                        0
                    }
                    when (escortsDestroyed) {
                        2 -> 1_600 to "1600!"
                        1 -> 800 to "800!"
                        else -> 400 to "400"
                    }
                }
            }
        }
    }

    private fun fireAimedShot(
        sx: Float,
        sy: Float,
        px: Float,
        py: Float,
        velocityScale: Float,
        enemyShots: MutableList<EnemyShot>,
    ) {
        val dx = px - sx
        val dy = (py - sy).coerceAtMost(-40f)
        val dist = hypot(dx, dy).coerceAtLeast(1f)
        val speed = 250f * velocityScale
        enemyShots.add(
            EnemyShot(
                x = sx,
                y = sy,
                vx = (dx / dist) * speed,
                vy = (dy / dist) * speed,
            ),
        )
    }
}
