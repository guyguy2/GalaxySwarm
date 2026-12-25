package com.happypuppy.galaxyswarm.sim

import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/**
 * Pure-Kotlin Bezier curves, 40-slot formation layout, and dive/challenge paths.
 * Zero android.* or com.badlogic.gdx.* imports.
 */
data class Vec2(val x: Float, val y: Float)

data class CubicBezier(
    val p0: Vec2,
    val p1: Vec2,
    val p2: Vec2,
    val p3: Vec2,
) {
    fun eval(t: Float): Vec2 {
        val u = t.coerceIn(0f, 1f)
        val inv = 1f - u
        val inv2 = inv * inv
        val u2 = u * u
        val b0 = inv2 * inv
        val b1 = 3f * inv2 * u
        val b2 = 3f * inv * u2
        val b3 = u2 * u
        return Vec2(
            x = b0 * p0.x + b1 * p1.x + b2 * p2.x + b3 * p3.x,
            y = b0 * p0.y + b1 * p1.y + b2 * p2.y + b3 * p3.y,
        )
    }

    fun tangentAngleDeg(t: Float): Float {
        val u = t.coerceIn(0.01f, 0.99f)
        val inv = 1f - u
        val dx = 3f * inv * inv * (p1.x - p0.x) +
            6f * inv * u * (p2.x - p1.x) +
            3f * u * u * (p3.x - p2.x)
        val dy = 3f * inv * inv * (p1.y - p0.y) +
            6f * inv * u * (p2.y - p1.y) +
            3f * u * u * (p3.y - p2.y)
        if (dx == 0f && dy == 0f) return 180f
        // 0 deg = facing UP (+Y), 180 deg = facing DOWN (-Y)
        return Math.toDegrees(atan2(dx.toDouble(), dy.toDouble())).toFloat()
    }
}

object SplinePaths {
    private const val COLS = 10
    private const val COL_SPACING = 44f
    private const val FORMATION_LEFT_X = 72f // 72 + 9*44 = 468 (centered in 540)
    private val ROW_Y = floatArrayOf(826f, 774f, 728f, 678f, 632f)

    /**
     * Slot layout (40 slots):
     * 0..3:   Row 0 Commanders (cols 3, 4, 5, 6)
     * 4..11:  Row 1 Escorts (cols 1..8)
     * 12..19: Row 2 Escorts (cols 1..8)
     * 20..29: Row 3 Drones (cols 0..9)
     * 30..39: Row 4 Drones (cols 0..9)
     */
    fun formationSlotBasePosition(slotIndex: Int): Vec2 {
        val (row, col) = when {
            slotIndex in 0..3 -> 0 to (3 + slotIndex)
            slotIndex in 4..11 -> 1 to (1 + (slotIndex - 4))
            slotIndex in 12..19 -> 2 to (1 + (slotIndex - 12))
            slotIndex in 20..29 -> 3 to (slotIndex - 20)
            else -> 4 to ((slotIndex - 30).coerceIn(0, COLS - 1))
        }
        return Vec2(
            x = FORMATION_LEFT_X + col * COL_SPACING,
            y = ROW_Y[row],
        )
    }

    fun formationOffsetPosition(slotIndex: Int, waveTime: Float): Vec2 {
        val base = formationSlotBasePosition(slotIndex)
        val swayX = sin(waveTime * 1.15f) * 26f
        val centerOffsetX = base.x - SwarmConstants.WORLD_W * 0.5f
        val centerOffsetY = base.y - 728f
        val breath = 1f + 0.045f * (0.5f + 0.5f * sin(waveTime * 2.1f))
        return Vec2(
            x = SwarmConstants.WORLD_W * 0.5f + centerOffsetX * breath + swayX,
            y = 728f + centerOffsetY * breath,
        )
    }

    fun evaluateEntryPosition(
        squadIndex: Int,
        t: Float,
        targetX: Float,
        targetY: Float,
        spawnTopY: Float = SwarmConstants.WORLD_H,
    ): Pair<Vec2, Float> {
        val u = t.coerceIn(0f, 1f)
        val topEdge = maxOf(SwarmConstants.WORLD_H, spawnTopY)
        val bezier = when (squadIndex % 5) {
            0 -> CubicBezier(
                p0 = Vec2(SwarmConstants.WORLD_W * 0.5f - 70f, topEdge + 40f),
                p1 = Vec2(90f, 640f),
                p2 = Vec2(420f, 470f),
                p3 = Vec2(targetX, targetY),
            )
            1 -> CubicBezier(
                p0 = Vec2(-40f, 380f),
                p1 = Vec2(210f, 320f),
                p2 = Vec2(330f, 540f),
                p3 = Vec2(targetX, targetY),
            )
            2 -> CubicBezier(
                p0 = Vec2(SwarmConstants.WORLD_W + 40f, 380f),
                p1 = Vec2(330f, 320f),
                p2 = Vec2(210f, 540f),
                p3 = Vec2(targetX, targetY),
            )
            3 -> CubicBezier(
                p0 = Vec2(SwarmConstants.WORLD_W * 0.5f + 70f, topEdge + 40f),
                p1 = Vec2(450f, 640f),
                p2 = Vec2(120f, 470f),
                p3 = Vec2(targetX, targetY),
            )
            else -> CubicBezier(
                p0 = Vec2(SwarmConstants.WORLD_W * 0.5f, topEdge + 50f),
                p1 = Vec2(60f, 540f),
                p2 = Vec2(480f, 540f),
                p3 = Vec2(targetX, targetY),
            )
        }
        return bezier.eval(u) to bezier.tangentAngleDeg(u)
    }

    fun evaluateChallengePosition(
        squadIndex: Int,
        t: Float,
        spawnTopY: Float = SwarmConstants.WORLD_H,
    ): Pair<Vec2, Float> {
        val u = t.coerceIn(0f, 1f)
        val topEdge = maxOf(SwarmConstants.WORLD_H, spawnTopY)
        val bezier = when (squadIndex % 5) {
            0 -> CubicBezier(
                p0 = Vec2(-36f, 540f),
                p1 = Vec2(160f, 780f),
                p2 = Vec2(380f, 300f),
                p3 = Vec2(SwarmConstants.WORLD_W + 40f, 640f),
            )
            1 -> CubicBezier(
                p0 = Vec2(SwarmConstants.WORLD_W + 36f, 540f),
                p1 = Vec2(380f, 780f),
                p2 = Vec2(160f, 300f),
                p3 = Vec2(-40f, 640f),
            )
            2 -> CubicBezier(
                p0 = Vec2(110f, topEdge + 36f),
                p1 = Vec2(70f, 360f),
                p2 = Vec2(470f, 360f),
                p3 = Vec2(430f, topEdge + 40f),
            )
            3 -> CubicBezier(
                p0 = Vec2(-36f, 760f),
                p1 = Vec2(270f, 240f),
                p2 = Vec2(270f, 240f),
                p3 = Vec2(SwarmConstants.WORLD_W + 40f, 760f),
            )
            else -> CubicBezier(
                p0 = Vec2(270f, topEdge + 40f),
                p1 = Vec2(40f, 520f),
                p2 = Vec2(500f, 440f),
                p3 = Vec2(270f, -45f),
            )
        }
        return bezier.eval(u) to bezier.tangentAngleDeg(u)
    }

    fun evaluateDivePosition(
        startX: Float,
        startY: Float,
        targetX: Float,
        t: Float,
        swaySign: Float,
    ): Pair<Vec2, Float> {
        val u = t.coerceIn(0f, 1.25f)
        val y = startY - u * (startY + 45f)
        val swoop = sin(u * PI.toFloat() * 2.1f) * 66f * swaySign
        val baseDrift = startX + (targetX - startX) * u.coerceIn(0f, 1f)
        val x = (baseDrift + swoop).coerceIn(22f, SwarmConstants.WORLD_W - 22f)
        val dx = (targetX - startX) + cos(u * PI.toFloat() * 2.1f) * 66f * PI.toFloat() * 2.1f * swaySign
        val dy = -(startY + 45f)
        val angle = Math.toDegrees(atan2(dx.toDouble(), dy.toDouble())).toFloat()
        return Vec2(x, y) to angle
    }
}
