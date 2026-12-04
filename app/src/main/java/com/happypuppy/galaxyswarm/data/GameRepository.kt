package com.happypuppy.galaxyswarm.data

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.Preferences
import com.happypuppy.galaxyswarm.sim.SavedState
import com.happypuppy.galaxyswarm.sim.SwarmSaveCodec

/**
 * Corruption-safe local Preferences persistence for Galaxy Swarm (zero PII, zero network).
 */
class GameRepository(
    prefsName: String = PREFS_NAME,
) {
    private val prefs: Preferences = Gdx.app.getPreferences(prefsName)

    fun load(): SavedState {
        val raw = try {
            prefs.getString(KEY_STATE, "")
        } catch (_: Exception) {
            ""
        }
        return SwarmSaveCodec.decode(raw)
    }

    fun save(state: SavedState) {
        try {
            prefs.putString(KEY_STATE, SwarmSaveCodec.encode(state))
            prefs.flush()
        } catch (_: Exception) {
            // Keep game resilient on storage errors.
        }
    }

    companion object {
        const val PREFS_NAME = "galaxy_swarm_prefs"
        private const val KEY_STATE = "save_v1"
    }
}
