package com.happypuppy.galaxyswarm.audio

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.audio.Music
import com.badlogic.gdx.audio.Sound
import com.happypuppy.galaxyswarm.sim.GamePhase
import com.happypuppy.galaxyswarm.sim.MusicMode
import com.happypuppy.galaxyswarm.sim.SimEvent
import com.happypuppy.galaxyswarm.sim.SwarmSettings
import com.happypuppy.galaxyswarm.sim.WaveKind
import kotlin.math.cos
import kotlin.math.sin

/**
 * Cooldown-throttled 24-SFX WAV pool, tractor beam loop lifecycle, 3-mode music switcher,
 * haptics, and reduced-motion-gated trauma screen shake.
 */
class SwarmAudioController {
    private val sounds = mutableMapOf<String, Sound>()
    private val lastPlayedMs = mutableMapOf<String, Long>()

    private var titleMusic: Music? = null
    private var waveMusic: Music? = null
    private var bossMusic: Music? = null
    private var shopMusic: Music? = null
    private var activeMusic: Music? = null

    private var tractorBeamLoopId: Long = -1L
    private var trauma: Float = 0f
    private var shakeTime: Float = 0f

    var shakeOffsetX: Float = 0f
        private set
    var shakeOffsetY: Float = 0f
        private set

    init {
        val sfxNames = listOf(
            "laser_shot",
            "plasma_shot",
            "enemy_dive_warble",
            "enemy_hit",
            "commander_armor_hit",
            "explosion_small",
            "explosion_large",
            "boss_explode",
            "tractor_beam_loop",
            "ship_captured",
            "ship_rescued_fanfare",
            "challenge_start",
            "challenge_perfect",
            "meteor_crack",
            "credit_pickup",
            "extra_letter",
            "powerup_pickup",
            "skull_warning",
            "skull_shatter",
            "nova_bomb",
            "shop_buy",
            "extra_life",
            "player_die",
            "ui_click",
        )
        for (name in sfxNames) {
            sounds[name] = Gdx.audio.newSound(Gdx.files.internal("sfx/$name.wav"))
        }

        titleMusic = loadMusic("music/title_theme.wav")
        waveMusic = loadMusic("music/wave_theme.wav")
        bossMusic = loadMusic("music/boss_theme.wav")
        shopMusic = loadMusic("music/shop_theme.wav")
    }

    private fun loadMusic(path: String): Music =
        Gdx.audio.newMusic(Gdx.files.internal(path)).apply {
            isLooping = true
            volume = 0.72f
        }

    fun handleEvents(
        events: List<SimEvent>,
        settings: SwarmSettings,
        systemReducedMotion: Boolean,
    ) {
        val allowShake = !(settings.reducedMotion || systemReducedMotion)
        for (i in events.indices) {
            when (val ev = events[i]) {
                SimEvent.LaserShot -> playSfx("laser_shot", settings, volume = 0.58f, cooldownMs = 45L)
                SimEvent.PlasmaShot -> playSfx("plasma_shot", settings, volume = 0.65f, cooldownMs = 55L)
                SimEvent.EnemyDive -> playSfx("enemy_dive_warble", settings, volume = 0.65f, cooldownMs = 220L)
                SimEvent.EnemyHit -> playSfx("enemy_hit", settings, volume = 0.60f, cooldownMs = 45L)
                SimEvent.CommanderArmorHit -> playSfx("commander_armor_hit", settings, volume = 0.78f, cooldownMs = 60L)
                SimEvent.ExplosionSmall -> {
                    playSfx("explosion_small", settings, volume = 0.68f, cooldownMs = 50L)
                    if (allowShake) addTrauma(0.14f)
                }
                SimEvent.ExplosionLarge -> {
                    playSfx("explosion_large", settings, volume = 0.84f, cooldownMs = 70L)
                    vibrate(settings, 26)
                    if (allowShake) addTrauma(0.32f)
                }
                SimEvent.BossExplode -> {
                    playSfx("boss_explode", settings, volume = 0.95f, cooldownMs = 200L)
                    vibrate(settings, 70)
                    if (allowShake) addTrauma(0.65f)
                }
                SimEvent.TractorBeamStart -> startTractorBeamLoop(settings)
                SimEvent.TractorBeamStop -> stopTractorBeamLoop()
                SimEvent.ShipCaptured -> {
                    stopTractorBeamLoop()
                    playSfx("ship_captured", settings, volume = 0.92f, cooldownMs = 150L)
                    vibrate(settings, 45)
                }
                SimEvent.ShipRescued -> {
                    playSfx("ship_rescued_fanfare", settings, volume = 0.92f, cooldownMs = 200L)
                    vibrate(settings, 35)
                }
                SimEvent.ChallengeStart -> playSfx("challenge_start", settings, volume = 0.85f, cooldownMs = 250L)
                SimEvent.ChallengePerfect -> playSfx("challenge_perfect", settings, volume = 0.95f, cooldownMs = 300L)
                SimEvent.MeteorCrack -> {
                    playSfx("meteor_crack", settings, volume = 0.72f, cooldownMs = 45L)
                    if (allowShake) addTrauma(0.12f)
                }
                SimEvent.CreditPickup -> playSfx("credit_pickup", settings, volume = 0.74f, cooldownMs = 45L)
                is SimEvent.ExtraLetter -> playSfx("extra_letter", settings, volume = 0.86f, cooldownMs = 55L, pitch = 0.95f + ev.letterIndex * 0.05f)
                SimEvent.PowerupPickup -> playSfx("powerup_pickup", settings, volume = 0.88f, cooldownMs = 60L)
                SimEvent.SkullWarning -> {
                    playSfx("skull_warning", settings, volume = 0.85f, cooldownMs = 120L)
                    vibrate(settings, 40)
                }
                SimEvent.SkullShatter -> {
                    playSfx("skull_shatter", settings, volume = 0.90f, cooldownMs = 80L)
                    if (allowShake) addTrauma(0.28f)
                }
                SimEvent.NovaBomb -> {
                    playSfx("nova_bomb", settings, volume = 0.95f, cooldownMs = 200L)
                    vibrate(settings, 60)
                    if (allowShake) addTrauma(0.60f)
                }
                SimEvent.ShopBuy -> playSfx("shop_buy", settings, volume = 0.86f, cooldownMs = 60L)
                SimEvent.ExtraLife -> playSfx("extra_life", settings, volume = 0.94f, cooldownMs = 200L)
                SimEvent.PlayerDie -> {
                    stopTractorBeamLoop()
                    playSfx("player_die", settings, volume = 0.94f, cooldownMs = 180L)
                    vibrate(settings, 80)
                    if (allowShake) addTrauma(0.55f)
                }
                SimEvent.UiClick -> playSfx("ui_click", settings, volume = 0.72f, cooldownMs = 35L)
                is SimEvent.ScorePopup -> Unit
            }
        }
    }

    fun playUiClick(settings: SwarmSettings) {
        playSfx("ui_click", settings, volume = 0.72f, cooldownMs = 35L)
    }

    fun syncMusic(
        phase: GamePhase,
        waveKind: WaveKind,
        settings: SwarmSettings,
        splashActive: Boolean,
    ) {
        if (splashActive || settings.musicMode == MusicMode.OFF) {
            switchMusicTo(null)
            return
        }

        val desired: Music? = when (settings.musicMode) {
            MusicMode.OFF -> null
            MusicMode.AMIGA_PAULA -> when (phase) {
                GamePhase.READY, GamePhase.GAME_OVER, GamePhase.SECTOR_CLEAR -> titleMusic
                GamePhase.SHOP -> shopMusic
                else -> null // Amiga Paula: SFX-only during active waves and boss battles
            }
            MusicMode.ARCADE_16BIT -> when (phase) {
                GamePhase.READY, GamePhase.GAME_OVER -> titleMusic
                GamePhase.SHOP, GamePhase.CHALLENGE_SUMMARY, GamePhase.SECTOR_CLEAR -> shopMusic
                GamePhase.PLAYING -> if (waveKind == WaveKind.BOSS) bossMusic else waveMusic
                GamePhase.PAUSED, GamePhase.INTRO -> null
            }
        }
        switchMusicTo(desired)
    }

    fun updateShake(dt: Float, reducedMotion: Boolean) {
        if (reducedMotion || trauma <= 0.001f) {
            trauma = 0f
            shakeOffsetX = 0f
            shakeOffsetY = 0f
            return
        }
        shakeTime += dt
        val mag = trauma * trauma * 10f
        shakeOffsetX = sin(shakeTime * 53f) * mag
        shakeOffsetY = cos(shakeTime * 61f) * mag
        trauma = (trauma - dt * 1.9f).coerceAtLeast(0f)
    }

    fun pauseAll() {
        stopTractorBeamLoop()
        activeMusic?.pause()
    }

    fun stopTractorBeamLoop() {
        if (tractorBeamLoopId != -1L) {
            sounds["tractor_beam_loop"]?.stop(tractorBeamLoopId)
            tractorBeamLoopId = -1L
        }
    }

    fun dispose() {
        stopTractorBeamLoop()
        for (s in sounds.values) s.dispose()
        sounds.clear()
        titleMusic?.dispose()
        waveMusic?.dispose()
        bossMusic?.dispose()
        shopMusic?.dispose()
        activeMusic = null
    }

    private fun startTractorBeamLoop(settings: SwarmSettings) {
        if (!settings.sfxEnabled) return
        stopTractorBeamLoop()
        val s = sounds["tractor_beam_loop"] ?: return
        tractorBeamLoopId = s.loop(0.70f)
    }

    private fun playSfx(
        key: String,
        settings: SwarmSettings,
        volume: Float = 0.8f,
        cooldownMs: Long = 50L,
        pitch: Float = 1f,
    ) {
        if (!settings.sfxEnabled) return
        val now = System.currentTimeMillis()
        val prev = lastPlayedMs[key] ?: 0L
        if (now - prev < cooldownMs) return
        lastPlayedMs[key] = now
        sounds[key]?.play(volume, pitch, 0f)
    }

    private fun vibrate(settings: SwarmSettings, ms: Int) {
        if (!settings.hapticsEnabled) return
        try {
            Gdx.input.vibrate(ms, false)
        } catch (_: Exception) {
            // Safe fallback if vibration unsupported.
        }
    }

    private fun addTrauma(amount: Float) {
        trauma = (trauma + amount).coerceIn(0f, 1f)
    }

    private fun switchMusicTo(target: Music?) {
        if (activeMusic === target) {
            if (target != null && !target.isPlaying) {
                target.play()
            }
            return
        }
        activeMusic?.pause()
        activeMusic = target
        if (target != null && !target.isPlaying) {
            target.play()
        }
    }
}
