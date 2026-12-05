package com.happypuppy.galaxyswarm

import com.badlogic.gdx.ApplicationAdapter
import com.badlogic.gdx.Gdx
import com.badlogic.gdx.Input
import com.badlogic.gdx.graphics.GL20
import com.badlogic.gdx.graphics.g2d.SpriteBatch
import com.badlogic.gdx.graphics.glutils.ShapeRenderer
import com.badlogic.gdx.utils.viewport.ExtendViewport
import com.happypuppy.galaxyswarm.audio.SwarmAudioController
import com.happypuppy.galaxyswarm.data.GameRepository
import com.happypuppy.galaxyswarm.input.SwarmInputController
import com.happypuppy.galaxyswarm.render.StarfieldRenderer
import com.happypuppy.galaxyswarm.render.SwarmRenderer
import com.happypuppy.galaxyswarm.render.SwarmSprites
import com.happypuppy.galaxyswarm.sim.GamePhase
import com.happypuppy.galaxyswarm.sim.SimEvent
import com.happypuppy.galaxyswarm.sim.SwarmConstants
import com.happypuppy.galaxyswarm.sim.SwarmEngine
import com.happypuppy.galaxyswarm.sim.WaveKind
import com.happypuppy.galaxyswarm.ui.AppBuildInfo
import com.happypuppy.galaxyswarm.ui.GameUiPalette
import com.happypuppy.galaxyswarm.ui.StartupSplashController
import com.happypuppy.galaxyswarm.ui.SwarmHudAndModals

/**
 * Thin libGDX ApplicationAdapter coordinating ExtendViewport(540, 960),
 * pure-Kotlin SwarmEngine, rendering, audio, persistence, and Option A UI.
 */
class GalaxySwarmGdxGame(
    private val buildInfo: AppBuildInfo = AppBuildInfo(),
    private val onOpenPrivacyPolicy: () -> Unit = {},
    private val onRateApp: () -> Unit = {},
    private val onFirstFrameRendered: () -> Unit = {},
) : ApplicationAdapter() {
    private lateinit var viewport: ExtendViewport
    private lateinit var batch: SpriteBatch
    private lateinit var shapes: ShapeRenderer
    private lateinit var sprites: SwarmSprites
    private lateinit var starfield: StarfieldRenderer
    private lateinit var renderer: SwarmRenderer
    private lateinit var audio: SwarmAudioController
    private lateinit var repository: GameRepository
    private lateinit var engine: SwarmEngine
    private lateinit var splash: StartupSplashController
    private lateinit var ui: SwarmHudAndModals
    private lateinit var inputController: SwarmInputController

    private val frameEvents = mutableListOf<SimEvent>()
    private var elapsed: Float = 0f
    private var notifiedFirstFrame: Boolean = false
    private var lastSavedDeluxeBest: Int = 0
    private var lastSavedClassicBest: Int = 0

    override fun create() {
        viewport = ExtendViewport(SwarmConstants.WORLD_W, SwarmConstants.WORLD_H)
        batch = SpriteBatch()
        shapes = ShapeRenderer()
        sprites = SwarmSprites()
        starfield = StarfieldRenderer()
        renderer = SwarmRenderer()
        audio = SwarmAudioController()
        repository = GameRepository()
        engine = SwarmEngine(initialPhase = GamePhase.INTRO)
        splash = StartupSplashController()

        val saved = repository.load()
        engine.applySavedState(saved)
        lastSavedDeluxeBest = saved.highScoreDeluxe
        lastSavedClassicBest = saved.highScoreClassic

        ui = SwarmHudAndModals(
            engine = engine,
            buildInfo = buildInfo,
            onPlayClickSfx = { audio.playUiClick(engine.settings) },
            onSaveSettings = { repository.save(engine.toSavedState()) },
            onOpenPrivacyPolicy = onOpenPrivacyPolicy,
            onRateApp = onRateApp,
        )

        inputController = SwarmInputController(
            viewport = viewport,
            engine = engine,
            renderer = renderer,
            isModalBlocking = { splash.isActive || ui.isModalBlocking() },
            onTapWorld = { wx, wy ->
                if (splash.isActive) {
                    if (splash.skip()) {
                        engine.finishIntro()
                    }
                } else {
                    ui.handleTap(wx, wy)
                }
            },
            onBackPressed = {
                if (splash.isActive) {
                    if (splash.skip()) {
                        engine.finishIntro()
                    }
                } else {
                    ui.handleBackKey()
                }
            },
        )
        Gdx.input.inputProcessor = inputController
        Gdx.input.setCatchKey(Input.Keys.BACK, true)
    }

    override fun resize(width: Int, height: Int) {
        viewport.update(width, height, true)
    }

    override fun render() {
        val rawDt = Gdx.graphics.deltaTime
        val dt = rawDt.coerceIn(0f, SwarmConstants.MAX_FRAME_DT)
        elapsed += dt

        val sysReduced = buildInfo.isSystemReducedMotion()
        val effectiveReducedMotion = engine.settings.reducedMotion || sysReduced

        if (splash.isActive) {
            splash.step(rawDt, effectiveReducedMotion)
            if (!splash.isActive) {
                engine.finishIntro()
            }
        }

        val simInput = inputController.consumeSimInput()
        engine.update(rawDt, simInput)

        frameEvents.clear()
        engine.drainEvents(frameEvents)
        if (frameEvents.isNotEmpty()) {
            audio.handleEvents(frameEvents, engine.settings, sysReduced)
        }

        val snap = engine.snapshot()
        if (snap.highScoreDeluxe > lastSavedDeluxeBest || snap.highScoreClassic > lastSavedClassicBest) {
            lastSavedDeluxeBest = snap.highScoreDeluxe
            lastSavedClassicBest = snap.highScoreClassic
            repository.save(engine.toSavedState())
        }

        audio.syncMusic(snap.phase, snap.waveKind, engine.settings, splash.isActive)
        audio.updateShake(dt, effectiveReducedMotion)

        val starSpeed = when {
            snap.phase == GamePhase.PLAYING && snap.waveKind == WaveKind.METEOR_STORM -> 3.0f
            snap.phase == GamePhase.PLAYING -> 1.15f
            else -> 0.45f
        }
        starfield.update(dt, starSpeed, effectiveReducedMotion)

        // Apply camera trauma shake offset cleanly
        val cam = viewport.camera
        val baseCamX = viewport.worldWidth * 0.5f
        val baseCamY = viewport.worldHeight * 0.5f
        cam.position.set(baseCamX + audio.shakeOffsetX, baseCamY + audio.shakeOffsetY, 0f)
        cam.update()

        Gdx.gl.glClearColor(GameUiPalette.BG_CANVAS.r, GameUiPalette.BG_CANVAS.g, GameUiPalette.BG_CANVAS.b, 1f)
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT)

        batch.projectionMatrix = cam.combined
        shapes.projectionMatrix = cam.combined

        val worldW = viewport.worldWidth
        val worldH = viewport.worldHeight
        val leftX = cam.position.x - worldW * 0.5f
        val bottomY = cam.position.y - worldH * 0.5f

        renderer.render(
            batch = batch,
            shapes = shapes,
            sprites = sprites,
            starfield = starfield,
            sim = engine.sim,
            settings = engine.settings,
            elapsed = elapsed,
            leftX = leftX,
            bottomY = bottomY,
            worldW = worldW,
            worldH = worldH,
            systemReducedMotion = sysReduced,
        )

        ui.render(
            batch = batch,
            shapes = shapes,
            sprites = sprites,
            snap = snap,
            splash = splash,
            leftX = leftX,
            bottomY = bottomY,
            worldW = worldW,
            worldH = worldH,
        )

        if (!notifiedFirstFrame) {
            notifiedFirstFrame = true
            onFirstFrameRendered()
        }
    }

    override fun pause() {
        inputController.clearActiveTouches()
        audio.pauseAll()
        if (engine.sim.phase == GamePhase.PLAYING) {
            engine.pauseGame()
        }
        repository.save(engine.toSavedState())
    }

    override fun dispose() {
        repository.save(engine.toSavedState())
        audio.dispose()
        sprites.dispose()
        shapes.dispose()
        batch.dispose()
    }

    companion object {
        const val PRIVACY_POLICY_URL = "https://guyguy2.github.io/galaxy-swarm/privacy.html"
    }
}
