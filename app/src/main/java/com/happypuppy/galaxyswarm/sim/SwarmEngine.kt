package com.happypuppy.galaxyswarm.sim

/**
 * Pure-Kotlin fixed-timestep accumulator (60 Hz) wrapping SwarmSimulation.
 * Zero android.* or com.badlogic.gdx.* imports.
 */
class SwarmEngine(
    seed: Long = 0x5A7A_5EA2_1981_1995L,
    initialPhase: GamePhase = GamePhase.INTRO,
) {
    val sim = SwarmSimulation(seed)
    private var accumulator: Float = 0f

    var selectedMode: GameMode = GameMode.DELUXE
    var settings: SwarmSettings = SwarmSettings()

    init {
        sim.setPhaseDirect(initialPhase)
    }

    fun applySavedState(saved: SavedState) {
        sim.highScoreDeluxe = saved.highScoreDeluxe
        sim.highScoreClassic = saved.highScoreClassic
        selectedMode = saved.lastMode
        settings = saved.settings
    }

    fun toSavedState(): SavedState = SavedState(
        highScoreDeluxe = sim.highScoreDeluxe,
        highScoreClassic = sim.highScoreClassic,
        lastMode = selectedMode,
        settings = settings,
    )

    fun finishIntro() {
        if (sim.phase == GamePhase.INTRO) {
            sim.setPhaseDirect(GamePhase.READY)
        }
    }

    fun selectMode(mode: GameMode) {
        selectedMode = mode
    }

    fun launchSortie(startWave: Int = 1) {
        accumulator = 0f
        sim.startNewRun(selectedMode, startWave)
    }

    fun pauseGame() {
        if (sim.phase == GamePhase.PLAYING) {
            sim.setPhaseDirect(GamePhase.PAUSED)
        }
    }

    fun resumeGame() {
        if (sim.phase == GamePhase.PAUSED) {
            sim.setPhaseDirect(GamePhase.PLAYING)
        }
    }

    fun returnToTitle() {
        accumulator = 0f
        sim.setPhaseDirect(GamePhase.READY)
    }

    fun resetHighScores() {
        sim.highScoreDeluxe = 0
        sim.highScoreClassic = 0
    }

    fun update(rawDt: Float, input: SimInput) {
        val dt = rawDt.coerceIn(0f, SwarmConstants.MAX_FRAME_DT)
        if (sim.phase != GamePhase.PLAYING) {
            accumulator = 0f
            return
        }

        accumulator += dt
        var substeps = 0
        var firstSubstep = true
        while (accumulator >= SwarmConstants.FIXED_STEP && substeps < SwarmConstants.MAX_SUBSTEPS) {
            val stepInput = if (firstSubstep) {
                input
            } else {
                input.copy(dragDeltaX = 0f, triggerNova = false)
            }
            sim.step(stepInput, SwarmConstants.FIXED_STEP)
            accumulator -= SwarmConstants.FIXED_STEP
            substeps++
            firstSubstep = false
        }
        if (substeps >= SwarmConstants.MAX_SUBSTEPS) {
            accumulator = 0f
        }
    }

    fun drainEvents(out: MutableList<SimEvent>) {
        if (sim.pendingEvents.isEmpty()) return
        out.addAll(sim.pendingEvents)
        sim.pendingEvents.clear()
    }

    fun snapshot(): HudSnapshot = sim.buildHudSnapshot()
}
