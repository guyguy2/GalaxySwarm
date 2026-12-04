package com.happypuppy.galaxyswarm.sim

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Pure-Kotlin Starfighter movement, weapon tier volley generation, and hit/downgrade resolution.
 * Zero android.* or com.badlogic.gdx.* imports.
 */
class FighterController {
    private val activeVolleyIds = HashSet<Int>(16)

    fun updatePlayer(
        player: PlayerState,
        mode: GameMode,
        input: SimInput,
        shots: MutableList<PlayerShot>,
        enemyShots: MutableList<EnemyShot>,
        events: MutableList<SimEvent>,
        nextId: () -> Int,
        dt: Float,
    ) {
        if (player.scoreX2Timer > 0f) player.scoreX2Timer = (player.scoreX2Timer - dt).coerceAtLeast(0f)
        if (player.rapidBoostTimer > 0f) player.rapidBoostTimer = (player.rapidBoostTimer - dt).coerceAtLeast(0f)
        if (player.magnetTimer > 0f) player.magnetTimer = (player.magnetTimer - dt).coerceAtLeast(0f)
        if (player.mirrorJamTimer > 0f) player.mirrorJamTimer = (player.mirrorJamTimer - dt).coerceAtLeast(0f)
        if (player.respawnInvulnTimer > 0f) player.respawnInvulnTimer = (player.respawnInvulnTimer - dt).coerceAtLeast(0f)
        if (player.fireCooldownTimer > 0f) player.fireCooldownTimer = (player.fireCooldownTimer - dt).coerceAtLeast(0f)
        if (player.muzzleFlashTimer > 0f) player.muzzleFlashTimer = (player.muzzleFlashTimer - dt).coerceAtLeast(0f)

        if (!player.alive) {
            if (player.lives > 0 && player.respawnTimer > 0f) {
                player.respawnTimer -= dt
                if (player.respawnTimer <= 0f) {
                    player.alive = true
                    player.x = SwarmConstants.WORLD_W * 0.5f
                    player.y = SwarmConstants.PLAYER_Y
                    player.respawnInvulnTimer = 2.4f
                    clearShotsNearSpawn(enemyShots, player.x, player.y)
                }
            }
            return
        }

        val speed = player.speed()
        val maxStep = speed * dt
        val jamSign = if (player.mirrorJamTimer > 0f) -1f else 1f

        val rawDx = when {
            abs(input.dragDeltaX) > 0.0001f -> input.dragDeltaX.coerceIn(-maxStep, maxStep)
            input.moveDir != 0 -> input.moveDir.toFloat() * maxStep
            else -> 0f
        }
        player.x = (player.x + rawDx * jamSign).coerceIn(player.minX(), player.maxX())

        if (input.firing && player.fireCooldownTimer <= 0f) {
            tryFire(player, mode, shots, events, nextId)
        }
    }

    fun tryFire(
        player: PlayerState,
        mode: GameMode,
        shots: MutableList<PlayerShot>,
        events: MutableList<SimEvent>,
        nextId: () -> Int,
    ): Boolean {
        if (!player.alive || player.fireCooldownTimer > 0f) return false

        activeVolleyIds.clear()
        for (i in shots.indices) {
            val s = shots[i]
            if (s.alive) activeVolleyIds.add(s.volleyId)
        }
        val cap = player.effectiveVolleyCap(mode)
        if (activeVolleyIds.size >= cap) return false

        val volleyId = nextId()
        val tier = if (mode == GameMode.CLASSIC) 1 else player.weaponLevel.coerceIn(1, SwarmConstants.MAX_WEAPON_LEVEL)
        if (player.isDualFighter) {
            spawnHullVolley(player.x - SwarmConstants.DUAL_HULL_HALF_SPAN, player.y + 22f, tier, volleyId, shots, nextId)
            spawnHullVolley(player.x + SwarmConstants.DUAL_HULL_HALF_SPAN, player.y + 22f, tier, volleyId, shots, nextId)
        } else {
            spawnHullVolley(player.x, player.y + 22f, tier, volleyId, shots, nextId)
        }

        val baseCadence = if (player.rapidBoostTimer > 0f) 0.17f / 1.45f else 0.17f
        player.fireCooldownTimer = baseCadence
        player.muzzleFlashTimer = 0.08f
        events.add(if (tier >= 3) SimEvent.PlasmaShot else SimEvent.LaserShot)
        return true
    }

    private fun spawnHullVolley(
        originX: Float,
        originY: Float,
        tier: Int,
        volleyId: Int,
        shots: MutableList<PlayerShot>,
        nextId: () -> Int,
    ) {
        val speed = SwarmConstants.PLAYER_SHOT_SPEED
        when (tier) {
            1 -> {
                shots.add(PlayerShot(nextId(), volleyId, originX, originY, 0f, speed, damage = 10, isPlasma = false, splashRadius = 0f))
            }
            2 -> {
                shots.add(PlayerShot(nextId(), volleyId, originX - 7f, originY, 0f, speed, damage = 10, isPlasma = false, splashRadius = 0f))
                shots.add(PlayerShot(nextId(), volleyId, originX + 7f, originY, 0f, speed, damage = 10, isPlasma = false, splashRadius = 0f))
            }
            3 -> {
                val angles = floatArrayOf(-10f, 0f, 10f)
                for (deg in angles) {
                    val rad = deg * (PI.toFloat() / 180f)
                    shots.add(
                        PlayerShot(
                            id = nextId(),
                            volleyId = volleyId,
                            x = originX,
                            y = originY,
                            vx = sin(rad) * speed,
                            vy = cos(rad) * speed,
                            damage = 10,
                            isPlasma = false,
                            splashRadius = 0f,
                        ),
                    )
                }
            }
            else -> {
                val angles = floatArrayOf(-8f, 0f, 8f)
                for (deg in angles) {
                    val rad = deg * (PI.toFloat() / 180f)
                    shots.add(
                        PlayerShot(
                            id = nextId(),
                            volleyId = volleyId,
                            x = originX,
                            y = originY,
                            vx = sin(rad) * speed,
                            vy = cos(rad) * speed,
                            damage = 12,
                            isPlasma = true,
                            splashRadius = 18f,
                        ),
                    )
                }
            }
        }
    }

    /**
     * Applies a non-beam damage hit to the player fighter.
     * Returns true if the hit caused GAME_OVER.
     */
    fun applyPlayerHit(
        player: PlayerState,
        mode: GameMode,
        enemyShots: MutableList<EnemyShot>,
        explosions: MutableList<ExplosionFx>,
        events: MutableList<SimEvent>,
    ): Boolean {
        if (!player.alive || player.respawnInvulnTimer > 0f) return false

        if (player.shieldCharges > 0) {
            player.shieldCharges -= 1
            player.respawnInvulnTimer = 1.4f
            events.add(SimEvent.PowerupPickup)
            events.add(SimEvent.ScorePopup(player.x, player.y + 34f, "SHIELD!", isAccent = true))
            clearShotsNearSpawn(enemyShots, player.x, player.y)
            return false
        }

        if (player.isDualFighter) {
            player.isDualFighter = false
            player.respawnInvulnTimer = 1.2f
            player.x = player.x.coerceIn(SwarmConstants.SINGLE_MIN_X, SwarmConstants.SINGLE_MAX_X)
            explosions.add(ExplosionFx(player.x + SwarmConstants.DUAL_HULL_HALF_SPAN, player.y, scale = 1.1f))
            events.add(SimEvent.ExplosionLarge)
            clearShotsNearSpawn(enemyShots, player.x, player.y)
            return false
        }

        player.lives = (player.lives - 1).coerceAtLeast(0)
        player.alive = false
        explosions.add(ExplosionFx(player.x, player.y, scale = 1.4f))
        events.add(SimEvent.PlayerDie)
        clearShotsNearSpawn(enemyShots, player.x, player.y)

        if (mode == GameMode.DELUXE) {
            if (player.weaponLevel > 1) player.weaponLevel -= 1
            if (player.volleyCap > 2) player.volleyCap = (player.volleyCap - 2).coerceAtLeast(2)
        }

        if (player.lives <= 0) {
            player.respawnTimer = 0f
            return true
        }
        player.respawnTimer = 1.1f
        return false
    }

    fun overlapsPlayerHull(player: PlayerState, tx: Float, ty: Float, halfW: Float, halfH: Float): Boolean {
        if (!player.alive) return false
        val pw = SwarmConstants.PLAYER_HIT_W * 0.5f
        val ph = SwarmConstants.PLAYER_HIT_H * 0.5f
        if (player.isDualFighter) {
            val lx = player.x - SwarmConstants.DUAL_HULL_HALF_SPAN
            val rx = player.x + SwarmConstants.DUAL_HULL_HALF_SPAN
            return (abs(tx - lx) <= halfW + pw && abs(ty - player.y) <= halfH + ph) ||
                (abs(tx - rx) <= halfW + pw && abs(ty - player.y) <= halfH + ph)
        }
        return abs(tx - player.x) <= halfW + pw && abs(ty - player.y) <= halfH + ph
    }

    private fun clearShotsNearSpawn(enemyShots: MutableList<EnemyShot>, sx: Float, sy: Float) {
        val r2 = 160f * 160f
        for (i in enemyShots.indices) {
            val s = enemyShots[i]
            val dx = s.x - sx
            val dy = s.y - sy
            if (dx * dx + dy * dy <= r2) {
                s.alive = false
            }
        }
    }
}
