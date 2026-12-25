package com.happypuppy.galaxyswarm.sim

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DeluxeShopAndDropsTest {
    @Test
    fun shopOpensEveryFourthWaveInDeluxeOnlyWhenCreditsAtLeast150() {
        assertFalse(DeluxeShopAndDrops.shouldOpenShop(GameMode.CLASSIC, 4, 1_000))
        assertFalse(DeluxeShopAndDrops.shouldOpenShop(GameMode.DELUXE, 3, 1_000))
        assertFalse(DeluxeShopAndDrops.shouldOpenShop(GameMode.DELUXE, 4, 149))
        assertTrue(DeluxeShopAndDrops.shouldOpenShop(GameMode.DELUXE, 4, 150))
        assertTrue(DeluxeShopAndDrops.shouldOpenShop(GameMode.DELUXE, 8, 500))
    }

    @Test
    fun shopPurchasesDeductExactCreditsAndEnforceCaps() {
        val player = PlayerState(credits = 5_000, lives = 3)

        assertTrue(DeluxeShopAndDrops.purchase(ShopItemId.WEAPON_UPGRADE, player)) // 300 -> L2
        assertEquals(2, player.weaponLevel)
        assertTrue(DeluxeShopAndDrops.purchase(ShopItemId.WEAPON_UPGRADE, player)) // 600 -> L3
        assertTrue(DeluxeShopAndDrops.purchase(ShopItemId.WEAPON_UPGRADE, player)) // 1000 -> L4
        assertEquals(4, player.weaponLevel)
        assertFalse(DeluxeShopAndDrops.purchase(ShopItemId.WEAPON_UPGRADE, player)) // capped at L4

        assertTrue(DeluxeShopAndDrops.purchase(ShopItemId.VOLLEY_CAP, player)) // 200 -> 4
        assertTrue(DeluxeShopAndDrops.purchase(ShopItemId.VOLLEY_CAP, player)) // 450 -> 6
        assertTrue(DeluxeShopAndDrops.purchase(ShopItemId.VOLLEY_CAP, player)) // 800 -> 8
        assertEquals(8, player.volleyCap)
        assertFalse(DeluxeShopAndDrops.purchase(ShopItemId.VOLLEY_CAP, player))

        assertTrue(DeluxeShopAndDrops.purchase(ShopItemId.THRUSTER_SPEED, player)) // 180
        assertTrue(DeluxeShopAndDrops.purchase(ShopItemId.THRUSTER_SPEED, player)) // 360
        assertTrue(DeluxeShopAndDrops.purchase(ShopItemId.THRUSTER_SPEED, player)) // 600
        assertEquals(3, player.thrusterTier)
        assertFalse(DeluxeShopAndDrops.purchase(ShopItemId.THRUSTER_SPEED, player))

        // Remaining credits: 5000 - (300+600+1000) - (200+450+800) - (180+360+600) = 510
        assertEquals(510, player.credits)
        assertTrue(DeluxeShopAndDrops.purchase(ShopItemId.ENERGY_SHIELD, player)) // 250 -> 260 left
        assertEquals(1, player.shieldCharges)
        assertFalse(DeluxeShopAndDrops.purchase(ShopItemId.NOVA_BOMB, player)) // needs 300, only 260 left
    }

    @Test
    fun extraLettersGrantOneUpAndResetUponCompletingWord() {
        val sim = SwarmSimulation(seed = 30L)
        sim.startNewRun(GameMode.DELUXE)
        sim.player.lives = 3

        for (idx in 0 until 5) {
            sim.drops.add(DropEntity(900 + idx, DropType.EXTRA_LETTER, letterIndex = idx, x = sim.player.x, y = sim.player.y))
        }
        sim.step(SimInput(), SwarmConstants.FIXED_STEP)

        assertEquals(4, sim.player.lives)
        assertEquals(0, sim.player.extraLettersMask)
        assertTrue(sim.score >= 2_750)
        assertTrue(sim.pendingEvents.any { it is SimEvent.ExtraLife })
    }

    @Test
    fun cursedSkullShattersOnThirdHitForJackpot() {
        val sim = SwarmSimulation(seed = 31L)
        sim.startNewRun(GameMode.DELUXE)
        val skull = DropEntity(777, DropType.CURSED_SKULL, x = 270f, y = 400f)
        sim.drops.add(skull)

        for (hit in 0 until 3) {
            sim.playerShots.add(PlayerShot(800 + hit, 800 + hit, skull.x, skull.y - 6f, 0f, SwarmConstants.PLAYER_SHOT_SPEED, 10, false, 0f))
            sim.step(SimInput(), SwarmConstants.FIXED_STEP)
        }

        assertFalse(skull.alive)
        assertEquals(150, sim.player.credits)
        assertEquals(500, sim.score)
        assertTrue(sim.pendingEvents.any { it is SimEvent.SkullShatter })
        assertEquals(0f, sim.player.mirrorJamTimer, 0.001f)
    }

    @Test
    fun cursedSkullContactTriggersMirrorJam() {
        val sim = SwarmSimulation(seed = 32L)
        sim.startNewRun(GameMode.DELUXE)
        sim.drops.add(DropEntity(778, DropType.CURSED_SKULL, x = sim.player.x, y = sim.player.y))
        sim.step(SimInput(), SwarmConstants.FIXED_STEP)

        assertTrue(sim.player.mirrorJamTimer > 4.5f)
        assertTrue(sim.pendingEvents.any { it is SimEvent.SkullWarning })
    }

    @Test
    fun warpCapsuleSkipsTwoWavesAndAwardsBonus() {
        val sim = SwarmSimulation(seed = 33L)
        sim.startNewRun(GameMode.DELUXE, startWave = 5)
        sim.drops.add(DropEntity(779, DropType.WARP_CAPSULE, x = sim.player.x, y = sim.player.y))
        sim.step(SimInput(), SwarmConstants.FIXED_STEP)

        assertEquals(8, sim.waveNumber)
        assertTrue(sim.score >= 2_500)
    }

    @Test
    fun warpCapsuleWithTrailingDropsDoesNotThrowIndexOutOfBounds() {
        val sim = SwarmSimulation(seed = 34L)
        sim.startNewRun(GameMode.DELUXE, startWave = 5)
        sim.drops.add(DropEntity(780, DropType.WARP_CAPSULE, x = sim.player.x, y = sim.player.y))
        sim.drops.add(DropEntity(781, DropType.CREDIT_50, x = sim.player.x, y = sim.player.y))

        sim.step(SimInput(), SwarmConstants.FIXED_STEP)

        assertEquals(8, sim.waveNumber)
        assertTrue(sim.score >= 2_500)
    }

    @Test
    fun classicModeNeverRollsDeluxeDrops() {
        val rng = SplitMix64(44L)
        val player = PlayerState()
        for (i in 0 until 50) {
            assertNull(
                DeluxeShopAndDrops.rollDrop(
                    mode = GameMode.CLASSIC,
                    waveNumber = 5,
                    enemyType = EnemyType.COMMANDER,
                    player = player,
                    rng = rng,
                    nextId = { i },
                    x = 270f,
                    y = 500f,
                ),
            )
        }
    }
}
