package com.happypuppy.galaxyswarm.sim

import kotlin.math.hypot

/**
 * Deluxe mode collectible drop rolling, E-X-T-R-A letters, Cursed Skull, Warp,
 * and Space Outpost Shop upgrade economy.
 * Zero android.* or com.badlogic.gdx.* imports.
 */
object DeluxeShopAndDrops {
    private val WEAPON_COSTS = intArrayOf(300, 600, 1_000)
    private val VOLLEY_COSTS = intArrayOf(200, 450, 800)
    private val THRUSTER_COSTS = intArrayOf(180, 360, 600)
    private const val SHIELD_COST = 250
    private const val NOVA_COST = 300
    private const val EXTRA_LIFE_COST = 900
    private const val MIN_SHOP_CREDITS = 150

    fun shouldOpenShop(mode: GameMode, clearedWave: Int, credits: Int): Boolean {
        if (mode != GameMode.DELUXE) return false
        if (clearedWave <= 0 || clearedWave % 4 != 0) return false
        return credits >= MIN_SHOP_CREDITS
    }

    fun buildShopOffers(player: PlayerState): List<ShopItemOffer> {
        val weaponAtMax = player.weaponLevel >= SwarmConstants.MAX_WEAPON_LEVEL
        val weaponCost = if (weaponAtMax) 0 else WEAPON_COSTS[(player.weaponLevel - 1).coerceIn(0, 2)]
        val weaponSub = when (player.weaponLevel) {
            1 -> "Next: Dual Pulse (2x bolts)"
            2 -> "Next: Triple Spread Fan"
            3 -> "Next: Plasma Overdrive + Splash"
            else -> "Plasma Overdrive Maxed"
        }

        val volleyTier = ((player.volleyCap - 2) / 2).coerceIn(0, 3)
        val volleyAtMax = player.volleyCap >= SwarmConstants.MAX_VOLLEY_CAP
        val volleyCost = if (volleyAtMax) 0 else VOLLEY_COSTS[volleyTier]

        val thrusterAtMax = player.thrusterTier >= SwarmConstants.MAX_THRUSTER_TIER
        val thrusterCost = if (thrusterAtMax) 0 else THRUSTER_COSTS[player.thrusterTier.coerceIn(0, 2)]

        val shieldAtMax = player.shieldCharges >= SwarmConstants.MAX_SHIELDS
        val novaAtMax = player.novaBombs >= SwarmConstants.MAX_NOVA_BOMBS
        val lifeAtMax = player.lives >= SwarmConstants.MAX_LIVES

        return listOf(
            ShopItemOffer(
                id = ShopItemId.WEAPON_UPGRADE,
                title = "WEAPON TIER",
                subtitle = weaponSub,
                cost = weaponCost,
                currentTier = player.weaponLevel,
                maxTier = SwarmConstants.MAX_WEAPON_LEVEL,
                atMax = weaponAtMax,
                affordable = !weaponAtMax && player.credits >= weaponCost,
            ),
            ShopItemOffer(
                id = ShopItemId.VOLLEY_CAP,
                title = "VOLLEY CAP +2",
                subtitle = if (volleyAtMax) "8 Volleys Maxed" else "Cap ${player.volleyCap} -> ${player.volleyCap + 2} shots",
                cost = volleyCost,
                currentTier = volleyTier,
                maxTier = 3,
                atMax = volleyAtMax,
                affordable = !volleyAtMax && player.credits >= volleyCost,
            ),
            ShopItemOffer(
                id = ShopItemId.THRUSTER_SPEED,
                title = "THRUSTERS",
                subtitle = if (thrusterAtMax) "+36% Agility Maxed" else "+12% Horizontal Speed",
                cost = thrusterCost,
                currentTier = player.thrusterTier,
                maxTier = SwarmConstants.MAX_THRUSTER_TIER,
                atMax = thrusterAtMax,
                affordable = !thrusterAtMax && player.credits >= thrusterCost,
            ),
            ShopItemOffer(
                id = ShopItemId.ENERGY_SHIELD,
                title = "ENERGY SHIELD",
                subtitle = "Blocks next lethal hit (${player.shieldCharges}/${SwarmConstants.MAX_SHIELDS})",
                cost = SHIELD_COST,
                currentTier = player.shieldCharges,
                maxTier = SwarmConstants.MAX_SHIELDS,
                atMax = shieldAtMax,
                affordable = !shieldAtMax && player.credits >= SHIELD_COST,
            ),
            ShopItemOffer(
                id = ShopItemId.NOVA_BOMB,
                title = "NOVA SMART BOMB",
                subtitle = "Screen EMP blast (${player.novaBombs}/${SwarmConstants.MAX_NOVA_BOMBS})",
                cost = NOVA_COST,
                currentTier = player.novaBombs,
                maxTier = SwarmConstants.MAX_NOVA_BOMBS,
                atMax = novaAtMax,
                affordable = !novaAtMax && player.credits >= NOVA_COST,
            ),
            ShopItemOffer(
                id = ShopItemId.EXTRA_LIFE,
                title = "EXTRA FIGHTER",
                subtitle = "+1 Reserve Life (${player.lives}/${SwarmConstants.MAX_LIVES})",
                cost = EXTRA_LIFE_COST,
                currentTier = player.lives,
                maxTier = SwarmConstants.MAX_LIVES,
                atMax = lifeAtMax,
                affordable = !lifeAtMax && player.credits >= EXTRA_LIFE_COST,
            ),
        )
    }

    fun purchase(itemId: ShopItemId, player: PlayerState): Boolean {
        val offer = buildShopOffers(player).firstOrNull { it.id == itemId } ?: return false
        if (offer.atMax || !offer.affordable) return false
        player.credits -= offer.cost
        when (itemId) {
            ShopItemId.WEAPON_UPGRADE -> player.weaponLevel = (player.weaponLevel + 1).coerceAtMost(SwarmConstants.MAX_WEAPON_LEVEL)
            ShopItemId.VOLLEY_CAP -> player.volleyCap = (player.volleyCap + 2).coerceAtMost(SwarmConstants.MAX_VOLLEY_CAP)
            ShopItemId.THRUSTER_SPEED -> player.thrusterTier = (player.thrusterTier + 1).coerceAtMost(SwarmConstants.MAX_THRUSTER_TIER)
            ShopItemId.ENERGY_SHIELD -> player.shieldCharges = (player.shieldCharges + 1).coerceAtMost(SwarmConstants.MAX_SHIELDS)
            ShopItemId.NOVA_BOMB -> player.novaBombs = (player.novaBombs + 1).coerceAtMost(SwarmConstants.MAX_NOVA_BOMBS)
            ShopItemId.EXTRA_LIFE -> player.lives = (player.lives + 1).coerceAtMost(SwarmConstants.MAX_LIVES)
        }
        return true
    }

    fun nextMissingLetterIndex(mask: Int): Int {
        for (i in 0 until 5) {
            if ((mask and (1 shl i)) == 0) return i
        }
        return 0
    }

    fun rollDrop(
        mode: GameMode,
        waveNumber: Int,
        enemyType: EnemyType,
        player: PlayerState,
        rng: SplitMix64,
        nextId: () -> Int,
        x: Float,
        y: Float,
    ): DropEntity? {
        if (mode != GameMode.DELUXE) return null
        val chance = when (enemyType) {
            EnemyType.COMMANDER -> 0.85f
            EnemyType.ESCORT -> 0.34f
            EnemyType.DRAGONFLY, EnemyType.SCORPION -> 0.48f
            EnemyType.DRONE -> 0.24f
        }
        if (rng.nextFloat() > chance) return null

        val roll = rng.nextFloat()
        val type = when {
            roll < 0.34f -> DropType.CREDIT_50
            roll < 0.50f -> DropType.CREDIT_100
            roll < 0.56f -> DropType.CREDIT_250
            roll < 0.68f -> DropType.EXTRA_LETTER
            roll < 0.75f -> DropType.SCORE_X2
            roll < 0.82f -> DropType.RAPID_BOOST
            roll < 0.88f -> DropType.SHIELD_ORB
            roll < 0.93f -> DropType.MAGNET_PULSE
            roll < 0.96f && waveNumber >= 5 -> DropType.WARP_CAPSULE
            else -> DropType.CURSED_SKULL
        }
        val letterIndex = if (type == DropType.EXTRA_LETTER) nextMissingLetterIndex(player.extraLettersMask) else 0
        return DropEntity(
            id = nextId(),
            type = type,
            letterIndex = letterIndex,
            x = x.coerceIn(30f, SwarmConstants.WORLD_W - 30f),
            y = y,
        )
    }

    fun updateDrops(
        drops: MutableList<DropEntity>,
        player: PlayerState,
        dt: Float,
    ) {
        var i = drops.lastIndex
        while (i >= 0) {
            val drop = drops[i]
            if (!drop.alive) {
                drops.removeAt(i)
                i--
                continue
            }
            drop.age += dt
            if (drop.hitFlashTimer > 0f) drop.hitFlashTimer = (drop.hitFlashTimer - dt).coerceAtLeast(0f)

            val magnetAttract = player.alive && player.magnetTimer > 0f &&
                (drop.type == DropType.CREDIT_50 ||
                    drop.type == DropType.CREDIT_100 ||
                    drop.type == DropType.CREDIT_250 ||
                    drop.type == DropType.EXTRA_LETTER)
            if (magnetAttract) {
                val dx = player.x - drop.x
                val dy = player.y - drop.y
                val dist = hypot(dx, dy).coerceAtLeast(1f)
                val pullSpeed = 340f
                drop.vx = (dx / dist) * pullSpeed
                drop.vy = (dy / dist) * pullSpeed
            } else {
                drop.vx = 0f
                drop.vy = -SwarmConstants.DROP_FALL_SPEED
            }

            drop.x += drop.vx * dt
            drop.y += drop.vy * dt
            if (drop.y < -36f) {
                drops.removeAt(i)
            }
            i--
        }
    }
}
