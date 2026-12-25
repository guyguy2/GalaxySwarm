package com.happypuppy.galaxyswarm.sim

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FighterAndTractorBeamTest {
    @Test
    fun singleFighterClampsInsideSafeHorizontalBounds() {
        val sim = SwarmSimulation(seed = 1L)
        sim.startNewRun(GameMode.DELUXE)
        sim.player.x = SwarmConstants.SINGLE_MIN_X
        sim.step(SimInput(dragDeltaX = -100f), SwarmConstants.FIXED_STEP)
        assertEquals(SwarmConstants.SINGLE_MIN_X, sim.player.x, 0.01f)

        sim.player.x = SwarmConstants.SINGLE_MAX_X
        sim.step(SimInput(dragDeltaX = 100f), SwarmConstants.FIXED_STEP)
        assertEquals(SwarmConstants.SINGLE_MAX_X, sim.player.x, 0.01f)
    }

    @Test
    fun dualFighterClampsWithWiderWingSpan() {
        val sim = SwarmSimulation(seed = 2L)
        sim.startNewRun(GameMode.DELUXE)
        sim.player.isDualFighter = true
        sim.player.x = SwarmConstants.DUAL_MIN_X
        sim.step(SimInput(moveDir = -1), SwarmConstants.FIXED_STEP)
        assertEquals(SwarmConstants.DUAL_MIN_X, sim.player.x, 0.01f)

        sim.player.x = SwarmConstants.DUAL_MAX_X
        sim.step(SimInput(moveDir = 1), SwarmConstants.FIXED_STEP)
        assertEquals(SwarmConstants.DUAL_MAX_X, sim.player.x, 0.01f)
    }

    @Test
    fun mirrorJamInvertsHorizontalSteering() {
        val sim = SwarmSimulation(seed = 3L)
        sim.startNewRun(GameMode.DELUXE)
        sim.player.x = 270f
        sim.player.mirrorJamTimer = 4.0f
        sim.step(SimInput(moveDir = 1), SwarmConstants.FIXED_STEP)
        assertTrue("Expected player x < 270 during Mirror Jam, was ${sim.player.x}", sim.player.x < 270f)
    }

    @Test
    fun weaponTiersSpawnExpectedProjectilesAndVolleyCapEnforced() {
        val sim = SwarmSimulation(seed = 4L)
        sim.startNewRun(GameMode.DELUXE)
        sim.player.volleyCap = 2

        // Tier 1: 1 bolt per volley
        sim.player.weaponLevel = 1
        assertTrue(sim.fighter.tryFire(sim.player, GameMode.DELUXE, sim.playerShots, sim.pendingEvents) { 100 })
        assertEquals(1, sim.playerShots.size)

        // Tier 3: 3 spread bolts per volley
        sim.player.fireCooldownTimer = 0f
        sim.player.weaponLevel = 3
        assertTrue(sim.fighter.tryFire(sim.player, GameMode.DELUXE, sim.playerShots, sim.pendingEvents) { 101 })
        assertEquals(4, sim.playerShots.size)

        // Volley cap reached (2 active volleys -> 3rd blocked)
        sim.player.fireCooldownTimer = 0f
        assertFalse(sim.fighter.tryFire(sim.player, GameMode.DELUXE, sim.playerShots, sim.pendingEvents) { 102 })
    }

    @Test
    fun classicDualFighterDoublesVolleyCapFromTwoToFour() {
        val sim = SwarmSimulation(seed = 5L)
        sim.startNewRun(GameMode.CLASSIC)
        assertEquals(2, sim.player.effectiveVolleyCap(GameMode.CLASSIC))
        sim.player.isDualFighter = true
        assertEquals(4, sim.player.effectiveVolleyCap(GameMode.CLASSIC))
    }

    @Test
    fun tractorBeamCaptureWithMultipleLivesPullsShipAndRespawnsReserve() {
        val sim = SwarmSimulation(seed = 6L)
        sim.startNewRun(GameMode.CLASSIC)
        sim.player.lives = 3
        sim.player.respawnInvulnTimer = 0f
        val cmd = sim.enemies.first { it.type == EnemyType.COMMANDER }
        cmd.state = EnemyState.TRACTOR_BEAMING
        cmd.x = sim.player.x
        cmd.y = SwarmConstants.TRACTOR_BEAM_STOP_Y
        cmd.tractorTimer = SwarmConstants.TRACTOR_BEAM_TELEGRAPH_S + 0.2f
        sim.tractorBeam.activeCommanderId = cmd.id

        sim.step(SimInput(), SwarmConstants.FIXED_STEP)
        assertEquals(2, sim.player.lives)
        assertFalse(sim.player.alive)
        assertEquals(CapturedShipState.BEING_PULLED, sim.captured.state)
        assertEquals(cmd.id, sim.captured.commanderId)
        assertTrue(sim.pendingEvents.any { it is SimEvent.ShipCaptured })
    }

    @Test
    fun tractorBeamCaptureOnLastLifeEndsGame() {
        val sim = SwarmSimulation(seed = 7L)
        sim.startNewRun(GameMode.CLASSIC)
        sim.player.lives = 1
        sim.player.respawnInvulnTimer = 0f
        val cmd = sim.enemies.first { it.type == EnemyType.COMMANDER }
        cmd.state = EnemyState.TRACTOR_BEAMING
        cmd.x = sim.player.x
        cmd.y = SwarmConstants.TRACTOR_BEAM_STOP_Y
        cmd.tractorTimer = SwarmConstants.TRACTOR_BEAM_TELEGRAPH_S + 0.2f
        sim.tractorBeam.activeCommanderId = cmd.id

        sim.step(SimInput(), SwarmConstants.FIXED_STEP)
        assertEquals(GamePhase.GAME_OVER, sim.phase)
        assertEquals(0, sim.player.lives)
    }

    @Test
    fun destroyingDivingCaptorCommanderRescuesAndDocksDualFighter() {
        val sim = SwarmSimulation(seed = 8L)
        sim.startNewRun(GameMode.DELUXE)
        sim.player.respawnInvulnTimer = 0f
        val cmd = sim.enemies.first { it.type == EnemyType.COMMANDER }
        cmd.state = EnemyState.TRACTOR_BEAMING
        cmd.x = 270f
        cmd.y = 420f
        cmd.hp = 1

        sim.captured.state = CapturedShipState.DOCKED_ABOVE_COMMANDER
        sim.captured.commanderId = cmd.id
        sim.captured.x = cmd.x
        sim.captured.y = cmd.y + 34f

        // Fire shot directly into diving/beaming captor
        sim.playerShots.add(PlayerShot(900, 900, cmd.x, cmd.y - 4f, 0f, SwarmConstants.PLAYER_SHOT_SPEED, 10, false, 0f))
        for (tick in 0 until 120) {
            sim.step(SimInput(), SwarmConstants.FIXED_STEP)
        }

        assertTrue("Expected rescued Dual Fighter", sim.player.isDualFighter)
        assertEquals(CapturedShipState.NONE, sim.captured.state)
        assertTrue(sim.pendingEvents.any { it is SimEvent.ShipRescued })
        assertTrue(sim.score >= 1_400)
    }

    @Test
    fun destroyingParkedCaptorCommanderTriggersRoguePassNoDock() {
        val sim = SwarmSimulation(seed = 9L)
        sim.startNewRun(GameMode.CLASSIC)
        sim.player.x = 60f // keep player clear of rogue pass downward trajectory
        val cmd = sim.enemies.first { it.type == EnemyType.COMMANDER }
        cmd.state = EnemyState.FORMATION
        cmd.x = 270f
        cmd.y = 800f
        cmd.hp = 1

        sim.captured.state = CapturedShipState.DOCKED_ABOVE_COMMANDER
        sim.captured.commanderId = cmd.id
        sim.captured.x = cmd.x
        sim.captured.y = cmd.y + 34f

        sim.tractorBeam.onCaptorDestroyed(cmd, sim.captured, sim.pendingEvents)
        assertEquals(CapturedShipState.ROGUE_DESCENDING, sim.captured.state)
        assertFalse(sim.player.isDualFighter)

        // Advance until rogue ship exits bottom and sets rejoin flag
        for (tick in 0 until 260) {
            sim.step(SimInput(), SwarmConstants.FIXED_STEP)
            if (sim.captured.pendingRejoinNextWave) break
        }
        assertTrue(sim.captured.pendingRejoinNextWave)
        assertFalse(sim.player.isDualFighter)
    }

    @Test
    fun friendlyFireDestroysCapturedShipAndForfeitsRescue() {
        val sim = SwarmSimulation(seed = 10L)
        sim.startNewRun(GameMode.CLASSIC)
        val cmd = sim.enemies.first { it.type == EnemyType.COMMANDER }
        cmd.state = EnemyState.FORMATION
        val nextPos = SplinePaths.formationOffsetPosition(cmd.slotIndex, sim.waveTime + SwarmConstants.FIXED_STEP)
        cmd.x = nextPos.x
        cmd.y = nextPos.y

        sim.captured.state = CapturedShipState.DOCKED_ABOVE_COMMANDER
        sim.captured.commanderId = cmd.id
        sim.captured.x = nextPos.x
        sim.captured.y = nextPos.y + 34f

        sim.playerShots.add(PlayerShot(901, 901, nextPos.x, nextPos.y + 28f, 0f, SwarmConstants.PLAYER_SHOT_SPEED, 10, false, 0f))
        sim.step(SimInput(), SwarmConstants.FIXED_STEP)

        assertEquals(CapturedShipState.NONE, sim.captured.state)
        assertFalse(sim.player.isDualFighter)
        assertEquals(1_000, sim.score)
    }

    @Test
    fun dualFighterHitDowngradesToSingleWithoutLosingLife() {
        val sim = SwarmSimulation(seed = 11L)
        sim.startNewRun(GameMode.DELUXE)
        sim.player.lives = 3
        sim.player.isDualFighter = true
        sim.player.respawnInvulnTimer = 0f

        sim.enemyShots.add(EnemyShot(sim.player.x - SwarmConstants.DUAL_HULL_HALF_SPAN, sim.player.y, 0f, -200f))
        sim.step(SimInput(), SwarmConstants.FIXED_STEP)

        assertFalse(sim.player.isDualFighter)
        assertTrue(sim.player.alive)
        assertEquals(3, sim.player.lives)
        assertTrue(sim.player.respawnInvulnTimer > 0.5f)
    }

    @Test
    fun energyShieldAbsorbsLethalHitCleanly() {
        val sim = SwarmSimulation(seed = 12L)
        sim.startNewRun(GameMode.DELUXE)
        sim.player.lives = 2
        sim.player.shieldCharges = 1
        sim.player.respawnInvulnTimer = 0f

        sim.enemyShots.add(EnemyShot(sim.player.x, sim.player.y, 0f, -200f))
        sim.step(SimInput(), SwarmConstants.FIXED_STEP)

        assertEquals(0, sim.player.shieldCharges)
        assertEquals(2, sim.player.lives)
        assertTrue(sim.player.alive)
        assertTrue(sim.player.respawnInvulnTimer > 0.5f)
    }

    @Test
    fun waveAdvanceWaitsForRogueDescendingCapturedShipToExit() {
        val sim = SwarmSimulation(seed = 13L)
        sim.startNewRun(GameMode.CLASSIC, startWave = 1)
        sim.player.x = 60f
        val cmd = sim.enemies.first { it.type == EnemyType.COMMANDER }
        for (e in sim.enemies) {
            if (e.id != cmd.id) e.alive = false
        }
        cmd.state = EnemyState.FORMATION
        cmd.x = 270f
        cmd.y = 820f
        cmd.hp = 1

        sim.captured.state = CapturedShipState.DOCKED_ABOVE_COMMANDER
        sim.captured.commanderId = cmd.id
        sim.captured.x = cmd.x
        sim.captured.y = cmd.y + 34f

        // Kill parked captor as the last enemy
        cmd.alive = false
        sim.tractorBeam.onCaptorDestroyed(cmd, sim.captured, sim.pendingEvents)
        assertEquals(CapturedShipState.ROGUE_DESCENDING, sim.captured.state)

        // Step 1.5s (> 0.85s normal wave advance delay): rogue ship is still descending so wave must NOT advance yet
        for (tick in 0 until 90) {
            sim.step(SimInput(), SwarmConstants.FIXED_STEP)
        }
        assertEquals(1, sim.waveNumber)
        assertEquals(CapturedShipState.ROGUE_DESCENDING, sim.captured.state)

        // Step until rogue finishes exiting + wave advances to wave 2
        for (tick in 0 until 320) {
            sim.step(SimInput(), SwarmConstants.FIXED_STEP)
            if (sim.waveNumber == 2) break
        }
        assertEquals(2, sim.waveNumber)
    }

    @Test
    fun beginWaveNormalizesDockedCapturedShipOnWarpToNonStandardWave() {
        val sim = SwarmSimulation(seed = 14L)
        sim.startNewRun(GameMode.DELUXE, startWave = 5)
        val cmd = sim.enemies.first { it.type == EnemyType.COMMANDER }
        sim.captured.state = CapturedShipState.DOCKED_ABOVE_COMMANDER
        sim.captured.commanderId = cmd.id
        sim.captured.x = cmd.x
        sim.captured.y = cmd.y + 34f

        // Warp to wave 8 (BOSS wave)
        sim.beginWave(8)

        assertEquals(CapturedShipState.NONE, sim.captured.state)
        assertEquals(-1, sim.captured.commanderId)
        assertTrue(sim.captured.pendingRejoinNextWave)
    }
}
