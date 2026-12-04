package com.happypuppy.galaxyswarm.sim

/**
 * Corruption-safe pure-Kotlin persistence codec for Galaxy Swarm settings and high scores.
 * Zero android.* or com.badlogic.gdx.* imports.
 */
object SwarmSaveCodec {
    private const val PREFIX = "SSV1"

    fun encode(state: SavedState): String {
        val s = state.settings
        return listOf(
            PREFIX,
            state.highScoreDeluxe.coerceAtLeast(0).toString(),
            state.highScoreClassic.coerceAtLeast(0).toString(),
            state.lastMode.name,
            s.sfxEnabled.toString(),
            s.musicMode.name,
            s.hapticsEnabled.toString(),
            s.controlLayout.name,
            s.autoFire.toString(),
            s.reducedMotion.toString(),
        ).joinToString("|")
    }

    fun decode(raw: String?): SavedState {
        if (raw.isNullOrBlank()) return SavedState()
        val parts = raw.trim().split("|")
        if (parts.isEmpty() || parts[0] != PREFIX) return SavedState()

        val highDeluxe = parts.getOrNull(1)?.toIntOrNull()?.coerceAtLeast(0) ?: 0
        val highClassic = parts.getOrNull(2)?.toIntOrNull()?.coerceAtLeast(0) ?: 0
        val lastMode = parseEnum(parts.getOrNull(3), GameMode.DELUXE)
        val sfx = parseBoolean(parts.getOrNull(4), true)
        val musicMode = parseEnum(parts.getOrNull(5), MusicMode.ARCADE_16BIT)
        val haptics = parseBoolean(parts.getOrNull(6), true)
        val layout = parseEnum(parts.getOrNull(7), ControlLayout.DRAG)
        val autoFire = parseBoolean(parts.getOrNull(8), true)
        val reducedMotion = parseBoolean(parts.getOrNull(9), false)

        return SavedState(
            highScoreDeluxe = highDeluxe,
            highScoreClassic = highClassic,
            lastMode = lastMode,
            settings = SwarmSettings(
                sfxEnabled = sfx,
                musicMode = musicMode,
                hapticsEnabled = haptics,
                controlLayout = layout,
                autoFire = autoFire,
                reducedMotion = reducedMotion,
            ),
        )
    }

    private fun parseBoolean(raw: String?, fallback: Boolean): Boolean = when (raw?.lowercase()) {
        "true" -> true
        "false" -> false
        else -> fallback
    }

    private inline fun <reified T : Enum<T>> parseEnum(raw: String?, fallback: T): T {
        if (raw.isNullOrBlank()) return fallback
        return enumValues<T>().firstOrNull { it.name == raw } ?: fallback
    }
}
