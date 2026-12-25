package com.happypuppy.galaxyswarm.sim

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BossAndSimulationTest {
    @Test
    fun allFourSectorBossesSpawnWithExpectedTypesAndPatterns() {
        val expected = listOf(
            4 to BossType.DREADNOUGHT_CARRIER,
            8 to BossType.HIVE_QUEEN_MANTIS,
            12 to BossType.SIEGE_CRUISER_LEVIATHAN,
            16 to BossType.OVERMIND_CORE,
        )
        for ((wave, bossType) in expected) {
            val sim = SwarmSimulation(seed = 50L + wave)
            sim.startNewRun(GameMode.DELUXE, startWave = wave)
            assertEquals(WaveKind.BOSS, sim.currentWaveSpec.kind)
            val b = sim.boss
            assertNotNull(b)
            assertEquals(bossType, b!!.type)
            if (bossType == BossType.DREADNOUGHT_CARRIER) {
                assertEquals(2, b.pods.size)
            }
            // Step until boss reaches targetY and fires
            for (t in 0 until 240) {
                sim.player.respawnInvulnTimer = 2f
                sim.step(SimInput(), SwarmConstants.FIXED_STEP)
            }
            assertTrue(b.y <= b.targetY + 35f)
            assertTrue(sim.enemyShots.isNotEmpty() || sim.enemies.isNotEmpty())
        }
    }

    @Test
    fun leviathanBarrierBlocksNormalShotsWhileNovaBombPierces() {
        val sim = SwarmSimulation(seed = 55L)
        sim.startNewRun(GameMode.DELUXE, startWave = 12)
        val b = sim.boss!!
        b.y = b.targetY
        b.barrierActive = true
        val startHp = b.hp

        sim.playerShots.add(PlayerShot(1, 1, b.x, b.y - 10f, 0f, SwarmConstants.PLAYER_SHOT_SPEED, 10, false, 0f))
        sim.step(SimInput(), SwarmConstants.FIXED_STEP)
        assertEquals(startHp, b.hp)

        sim.player.novaBombs = 1
        assertTrue(sim.triggerNovaBomb())
        assertEquals(startHp - 120, b.hp)
        assertEquals(0, sim.player.novaBombs)
    }

    @Test
    fun veteranLoop2PlusScalesVelocityAndScoreMultiplier() {
        val loop1 = SectorCatalog.waveSpecFor(1, GameMode.DELUXE)
        val loop2 = SectorCatalog.waveSpecFor(17, GameMode.DELUXE)
        assertEquals(1, loop1.loopNumber)
        assertEquals(2, loop2.loopNumber)
        assertEquals(1.0f, loop1.velocityScale, 0.001f)
        assertEquals(1.2f, loop2.velocityScale, 0.001f)
        assertEquals(1.5f, loop2.scoreMultiplier, 0.001f)
    }

    @Test
    fun extraLivesAwardedAt20kAnd70kAnd140kUpToCap5() {
        val sim = SwarmSimulation(seed = 58L)
        sim.startNewRun(GameMode.CLASSIC)
        assertEquals(3, sim.player.lives)

        sim.awardScore(20_000, 270f, 500f)
        assertEquals(4, sim.player.lives)

        sim.awardScore(50_000, 270f, 500f) // 70,000 total
        assertEquals(5, sim.player.lives)

        sim.awardScore(70_000, 270f, 500f) // 140,000 total -> capped at 5
        assertEquals(5, sim.player.lives)
    }

    @Test
    fun fixedTimestepEngineClampsLargeDeltaTime() {
        val engine = SwarmEngine(seed = 59L)
        engine.launchSortie()
        engine.sim.player.x = 270f
        engine.update(10.0f, SimInput(moveDir = 1))
        val moved = engine.sim.player.x - 270f
        val maxExpected = engine.sim.player.speed() * (SwarmConstants.FIXED_STEP * 3) + 1f
        assertTrue("Expected clamped step <= $maxExpected, got $moved", moved <= maxExpected)
    }

    @Test
    fun highRefreshRateFramesPreserveDragDeltaAndNovaTapUntilSubstep() {
        val engine = SwarmEngine(seed = 60L)
        engine.launchSortie()
        engine.sim.player.x = 270f
        engine.sim.player.novaBombs = 2

        // Frame 1 at 120 Hz: accumulator < FIXED_STEP (0 substeps)
        engine.update(1f / 120f, SimInput(dragDeltaX = 3.5f, triggerNova = true))
        // Frame 2 at 120 Hz: accumulator >= FIXED_STEP (1 substep executes)
        engine.update(1f / 120f, SimInput())

        assertEquals(273.5f, engine.sim.player.x, 0.01f)
        assertEquals(1, engine.sim.player.novaBombs)
    }

    @Test
    fun novaSmartBombDestroysFullHealthTwoHpCommanders() {
        val sim = SwarmSimulation(seed = 61L)
        sim.startNewRun(GameMode.DELUXE, startWave = 1)
        sim.player.novaBombs = 1

        val commander = sim.enemies.first { it.type == EnemyType.COMMANDER }
        commander.state = EnemyState.FORMATION
        commander.hp = 2
        commander.alive = true

        assertTrue(sim.triggerNovaBomb())
        assertFalse("Full-health 2-HP Commander must be destroyed by Nova Smart Bomb", commander.alive)
        assertEquals(0, sim.player.novaBombs)
    }

    @Test
    fun tallViewportExtendsShotDespawnAndBossSpawnAboveVisibleTop() {
        val sim = SwarmSimulation(seed = 62L)
        sim.visibleTopY = 1100f
        sim.hudCeilingY = 964f
        sim.startNewRun(GameMode.DELUXE, startWave = 4)

        val boss = sim.boss!!
        assertTrue("Boss spawn y (${boss.y}) must be above visibleTopY (1100f)", boss.y > 1100f)

        // Player shot at y = 930f (above 16:9 HUD_BOTTOM_Y=892, but below 20:9 hudCeilingY=964) must stay alive
        sim.playerShots.add(PlayerShot(1, 1, 270f, 930f, 0f, 100f, 10, false, 0f))
        sim.step(SimInput(), SwarmConstants.FIXED_STEP)
        assertEquals("Shot below 20:9 HUD ceiling must not despawn in mid-air", 1, sim.playerShots.size)
    }

    @Test
    fun fillHudSnapshotMatchesBuildHudSnapshotWithoutReplacingContainer() {
        val engine = SwarmEngine(seed = 63L)
        engine.launchSortie(startWave = 4)
        engine.sim.player.credits = 500
        engine.sim.setPhaseDirect(GamePhase.SHOP)

        val scratch = HudSnapshot()
        val first = engine.fillSnapshot(scratch)
        val second = engine.fillSnapshot(scratch)
        assertTrue("fillSnapshot must mutate and return the same scratch instance", first === scratch && second === scratch)
        assertTrue("Cached shop offers list should be reused when unchanged", first.shopOffers === second.shopOffers)
        assertEquals(engine.snapshot(), scratch)
    }

    @Test
    fun saveCodecRoundTripsAndRecoversSafelyFromCorruption() {
        val original = SavedState(
            highScoreDeluxe = 42_500,
            highScoreClassic = 18_900,
            lastMode = GameMode.CLASSIC,
            settings = SwarmSettings(
                sfxEnabled = false,
                musicMode = MusicMode.AMIGA_PAULA,
                hapticsEnabled = false,
                controlLayout = ControlLayout.BUTTONS,
                autoFire = false,
                reducedMotion = true,
            ),
        )
        val encoded = SwarmSaveCodec.encode(original)
        val decoded = SwarmSaveCodec.decode(encoded)
        assertEquals(original, decoded)

        assertEquals(SavedState(), SwarmSaveCodec.decode(null))
        assertEquals(SavedState(), SwarmSaveCodec.decode("CORRUPT_PAYLOAD"))
        val partial = SwarmSaveCodec.decode("SSV1|-999|1234|UNKNOWN_MODE|nope|UNKNOWN_MUSIC")
        assertEquals(0, partial.highScoreDeluxe)
        assertEquals(1234, partial.highScoreClassic)
        assertEquals(GameMode.DELUXE, partial.lastMode)
        assertEquals(MusicMode.ARCADE_16BIT, partial.settings.musicMode)
    }
}
