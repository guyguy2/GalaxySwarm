package com.happypuppy.galaxyswarm.sim

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FormationAndMorphTest {
    @Test
    fun standardWaveSpawnsExact40EnemyArmadaComposition() {
        val sim = SwarmSimulation(seed = 20L)
        sim.startNewRun(GameMode.DELUXE, startWave = 1)

        assertEquals(40, sim.enemies.size)
        assertEquals(4, sim.enemies.count { it.type == EnemyType.COMMANDER })
        assertEquals(16, sim.enemies.count { it.type == EnemyType.ESCORT })
        assertEquals(20, sim.enemies.count { it.type == EnemyType.DRONE })
    }

    @Test
    fun bezierEntryCompletesIntoBreathingFormation() {
        val sim = SwarmSimulation(seed = 21L)
        sim.startNewRun(GameMode.CLASSIC, startWave = 1)

        // Advance ~8 seconds of simulation time without player shots
        for (i in 0 until 480) {
            sim.step(SimInput(), SwarmConstants.FIXED_STEP)
        }

        val entered = sim.enemies.count {
            it.alive && it.state != EnemyState.QUEUED && it.state != EnemyState.ENTERING
        }
        assertEquals(40, entered)
    }

    @Test
    fun commanderTakesTwoHitsToDestroy() {
        val sim = SwarmSimulation(seed = 22L)
        sim.startNewRun(GameMode.DELUXE, startWave = 1)
        val cmd = sim.enemies.first { it.type == EnemyType.COMMANDER }
        cmd.state = EnemyState.FORMATION
        val pos1 = SplinePaths.formationOffsetPosition(cmd.slotIndex, sim.waveTime + SwarmConstants.FIXED_STEP)
        cmd.x = pos1.x
        cmd.y = pos1.y

        sim.playerShots.add(PlayerShot(500, 500, pos1.x, pos1.y - 6f, 0f, SwarmConstants.PLAYER_SHOT_SPEED, 10, false, 0f))
        sim.step(SimInput(), SwarmConstants.FIXED_STEP)
        assertTrue(cmd.alive)
        assertEquals(1, cmd.hp)
        assertTrue(sim.pendingEvents.any { it is SimEvent.CommanderArmorHit })

        val pos2 = SplinePaths.formationOffsetPosition(cmd.slotIndex, sim.waveTime + SwarmConstants.FIXED_STEP)
        sim.playerShots.add(PlayerShot(501, 501, pos2.x, pos2.y - 6f, 0f, SwarmConstants.PLAYER_SHOT_SPEED, 10, false, 0f))
        sim.step(SimInput(), SwarmConstants.FIXED_STEP)
        assertFalse(cmd.alive)
        assertEquals(150, sim.score)
    }

    @Test
    fun divingCommanderEscortCombosAward400_800_1600() {
        val ai = FormationAndWaveAi()
        // Alone -> 400
        val cmdSolo = EnemyUnit(1, EnemyType.COMMANDER, 0, 0, 0, 1, 2, EnemyState.DIVING, 200f, 500f, escortGroupId = 10, initialEscortCount = 0)
        assertEquals(400, ai.scoreForEnemyKill(cmdSolo, listOf(cmdSolo)).first)

        // 1 escort killed alongside -> 800
        val cmdOne = EnemyUnit(2, EnemyType.COMMANDER, 0, 0, 0, 1, 2, EnemyState.DIVING, 200f, 500f, escortGroupId = 11, initialEscortCount = 1)
        val escDead = EnemyUnit(3, EnemyType.ESCORT, 4, 0, 1, 1, 1, EnemyState.DIVING, 220f, 500f, escortGroupId = 11, alive = false)
        assertEquals(800, ai.scoreForEnemyKill(cmdOne, listOf(cmdOne, escDead)).first)

        // 2 escorts killed alongside -> 1600
        val cmdTwo = EnemyUnit(4, EnemyType.COMMANDER, 0, 0, 0, 1, 2, EnemyState.DIVING, 200f, 500f, escortGroupId = 12, initialEscortCount = 2)
        val esc1 = EnemyUnit(5, EnemyType.ESCORT, 4, 0, 1, 1, 1, EnemyState.DIVING, 220f, 500f, escortGroupId = 12, alive = false)
        val esc2 = EnemyUnit(6, EnemyType.ESCORT, 5, 0, 2, 1, 1, EnemyState.DIVING, 180f, 500f, escortGroupId = 12, alive = false)
        assertEquals(1_600, ai.scoreForEnemyKill(cmdTwo, listOf(cmdTwo, esc1, esc2)).first)
    }

    @Test
    fun wave4PlusDivingDroneMorphsIntoTriadAndAwardsClearBonus() {
        val sim = SwarmSimulation(seed = 24L)
        sim.startNewRun(GameMode.CLASSIC, startWave = 5)
        val morphDrone = sim.enemies.first { it.canMorph }
        morphDrone.state = EnemyState.DIVING
        morphDrone.diveStartX = 270f
        morphDrone.diveStartY = 640f
        morphDrone.diveTargetX = 270f
        morphDrone.pathProgress = 0.25f

        for (tick in 0 until 35) {
            sim.step(SimInput(), SwarmConstants.FIXED_STEP)
        }

        val morphedTriad = sim.enemies.filter { it.alive && (it.type == EnemyType.DRAGONFLY || it.type == EnemyType.SCORPION) }
        assertEquals(3, morphedTriad.size)

        // Destroy all 3 triad units and verify +1000 clear bonus on the last one
        for (unit in morphedTriad) {
            sim.playerShots.add(PlayerShot(800 + unit.id, 800 + unit.id, unit.x, unit.y - 4f, 0f, SwarmConstants.PLAYER_SHOT_SPEED, 10, false, 0f))
        }
        sim.step(SimInput(), SwarmConstants.FIXED_STEP)
        // 160 + 160 + 1160 = 1480
        assertEquals(1_480, sim.score)
    }

    @Test
    fun fewRemainingEnemiesEscalateIntoContinuousDiving() {
        val sim = SwarmSimulation(seed = 25L)
        sim.startNewRun(GameMode.CLASSIC, startWave = 1)
        for (i in 4 until sim.enemies.size) {
            sim.enemies[i].alive = false
        }
        for (i in 0 until 4) {
            sim.enemies[i].state = EnemyState.FORMATION
        }
        sim.formationAi.diveTimer = 0.01f
        sim.step(SimInput(), SwarmConstants.FIXED_STEP)

        assertTrue(sim.enemies.take(4).any { it.state == EnemyState.DIVING })
    }
}
