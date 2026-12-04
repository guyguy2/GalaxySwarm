package com.happypuppy.galaxyswarm.sim

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChallengeAndMeteorStormTest {
    @Test
    fun challengingStageSpawns40NonFiringTargetsAndAwardsPerfect10000Bonus() {
        val sim = SwarmSimulation(seed = 40L)
        sim.startNewRun(GameMode.DELUXE, startWave = 3)
        assertEquals(WaveKind.CHALLENGE, sim.currentWaveSpec.kind)
        assertEquals(40, sim.enemies.size)

        // Destroy all 40 challenge targets as they become active
        var ticks = 0
        while (sim.phase == GamePhase.PLAYING && ticks < 1_800) {
            for (e in sim.enemies) {
                if (e.alive && e.state != EnemyState.QUEUED) {
                    sim.playerShots.add(PlayerShot(9000 + ticks, 9000 + ticks, e.x, e.y - 4f, 0f, SwarmConstants.PLAYER_SHOT_SPEED, 10, false, 0f))
                    break
                }
            }
            sim.step(SimInput(), SwarmConstants.FIXED_STEP)
            assertEquals(0, sim.enemyShots.size) // Non-firing stage
            ticks++
        }

        assertEquals(GamePhase.CHALLENGE_SUMMARY, sim.phase)
        val summary = sim.lastChallengeSummary
        assertNotNull(summary)
        assertEquals(40, summary!!.hits)
        assertTrue(summary.isPerfect)
        assertEquals(14_000, summary.bonusPoints)
        assertTrue(sim.score >= 14_000)
        assertTrue(sim.pendingEvents.any { it is SimEvent.ChallengePerfect })
    }

    @Test
    fun challengingStagePartialClearDoesNotAwardPerfectBonus() {
        val sim = SwarmSimulation(seed = 41L)
        sim.startNewRun(GameMode.CLASSIC, startWave = 3)
        for (tick in 0 until 2_000) {
            if (sim.phase == GamePhase.CHALLENGE_SUMMARY) break
            if (sim.challengeHits < 10 && sim.playerShots.isEmpty()) {
                val active = sim.enemies.firstOrNull {
                    it.alive && it.state != EnemyState.QUEUED && it.x in 30f..510f
                }
                if (active != null) {
                    sim.playerShots.add(PlayerShot(100 + tick, 100 + tick, active.x, active.y - 4f, 0f, SwarmConstants.PLAYER_SHOT_SPEED, 10, false, 0f))
                }
            }
            sim.step(SimInput(), SwarmConstants.FIXED_STEP)
        }
        val summary = sim.lastChallengeSummary!!
        assertEquals(10, summary.hits)
        assertFalse(summary.isPerfect)
        assertEquals(1_000, summary.bonusPoints)
    }

    @Test
    fun meteorStormSpawnsCratesAndCompletesIntoSummary() {
        val sim = SwarmSimulation(seed = 42L)
        sim.startNewRun(GameMode.DELUXE, startWave = 6)
        assertEquals(WaveKind.METEOR_STORM, sim.currentWaveSpec.kind)

        // Break a manually spawned Treasure Crate
        val crate = MeteorEntity(888, 270f, 500f, 0f, -150f, 22f, 2, 2, isTreasureCrate = true)
        sim.meteors.add(crate)
        sim.playerShots.add(PlayerShot(1, 1, 270f, 492f, 0f, SwarmConstants.PLAYER_SHOT_SPEED, 10, false, 0f))
        sim.step(SimInput(), SwarmConstants.FIXED_STEP)
        sim.playerShots.add(PlayerShot(2, 2, crate.x, crate.y - 6f, 0f, SwarmConstants.PLAYER_SHOT_SPEED, 10, false, 0f))
        sim.step(SimInput(), SwarmConstants.FIXED_STEP)

        assertEquals(1, sim.stormCratesBroken)
        assertTrue(sim.drops.any { it.type == DropType.EXTRA_LETTER })
        assertTrue(sim.drops.any { it.type == DropType.CREDIT_100 })

        // Fast-forward rest of Meteor Storm (keep player safe via invuln)
        for (t in 0 until 1_600) {
            sim.player.respawnInvulnTimer = 2f
            if (sim.phase == GamePhase.CHALLENGE_SUMMARY) break
            sim.step(SimInput(), SwarmConstants.FIXED_STEP)
        }
        assertEquals(GamePhase.CHALLENGE_SUMMARY, sim.phase)
        assertTrue(sim.lastChallengeSummary!!.isMeteorStorm)
    }

    @Test
    fun deluxeAndClassicFollowDistinctWaveCadencesAcrossWaves1To16() {
        val deluxeKinds = (1..16).map { SectorCatalog.waveSpecFor(it, GameMode.DELUXE).kind }
        assertEquals(WaveKind.CHALLENGE, deluxeKinds[2]) // Wave 3
        assertEquals(WaveKind.BOSS, deluxeKinds[3]) // Wave 4
        assertEquals(WaveKind.METEOR_STORM, deluxeKinds[5]) // Wave 6
        assertEquals(WaveKind.BOSS, deluxeKinds[7]) // Wave 8
        assertEquals(WaveKind.CHALLENGE, deluxeKinds[9]) // Wave 10
        assertEquals(WaveKind.BOSS, deluxeKinds[11]) // Wave 12
        assertEquals(WaveKind.METEOR_STORM, deluxeKinds[13]) // Wave 14
        assertEquals(WaveKind.BOSS, deluxeKinds[15]) // Wave 16

        val classicKinds = (1..16).map { SectorCatalog.waveSpecFor(it, GameMode.CLASSIC).kind }
        assertEquals(WaveKind.CHALLENGE, classicKinds[2]) // Wave 3
        assertEquals(WaveKind.CHALLENGE, classicKinds[6]) // Wave 7
        assertEquals(WaveKind.CHALLENGE, classicKinds[10]) // Wave 11
        assertEquals(WaveKind.CHALLENGE, classicKinds[14]) // Wave 15
        assertTrue(classicKinds.none { it == WaveKind.BOSS || it == WaveKind.METEOR_STORM })
    }
}
