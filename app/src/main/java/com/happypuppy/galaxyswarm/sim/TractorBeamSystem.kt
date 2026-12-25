package com.happypuppy.galaxyswarm.sim

import kotlin.math.abs

/**
 * Pure-Kotlin Tractor Beam capture, diving vs parked rescue, rogue pass, and Dual Fighter docking.
 * Zero android.* or com.badlogic.gdx.* imports.
 */
class TractorBeamSystem {
    var beamCooldownTimer: Float = 5.0f
    var activeCommanderId: Int = -1
    var beamSoundActive: Boolean = false

    fun resetForWave(firstAttemptSoon: Boolean = true) {
        beamCooldownTimer = if (firstAttemptSoon) 5.0f else 7.5f
        activeCommanderId = -1
        beamSoundActive = false
    }

    /**
     * Updates tractor beam initiation, beam capture check, and captured fighter trajectories.
     * Returns true if capture caused GAME_OVER (lives == 1).
     */
    fun update(
        player: PlayerState,
        enemies: MutableList<EnemyUnit>,
        captured: CapturedFighter,
        waveTime: Float,
        velocityScale: Float,
        events: MutableList<SimEvent>,
        onAwardScore: (points: Int, x: Float, y: Float, text: String, isAccent: Boolean) -> Unit,
        dt: Float,
    ): Boolean {
        // 1. Update captured fighter state machine
        when (captured.state) {
            CapturedShipState.NONE -> Unit
            CapturedShipState.BEING_PULLED -> {
                captured.stateTimer += dt
                val captor = findAliveEnemy(enemies, captured.commanderId)
                if (captor == null) {
                    captured.state = CapturedShipState.RESCUE_DESCENDING
                    captured.stateTimer = 0f
                    captured.startX = captured.x
                    captured.startY = captured.y
                } else {
                    val u = (captured.stateTimer / 0.85f).coerceIn(0f, 1f)
                    val targetX = captor.x
                    val targetY = captor.y + 34f
                    captured.x = captured.startX + (targetX - captured.startX) * u
                    captured.y = captured.startY + (targetY - captured.startY) * u
                    if (u >= 1f) {
                        captured.state = CapturedShipState.DOCKED_ABOVE_COMMANDER
                        captor.state = EnemyState.TRACTOR_RETURN
                        captor.tractorTimer = 0f
                        captor.diveStartX = captor.x
                        captor.diveStartY = captor.y
                    }
                }
            }
            CapturedShipState.DOCKED_ABOVE_COMMANDER -> {
                val captor = findAliveEnemy(enemies, captured.commanderId)
                if (captor != null) {
                    captured.x = captor.x
                    captured.y = captor.y + 34f
                } else {
                    captured.state = CapturedShipState.NONE
                    captured.commanderId = -1
                    captured.stateTimer = 0f
                    captured.pendingRejoinNextWave = true
                }
            }
            CapturedShipState.RESCUE_DESCENDING -> {
                captured.stateTimer += dt
                val duration = 1.25f
                val u = (captured.stateTimer / duration).coerceIn(0f, 1f)
                val dockTargetX = (player.x + SwarmConstants.DUAL_HULL_HALF_SPAN)
                    .coerceIn(SwarmConstants.DUAL_MIN_X + SwarmConstants.DUAL_HULL_HALF_SPAN, SwarmConstants.DUAL_MAX_X + SwarmConstants.DUAL_HULL_HALF_SPAN)
                captured.x = captured.startX + (dockTargetX - captured.startX) * u
                captured.y = captured.startY + (SwarmConstants.PLAYER_Y - captured.startY) * u
                if (u >= 1f) {
                    captured.state = CapturedShipState.NONE
                    captured.commanderId = -1
                    player.isDualFighter = true
                    player.x = player.x.coerceIn(SwarmConstants.DUAL_MIN_X, SwarmConstants.DUAL_MAX_X)
                    player.respawnInvulnTimer = player.respawnInvulnTimer.coerceAtLeast(1.0f)
                    events.add(SimEvent.ShipRescued)
                    onAwardScore(1_000, player.x, player.y + 42f, "DUAL FIGHTER +1000", true)
                }
            }
            CapturedShipState.ROGUE_DESCENDING -> {
                captured.stateTimer += dt
                captured.y -= 235f * velocityScale * dt
                captured.x += kotlin.math.sin(captured.stateTimer * 5f) * 80f * dt
                if (captured.y < -40f) {
                    captured.state = CapturedShipState.NONE
                    captured.commanderId = -1
                    captured.pendingRejoinNextWave = true
                }
            }
        }

        // 2. Check whether to launch a new Tractor Beam attempt
        if (activeCommanderId == -1 &&
            captured.state == CapturedShipState.NONE &&
            !player.isDualFighter &&
            player.alive &&
            player.respawnInvulnTimer <= 0f
        ) {
            beamCooldownTimer -= dt
            if (beamCooldownTimer <= 0f) {
                val candidate = pickEligibleCommander(enemies)
                if (candidate != null) {
                    launchCommanderBeam(candidate, player.x)
                } else {
                    beamCooldownTimer = 3.0f
                }
            }
        }

        // 3. Step active tractor Commander
        if (activeCommanderId != -1) {
            val cmd = findAliveEnemy(enemies, activeCommanderId)
            if (cmd == null) {
                stopBeamAudioIfNeeded(events)
                activeCommanderId = -1
                beamCooldownTimer = 7.5f
                return false
            }

            when (cmd.state) {
                EnemyState.TRACTOR_DESCEND -> {
                    cmd.tractorTimer += dt
                    val descendDuration = 1.0f / velocityScale.coerceAtLeast(0.5f)
                    val u = (cmd.tractorTimer / descendDuration).coerceIn(0f, 1f)
                    cmd.x = cmd.diveStartX + (cmd.diveTargetX - cmd.diveStartX) * u
                    cmd.y = cmd.diveStartY + (SwarmConstants.TRACTOR_BEAM_STOP_Y - cmd.diveStartY) * u
                    cmd.headingDeg = 180f
                    if (u >= 1f) {
                        cmd.state = EnemyState.TRACTOR_BEAMING
                        cmd.tractorTimer = 0f
                        startBeamAudioIfNeeded(events)
                    }
                }
                EnemyState.TRACTOR_BEAMING -> {
                    cmd.tractorTimer += dt
                    val totalActive = SwarmConstants.TRACTOR_BEAM_TELEGRAPH_S + SwarmConstants.TRACTOR_BEAM_DURATION_S
                    if (cmd.tractorTimer >= SwarmConstants.TRACTOR_BEAM_TELEGRAPH_S &&
                        captured.state == CapturedShipState.NONE &&
                        player.alive &&
                        player.respawnInvulnTimer <= 0f &&
                        !player.isDualFighter
                    ) {
                        if (abs(player.x - cmd.x) <= SwarmConstants.TRACTOR_BEAM_HALF_WIDTH) {
                            stopBeamAudioIfNeeded(events)
                            events.add(SimEvent.ShipCaptured)
                            if (player.lives <= 1) {
                                player.lives = 0
                                player.alive = false
                                return true
                            }
                            player.lives -= 1
                            player.alive = false
                            player.respawnTimer = 1.6f
                            captured.state = CapturedShipState.BEING_PULLED
                            captured.commanderId = cmd.id
                            captured.stateTimer = 0f
                            captured.startX = player.x
                            captured.startY = player.y
                            captured.x = player.x
                            captured.y = player.y
                            return false
                        }
                    }
                    if (cmd.tractorTimer >= totalActive && captured.state != CapturedShipState.BEING_PULLED) {
                        stopBeamAudioIfNeeded(events)
                        cmd.state = EnemyState.TRACTOR_RETURN
                        cmd.tractorTimer = 0f
                        cmd.diveStartX = cmd.x
                        cmd.diveStartY = cmd.y
                    }
                }
                EnemyState.TRACTOR_RETURN -> {
                    cmd.tractorTimer += dt
                    val target = SplinePaths.formationOffsetPosition(cmd.slotIndex, waveTime)
                    val returnDur = 1.15f
                    val u = (cmd.tractorTimer / returnDur).coerceIn(0f, 1f)
                    cmd.x = cmd.diveStartX + (target.x - cmd.diveStartX) * u
                    cmd.y = cmd.diveStartY + (target.y - cmd.diveStartY) * u
                    cmd.headingDeg = 180f
                    if (u >= 1f) {
                        cmd.state = EnemyState.FORMATION
                        cmd.x = target.x
                        cmd.y = target.y
                        activeCommanderId = -1
                        beamCooldownTimer = 7.5f
                    }
                }
                else -> {
                    stopBeamAudioIfNeeded(events)
                    activeCommanderId = -1
                }
            }
        }
        return false
    }

    fun launchCommanderBeam(commander: EnemyUnit, targetPlayerX: Float) {
        activeCommanderId = commander.id
        commander.state = EnemyState.TRACTOR_DESCEND
        commander.tractorTimer = 0f
        commander.diveStartX = commander.x
        commander.diveStartY = commander.y
        commander.diveTargetX = targetPlayerX.coerceIn(72f, SwarmConstants.WORLD_W - 72f)
    }

    fun onCaptorDestroyed(
        commander: EnemyUnit,
        captured: CapturedFighter,
        events: MutableList<SimEvent>,
    ) {
        if (commander.id == activeCommanderId) {
            stopBeamAudioIfNeeded(events)
            activeCommanderId = -1
            beamCooldownTimer = 7.5f
        }
        if (captured.commanderId != commander.id) return
        if (captured.state != CapturedShipState.DOCKED_ABOVE_COMMANDER &&
            captured.state != CapturedShipState.BEING_PULLED
        ) {
            return
        }

        captured.startX = captured.x
        captured.startY = captured.y
        captured.stateTimer = 0f
        // Diving/beaming/returning captor releases a clean Dual Fighter rescue;
        // parked formation captor triggers a rogue downward pass (no dock).
        captured.state = if (commander.state == EnemyState.FORMATION) {
            CapturedShipState.ROGUE_DESCENDING
        } else {
            CapturedShipState.RESCUE_DESCENDING
        }
    }

    fun onFriendlyFireCapturedShip(
        captured: CapturedFighter,
        explosions: MutableList<ExplosionFx>,
        events: MutableList<SimEvent>,
        onAwardScore: (points: Int, x: Float, y: Float, text: String, isAccent: Boolean) -> Unit,
    ) {
        explosions.add(ExplosionFx(captured.x, captured.y, scale = 1.15f))
        events.add(SimEvent.ExplosionLarge)
        onAwardScore(1_000, captured.x, captured.y, "1000", false)
        captured.state = CapturedShipState.NONE
        captured.commanderId = -1
    }

    fun stopBeamAudioIfNeeded(events: MutableList<SimEvent>) {
        if (beamSoundActive) {
            beamSoundActive = false
            events.add(SimEvent.TractorBeamStop)
        }
    }

    private fun startBeamAudioIfNeeded(events: MutableList<SimEvent>) {
        if (!beamSoundActive) {
            beamSoundActive = true
            events.add(SimEvent.TractorBeamStart)
        }
    }

    private fun findAliveEnemy(enemies: List<EnemyUnit>, id: Int): EnemyUnit? {
        for (i in enemies.indices) {
            val e = enemies[i]
            if (e.id == id && e.alive) return e
        }
        return null
    }

    private fun pickEligibleCommander(enemies: List<EnemyUnit>): EnemyUnit? {
        for (i in enemies.indices) {
            val e = enemies[i]
            if (e.alive && e.type == EnemyType.COMMANDER && e.state == EnemyState.FORMATION) {
                return e
            }
        }
        return null
    }
}
