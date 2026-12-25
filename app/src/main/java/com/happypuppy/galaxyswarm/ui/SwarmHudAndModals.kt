package com.happypuppy.galaxyswarm.ui

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.GlyphLayout
import com.badlogic.gdx.graphics.g2d.SpriteBatch
import com.badlogic.gdx.graphics.glutils.ShapeRenderer
import com.happypuppy.galaxyswarm.render.SwarmSprites
import com.happypuppy.galaxyswarm.sim.ControlLayout
import com.happypuppy.galaxyswarm.sim.GameMode
import com.happypuppy.galaxyswarm.sim.GamePhase
import com.happypuppy.galaxyswarm.sim.HudSnapshot
import com.happypuppy.galaxyswarm.sim.MusicMode
import com.happypuppy.galaxyswarm.sim.ShopItemId
import com.happypuppy.galaxyswarm.sim.SwarmConstants
import com.happypuppy.galaxyswarm.sim.SwarmEngine

data class AppBuildInfo(
    val versionName: String = "1.0.0",
    val versionCode: Long = 1L,
    val systemReducedMotion: Boolean = false,
    val systemReducedMotionProvider: () -> Boolean = { systemReducedMotion },
) {
    fun isSystemReducedMotion(): Boolean = systemReducedMotionProvider()
}

private enum class SubOverlay {
    NONE,
    HOW_TO_PLAY,
    SETTINGS,
    CONFIRM_RESET,
    ABOUT,
}

/**
 * HappyPuppyApps Option A dark-first HUD, Title Mode Select, Space Outpost Shop,
 * Challenge/Meteor Summary, Pause, Sector Clear, Game Over, Settings, and About UI.
 */
class SwarmHudAndModals(
    private val engine: SwarmEngine,
    private val buildInfo: AppBuildInfo,
    private val onPlayClickSfx: () -> Unit,
    private val onSaveSettings: () -> Unit,
    private val onOpenPrivacyPolicy: () -> Unit,
    private val onRateApp: () -> Unit = {},
) {
    private val layout = GlyphLayout()
    private var subOverlay = SubOverlay.NONE
    private var cachedTopY = Float.NaN
    private var cachedLeftX = Float.NaN
    private var cachedWorldW = Float.NaN
    private var cachedTopInsetU = Float.NaN
    private var cachedLeftInsetU = Float.NaN
    private var cachedRightInsetU = Float.NaN
    private var cachedTopHud = SwarmUiLayout.topHud(SwarmConstants.WORLD_H)

    val currentHudBarY: Float
        get() = cachedTopHud.barY

    // Cached formatted strings & scratch colors (zero per-frame heap allocations)
    private var cachedScoreVal = Int.MIN_VALUE
    private var cachedScoreStr = "0000000"
    private var cachedHiVal = Int.MIN_VALUE
    private var cachedHiStr = "HI 0000000"
    private var cachedWaveVal = Int.MIN_VALUE
    private var cachedLoopVal = Int.MIN_VALUE
    private var cachedWaveStr = "W1 L1"
    private var cachedCreditsVal = Int.MIN_VALUE
    private var cachedCreditsStr = "CR 0"
    private var cachedBuffMask = 0
    private var cachedBuffStr = ""
    private val buffBuilder = StringBuilder(48)
    private val splashPrimaryColor = Color()
    private val splashAccentColor = Color()
    private val splashSecondaryColor = Color()
    private val cachedVersionShort = "v${buildInfo.versionName}"
    private val cachedVersionFull = "Version ${buildInfo.versionName} (${buildInfo.versionCode})"

    // Hit rects updated during render and used by handleTap
    private val pauseBtnRect = HitRect(468f, 890f, 64f, 64f)
    private val modalCardRect = HitRect(52f, 160f, 436f, 620f)

    // READY Title rects
    private val deluxeModeRect = HitRect()
    private val classicModeRect = HitRect()
    private val launchBtnRect = HitRect()
    private val settingsBtnRect = HitRect()
    private val howToPlayBtnRect = HitRect()

    // PAUSED / GAME_OVER / SUMMARY / SECTOR_CLEAR rects
    private val primaryCtaRect = HitRect()
    private val secondaryCtaRect = HitRect()
    private val tertiaryCtaRect = HitRect()

    // SHOP item rects (6 items)
    private val shopItemRects = Array(6) { HitRect() }
    private val shopNextRect = HitRect()

    // SETTINGS row rects
    private val sfxRowRect = HitRect()
    private val musicRowRect = HitRect()
    private val hapticsRowRect = HitRect()
    private val layoutRowRect = HitRect()
    private val autoFireRowRect = HitRect()
    private val reducedMotionRowRect = HitRect()
    private val resetScoresRowRect = HitRect()
    private val aboutRowRect = HitRect()
    private val settingsRowRects = arrayOf(
        sfxRowRect,
        musicRowRect,
        hapticsRowRect,
        layoutRowRect,
        autoFireRowRect,
        reducedMotionRowRect,
        resetScoresRowRect,
        aboutRowRect,
    )
    private val subCloseRect = HitRect()
    private val subCloseXRect = HitRect()

    private fun measureTextWidth(sprites: SwarmSprites, text: String, scale: Float): Float {
        sprites.font.data.setScale(scale)
        layout.setText(sprites.font, text)
        return layout.width
    }

    private fun iconCenterXForLabelButton(
        sprites: SwarmSprites,
        text: String,
        rect: HitRect,
        scale: Float,
        iconW: Float,
        gap: Float,
    ): Float {
        val textW = measureTextWidth(sprites, text, scale)
        return rect.x + rect.w * 0.5f - (iconW + gap + textW) * 0.5f + iconW * 0.5f
    }

    // ABOUT & CONFIRM_RESET
    private val privacyBtnRect = HitRect()
    private val rateBtnRect = HitRect()
    private val confirmCancelRect = HitRect()
    private val confirmResetRect = HitRect()

    fun isModalBlocking(): Boolean =
        subOverlay != SubOverlay.NONE || engine.sim.phase != GamePhase.PLAYING

    fun handleBackKey() {
        onPlayClickSfx()
        when (subOverlay) {
            SubOverlay.CONFIRM_RESET -> subOverlay = SubOverlay.SETTINGS
            SubOverlay.ABOUT -> subOverlay = SubOverlay.SETTINGS
            SubOverlay.SETTINGS, SubOverlay.HOW_TO_PLAY -> subOverlay = SubOverlay.NONE
            SubOverlay.NONE -> when (engine.sim.phase) {
                GamePhase.PLAYING -> engine.pauseGame()
                GamePhase.PAUSED -> engine.resumeGame()
                GamePhase.READY -> Unit
                GamePhase.GAME_OVER -> engine.returnToTitle()
                else -> Unit
            }
        }
    }

    fun handleTap(wx: Float, wy: Float) {
        val phase = engine.sim.phase

        if (subOverlay != SubOverlay.NONE) {
            handleSubOverlayTap(wx, wy)
            return
        }

        if (phase == GamePhase.PLAYING) {
            if (pauseBtnRect.contains(wx, wy)) {
                onPlayClickSfx()
                engine.pauseGame()
            }
            return
        }

        when (phase) {
            GamePhase.READY -> {
                when {
                    deluxeModeRect.contains(wx, wy) -> {
                        onPlayClickSfx()
                        engine.selectMode(GameMode.DELUXE)
                        onSaveSettings()
                    }
                    classicModeRect.contains(wx, wy) -> {
                        onPlayClickSfx()
                        engine.selectMode(GameMode.CLASSIC)
                        onSaveSettings()
                    }
                    launchBtnRect.contains(wx, wy) -> {
                        onPlayClickSfx()
                        engine.launchSortie()
                    }
                    settingsBtnRect.contains(wx, wy) -> {
                        onPlayClickSfx()
                        subOverlay = SubOverlay.SETTINGS
                    }
                    howToPlayBtnRect.contains(wx, wy) -> {
                        onPlayClickSfx()
                        subOverlay = SubOverlay.HOW_TO_PLAY
                    }
                }
            }
            GamePhase.PAUSED -> {
                when {
                    primaryCtaRect.contains(wx, wy) -> {
                        onPlayClickSfx()
                        engine.resumeGame()
                    }
                    secondaryCtaRect.contains(wx, wy) -> {
                        onPlayClickSfx()
                        subOverlay = SubOverlay.SETTINGS
                    }
                    tertiaryCtaRect.contains(wx, wy) -> {
                        onPlayClickSfx()
                        engine.returnToTitle()
                    }
                }
            }
            GamePhase.SHOP -> {
                val offers = engine.snapshot().shopOffers
                for (i in offers.indices) {
                    if (i < shopItemRects.size && shopItemRects[i].contains(wx, wy)) {
                        if (engine.sim.buyShopItem(offers[i].id)) {
                            onPlayClickSfx()
                        }
                        return
                    }
                }
                if (shopNextRect.contains(wx, wy)) {
                    onPlayClickSfx()
                    engine.sim.finishShopping()
                }
            }
            GamePhase.CHALLENGE_SUMMARY -> {
                if (primaryCtaRect.contains(wx, wy)) {
                    onPlayClickSfx()
                    engine.sim.continueFromChallengeSummary()
                }
            }
            GamePhase.SECTOR_CLEAR -> {
                if (primaryCtaRect.contains(wx, wy)) {
                    onPlayClickSfx()
                    engine.sim.continueFromSectorClear()
                }
            }
            GamePhase.GAME_OVER -> {
                when {
                    primaryCtaRect.contains(wx, wy) -> {
                        onPlayClickSfx()
                        engine.launchSortie()
                    }
                    secondaryCtaRect.contains(wx, wy) -> {
                        onPlayClickSfx()
                        engine.returnToTitle()
                    }
                }
            }
            GamePhase.INTRO, GamePhase.PLAYING -> Unit
        }
    }

    private fun handleSubOverlayTap(wx: Float, wy: Float) {
        when (subOverlay) {
            SubOverlay.HOW_TO_PLAY -> {
                if (subCloseRect.contains(wx, wy) || subCloseXRect.contains(wx, wy)) {
                    onPlayClickSfx()
                    subOverlay = SubOverlay.NONE
                }
            }
            SubOverlay.SETTINGS -> {
                val s = engine.settings
                when {
                    subCloseXRect.contains(wx, wy) -> {
                        onPlayClickSfx()
                        subOverlay = SubOverlay.NONE
                    }
                    sfxRowRect.contains(wx, wy) -> {
                        engine.settings = s.copy(sfxEnabled = !s.sfxEnabled)
                        onPlayClickSfx()
                        onSaveSettings()
                    }
                    musicRowRect.contains(wx, wy) -> {
                        val nextMusic = when (s.musicMode) {
                            MusicMode.ARCADE_16BIT -> MusicMode.AMIGA_PAULA
                            MusicMode.AMIGA_PAULA -> MusicMode.OFF
                            MusicMode.OFF -> MusicMode.ARCADE_16BIT
                        }
                        engine.settings = s.copy(musicMode = nextMusic)
                        onPlayClickSfx()
                        onSaveSettings()
                    }
                    hapticsRowRect.contains(wx, wy) -> {
                        engine.settings = s.copy(hapticsEnabled = !s.hapticsEnabled)
                        onPlayClickSfx()
                        onSaveSettings()
                    }
                    layoutRowRect.contains(wx, wy) -> {
                        val nextLayout = if (s.controlLayout == ControlLayout.DRAG) {
                            ControlLayout.BUTTONS
                        } else {
                            ControlLayout.DRAG
                        }
                        engine.settings = s.copy(controlLayout = nextLayout)
                        onPlayClickSfx()
                        onSaveSettings()
                    }
                    autoFireRowRect.contains(wx, wy) -> {
                        engine.settings = s.copy(autoFire = !s.autoFire)
                        onPlayClickSfx()
                        onSaveSettings()
                    }
                    reducedMotionRowRect.contains(wx, wy) -> {
                        if (!buildInfo.isSystemReducedMotion()) {
                            engine.settings = s.copy(reducedMotion = !s.reducedMotion)
                            onPlayClickSfx()
                            onSaveSettings()
                        }
                    }
                    resetScoresRowRect.contains(wx, wy) -> {
                        onPlayClickSfx()
                        subOverlay = SubOverlay.CONFIRM_RESET
                    }
                    aboutRowRect.contains(wx, wy) -> {
                        onPlayClickSfx()
                        subOverlay = SubOverlay.ABOUT
                    }
                    subCloseRect.contains(wx, wy) -> {
                        onPlayClickSfx()
                        subOverlay = SubOverlay.NONE
                    }
                }
            }
            SubOverlay.CONFIRM_RESET -> {
                when {
                    confirmCancelRect.contains(wx, wy) -> {
                        onPlayClickSfx()
                        subOverlay = SubOverlay.SETTINGS
                    }
                    confirmResetRect.contains(wx, wy) -> {
                        onPlayClickSfx()
                        engine.resetHighScores()
                        onSaveSettings()
                        subOverlay = SubOverlay.SETTINGS
                    }
                }
            }
            SubOverlay.ABOUT -> {
                when {
                    privacyBtnRect.contains(wx, wy) -> {
                        onPlayClickSfx()
                        onOpenPrivacyPolicy()
                    }
                    rateBtnRect.contains(wx, wy) -> {
                        onPlayClickSfx()
                        onRateApp()
                    }
                    subCloseRect.contains(wx, wy) || subCloseXRect.contains(wx, wy) -> {
                        onPlayClickSfx()
                        subOverlay = SubOverlay.SETTINGS
                    }
                }
            }
            SubOverlay.NONE -> Unit
        }
    }

    fun render(
        batch: SpriteBatch,
        shapes: ShapeRenderer,
        sprites: SwarmSprites,
        snap: HudSnapshot,
        splash: StartupSplashController,
        leftX: Float,
        bottomY: Float,
        worldW: Float,
        worldH: Float,
        topInsetU: Float = 0f,
        leftInsetU: Float = 0f,
        rightInsetU: Float = 0f,
    ) {
        // Always draw Top HUD during active/paused/shop/summary runs
        if (snap.phase != GamePhase.INTRO && snap.phase != GamePhase.READY) {
            renderTopHud(
                batch = batch,
                shapes = shapes,
                sprites = sprites,
                snap = snap,
                leftX = leftX,
                worldW = worldW,
                topY = bottomY + worldH,
                topInsetU = topInsetU,
                leftInsetU = leftInsetU,
                rightInsetU = rightInsetU,
            )
        }

        // Sub-overlays take precedence
        if (subOverlay != SubOverlay.NONE) {
            when (subOverlay) {
                SubOverlay.HOW_TO_PLAY -> renderHowToPlayModal(batch, shapes, sprites, leftX, bottomY, worldW, worldH)
                SubOverlay.SETTINGS -> renderSettingsModal(batch, shapes, sprites, leftX, bottomY, worldW, worldH)
                SubOverlay.CONFIRM_RESET -> renderConfirmResetModal(batch, shapes, sprites, leftX, bottomY, worldW, worldH)
                SubOverlay.ABOUT -> renderAboutModal(batch, shapes, sprites, leftX, bottomY, worldW, worldH)
                SubOverlay.NONE -> Unit
            }
            return
        }

        when (snap.phase) {
            GamePhase.INTRO -> if (splash.isRevealingUnderlying) {
                renderReadyTitleModal(batch, shapes, sprites, snap, leftX, bottomY, worldW, worldH)
            }
            GamePhase.READY -> renderReadyTitleModal(batch, shapes, sprites, snap, leftX, bottomY, worldW, worldH)
            GamePhase.PLAYING -> Unit
            GamePhase.PAUSED -> renderPauseModal(batch, shapes, sprites, snap, leftX, bottomY, worldW, worldH)
            GamePhase.SHOP -> renderShopModal(batch, shapes, sprites, snap, leftX, bottomY, worldW, worldH)
            GamePhase.CHALLENGE_SUMMARY -> renderSummaryModal(batch, shapes, sprites, snap, leftX, bottomY, worldW, worldH)
            GamePhase.SECTOR_CLEAR -> renderSectorClearModal(batch, shapes, sprites, snap, leftX, bottomY, worldW, worldH)
            GamePhase.GAME_OVER -> renderGameOverModal(batch, shapes, sprites, snap, leftX, bottomY, worldW, worldH)
        }

        if (splash.isActive) {
            renderStartupSplash(batch, shapes, sprites, splash, leftX, bottomY, worldW, worldH)
        }
    }

    private fun renderTopHud(
        batch: SpriteBatch,
        shapes: ShapeRenderer,
        sprites: SwarmSprites,
        snap: HudSnapshot,
        leftX: Float,
        worldW: Float,
        topY: Float,
        topInsetU: Float,
        leftInsetU: Float,
        rightInsetU: Float,
    ) {
        if (topY != cachedTopY ||
            leftX != cachedLeftX ||
            worldW != cachedWorldW ||
            topInsetU != cachedTopInsetU ||
            leftInsetU != cachedLeftInsetU ||
            rightInsetU != cachedRightInsetU
        ) {
            cachedTopY = topY
            cachedLeftX = leftX
            cachedWorldW = worldW
            cachedTopInsetU = topInsetU
            cachedLeftInsetU = leftInsetU
            cachedRightInsetU = rightInsetU
            cachedTopHud = SwarmUiLayout.topHud(
                topY = topY,
                leftX = leftX,
                worldW = worldW,
                topInsetU = topInsetU,
                leftInsetU = leftInsetU,
                rightInsetU = rightInsetU,
            )
        }
        val hud = cachedTopHud
        val barY = hud.barY
        pauseBtnRect.set(hud.pauseBtn)

        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        shapes.color = GameUiPalette.SURFACE_HUD
        shapes.rect(leftX, barY, worldW, topY - barY)
        shapes.color = GameUiPalette.BORDER_SUBTLE
        shapes.rect(leftX, barY, worldW, 2f)

        // Pause button pill (vector pause bars)
        GameUiPrimitives.drawButtonFilled(shapes, pauseBtnRect, GameUiPalette.SURFACE_ELEVATED, 10f)
        SwarmUiIcons.drawPauseIcon(
            shapes,
            pauseBtnRect.x + pauseBtnRect.w * 0.5f,
            pauseBtnRect.y + pauseBtnRect.h * 0.5f,
            GameUiPalette.TEXT_PRIMARY,
            scale = 1.05f,
        )
        shapes.end()

        if (snap.score != cachedScoreVal) {
            cachedScoreVal = snap.score
            cachedScoreStr = AsciiScoreFormatter.format7(snap.score)
        }
        if (snap.highScore != cachedHiVal) {
            cachedHiVal = snap.highScore
            cachedHiStr = AsciiScoreFormatter.formatHi7(snap.highScore)
        }
        if (snap.waveNumber != cachedWaveVal || snap.loopNumber != cachedLoopVal) {
            cachedWaveVal = snap.waveNumber
            cachedLoopVal = snap.loopNumber
            cachedWaveStr = "W${snap.waveNumber} L${snap.loopNumber}"
        }

        batch.begin()
        GameUiPrimitives.drawLeftText(batch, sprites.font, layout, "SCORE", hud.leftX, hud.row1Y, SwarmUiTypography.HUD_LABEL, GameUiPalette.TEXT_SECONDARY)
        GameUiPrimitives.drawLeftText(batch, sprites.font, layout, cachedScoreStr, hud.leftX, hud.row2Y, SwarmUiTypography.HUD_VALUE, GameUiPalette.TEXT_PRIMARY)

        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, cachedHiStr, hud.centerX, hud.row1Y, SwarmUiTypography.HUD_LABEL, GameUiPalette.ACCENT_WARN)
        GameUiPrimitives.drawCenteredText(
            batch,
            sprites.font,
            layout,
            cachedWaveStr,
            hud.centerX,
            hud.row2Y,
            SwarmUiTypography.HUD_WAVE,
            GameUiPalette.ACCENT_PRIMARY,
        )

        val livesIdx = snap.lives.coerceIn(0, LIVES_SHORT_LABELS.lastIndex)
        if (snap.mode == GameMode.DELUXE) {
            if (snap.credits != cachedCreditsVal) {
                cachedCreditsVal = snap.credits
                cachedCreditsStr = "CR ${snap.credits}"
            }
            GameUiPrimitives.drawRightText(batch, sprites.font, layout, cachedCreditsStr, hud.rightX, hud.row1Y, SwarmUiTypography.HUD_LABEL, GameUiPalette.ACCENT_SUCCESS)
            // E-X-T-R-A indicator strip
            for (i in 0 until 5) {
                val lit = (snap.extraLettersMask and (1 shl i)) != 0
                GameUiPrimitives.drawCenteredText(
                    batch,
                    sprites.font,
                    layout,
                    EXTRA_LETTER_STRINGS[i],
                    hud.extraStartX + i * hud.extraStepX,
                    hud.row2Y,
                    SwarmUiTypography.HUD_EXTRA_LETTER,
                    if (lit) GameUiPalette.ACCENT_WARN else COLOR_EXTRA_DIM,
                )
            }
            GameUiPrimitives.drawRightText(batch, sprites.font, layout, LIVES_SHORT_LABELS[livesIdx], hud.rightX, hud.row2Y, SwarmUiTypography.HUD_LIVES, GameUiPalette.TEXT_PRIMARY)
        } else {
            GameUiPrimitives.drawRightText(batch, sprites.font, layout, "CLASSIC", hud.rightX, hud.row1Y, SwarmUiTypography.HUD_LABEL, GameUiPalette.TEXT_SECONDARY)
            GameUiPrimitives.drawRightText(batch, sprites.font, layout, LIVES_CLASSIC_LABELS[livesIdx], hud.rightX, hud.row2Y, SwarmUiTypography.HUD_LIVES, GameUiPalette.TEXT_PRIMARY)
        }

        // Active buff status strip just below HUD bar (rebuilt only when active buff state changes)
        val buffMask = (if (snap.scoreX2Timer > 0f) 1 else 0) or
            (if (snap.rapidBoostTimer > 0f) 2 else 0) or
            ((snap.shieldCharges.coerceIn(0, 3)) shl 2) or
            (if (snap.magnetTimer > 0f) 16 else 0) or
            (if (snap.mirrorJamTimer > 0f) 32 else 0)
        if (buffMask != cachedBuffMask) {
            cachedBuffMask = buffMask
            if (buffMask == 0) {
                cachedBuffStr = ""
            } else {
                buffBuilder.setLength(0)
                if (snap.scoreX2Timer > 0f) buffBuilder.append("2X ")
                if (snap.rapidBoostTimer > 0f) buffBuilder.append("RAPID ")
                if (snap.shieldCharges > 0) buffBuilder.append("SHIELD(").append(snap.shieldCharges).append(") ")
                if (snap.magnetTimer > 0f) buffBuilder.append("MAGNET ")
                if (snap.mirrorJamTimer > 0f) buffBuilder.append("MIRROR-JAM! ")
                if (buffBuilder.isNotEmpty() && buffBuilder[buffBuilder.length - 1] == ' ') {
                    buffBuilder.setLength(buffBuilder.length - 1)
                }
                cachedBuffStr = buffBuilder.toString()
            }
        }
        if (cachedBuffStr.isNotEmpty()) {
            GameUiPrimitives.drawLeftText(batch, sprites.font, layout, cachedBuffStr, hud.leftX, hud.buffY, SwarmUiTypography.HUD_BUFF, GameUiPalette.ACCENT_WARN)
        }
        batch.end()
    }

    private fun renderStartupSplash(
        batch: SpriteBatch,
        shapes: ShapeRenderer,
        sprites: SwarmSprites,
        splash: StartupSplashController,
        leftX: Float,
        bottomY: Float,
        worldW: Float,
        worldH: Float,
    ) {
        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        shapes.setColor(GameUiPalette.BG_CANVAS.r, GameUiPalette.BG_CANVAS.g, GameUiPalette.BG_CANVAS.b, splash.backdropAlpha)
        shapes.rect(leftX, bottomY, worldW, worldH)
        shapes.end()

        val ca = splash.contentAlpha
        if (ca > 0.01f) {
            val scale = splash.contentScale
            batch.begin()
            batch.setColor(1f, 1f, 1f, ca)
            val logoSize = 156f * scale
            batch.draw(
                sprites.happyPuppyLogo,
                SwarmConstants.WORLD_W * 0.5f - logoSize * 0.5f,
                530f - logoSize * 0.5f,
                logoSize,
                logoSize,
            )
            val shipSize = 72f * scale
            batch.draw(
                sprites.shipPlayer1,
                SwarmConstants.WORLD_W * 0.5f - shipSize * 0.5f,
                340f - shipSize * 0.5f,
                shipSize,
                shipSize,
            )
            batch.setColor(1f, 1f, 1f, 1f)

            splashPrimaryColor.set(GameUiPalette.TEXT_PRIMARY.r, GameUiPalette.TEXT_PRIMARY.g, GameUiPalette.TEXT_PRIMARY.b, ca)
            splashAccentColor.set(GameUiPalette.ACCENT_PRIMARY.r, GameUiPalette.ACCENT_PRIMARY.g, GameUiPalette.ACCENT_PRIMARY.b, ca)
            splashSecondaryColor.set(GameUiPalette.TEXT_SECONDARY.r, GameUiPalette.TEXT_SECONDARY.g, GameUiPalette.TEXT_SECONDARY.b, ca)

            GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, SwarmUiLayout.Splash.PRESENTS_TEXT, SwarmConstants.WORLD_W * 0.5f, SwarmUiLayout.Splash.PRESENTS_Y, SwarmUiTypography.SUBTITLE, splashSecondaryColor)
            GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, SwarmUiLayout.Splash.TITLE_TEXT, SwarmConstants.WORLD_W * 0.5f, SwarmUiLayout.Splash.TITLE_Y, SwarmUiTypography.SPLASH_TITLE, splashAccentColor)
            GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, SwarmUiLayout.Splash.SKIP_TEXT, SwarmConstants.WORLD_W * 0.5f, SwarmUiLayout.Splash.SKIP_Y, SwarmUiTypography.BODY, splashPrimaryColor)
            batch.end()

            GameUiPrimitives.enableAlphaBlend()
            shapes.begin(ShapeRenderer.ShapeType.Filled)
            shapes.setColor(GameUiPalette.SURFACE_ELEVATED.r, GameUiPalette.SURFACE_ELEVATED.g, GameUiPalette.SURFACE_ELEVATED.b, ca)
            shapes.rect(150f, 185f, 240f, 6f)
            shapes.setColor(GameUiPalette.ACCENT_PRIMARY.r, GameUiPalette.ACCENT_PRIMARY.g, GameUiPalette.ACCENT_PRIMARY.b, ca)
            shapes.rect(150f, 185f, 240f * splash.progress, 6f)
            shapes.end()
        }
    }

    private fun renderReadyTitleModal(
        batch: SpriteBatch,
        shapes: ShapeRenderer,
        sprites: SwarmSprites,
        snap: HudSnapshot,
        leftX: Float,
        bottomY: Float,
        worldW: Float,
        worldH: Float,
    ) {
        val spec = SwarmUiLayout.Title
        modalCardRect.set(spec.card)
        val cx = spec.card.centerX

        deluxeModeRect.set(spec.deluxeCard)
        classicModeRect.set(spec.classicCard)
        launchBtnRect.set(spec.launchBtn)
        settingsBtnRect.set(spec.settingsBtn)
        howToPlayBtnRect.set(spec.howToPlayBtn)

        GameUiPrimitives.drawModalBackdropAndCard(shapes, leftX, bottomY, worldW, worldH, modalCardRect, GameUiPalette.ACCENT_PRIMARY)

        val selected = engine.selectedMode
        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        GameUiPrimitives.drawRoundedRectFilled(
            shapes,
            deluxeModeRect.x,
            deluxeModeRect.y,
            deluxeModeRect.w,
            deluxeModeRect.h,
            12f,
            if (selected == GameMode.DELUXE) GameUiPalette.ACCENT_PRIMARY else GameUiPalette.SURFACE_ELEVATED,
        )
        GameUiPrimitives.drawRoundedRectFilled(
            shapes,
            classicModeRect.x,
            classicModeRect.y,
            classicModeRect.w,
            classicModeRect.h,
            12f,
            if (selected == GameMode.CLASSIC) GameUiPalette.ACCENT_PRIMARY else GameUiPalette.SURFACE_ELEVATED,
        )
        GameUiPrimitives.drawButtonFilled(shapes, launchBtnRect, GameUiPalette.ACCENT_PRIMARY)
        GameUiPrimitives.drawButtonFilled(shapes, settingsBtnRect, GameUiPalette.SURFACE_ELEVATED)
        GameUiPrimitives.drawButtonFilled(shapes, howToPlayBtnRect, GameUiPalette.SURFACE_ELEVATED)
        shapes.end()

        batch.begin()
        batch.draw(sprites.shipPlayer1, cx - spec.SHIP_SIZE * 0.5f, spec.SHIP_Y, spec.SHIP_SIZE, spec.SHIP_SIZE)
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, spec.TITLE_TEXT, cx, spec.TITLE_Y, SwarmUiTypography.TITLE_HERO, GameUiPalette.TEXT_PRIMARY)
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, spec.SUBTITLE_TEXT, cx, spec.SUBTITLE_Y, SwarmUiTypography.BODY, GameUiPalette.TEXT_SECONDARY)

        val dInk = if (selected == GameMode.DELUXE) GameUiPalette.BG_CANVAS else GameUiPalette.TEXT_PRIMARY
        val dSub = if (selected == GameMode.DELUXE) GameUiPalette.BG_CANVAS else GameUiPalette.TEXT_SECONDARY
        val dCx = spec.deluxeCard.centerX
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, spec.DELUXE_TITLE, dCx, deluxeModeRect.y + spec.MODE_TITLE_OFFSET_Y, SwarmUiTypography.MODE_CARD_TITLE, dInk)
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, spec.DELUXE_SUB, dCx, deluxeModeRect.y + spec.MODE_SUB_OFFSET_Y, SwarmUiTypography.CAPTION, dSub)
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "HI ${snap.highScoreDeluxe}", dCx, deluxeModeRect.y + spec.MODE_HI_OFFSET_Y, SwarmUiTypography.CAPTION, dInk)

        val cInk = if (selected == GameMode.CLASSIC) GameUiPalette.BG_CANVAS else GameUiPalette.TEXT_PRIMARY
        val cSub = if (selected == GameMode.CLASSIC) GameUiPalette.BG_CANVAS else GameUiPalette.TEXT_SECONDARY
        val cCx = spec.classicCard.centerX
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, spec.CLASSIC_TITLE, cCx, classicModeRect.y + spec.MODE_TITLE_OFFSET_Y, SwarmUiTypography.MODE_CARD_TITLE, cInk)
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, spec.CLASSIC_SUB, cCx, classicModeRect.y + spec.MODE_SUB_OFFSET_Y, SwarmUiTypography.CAPTION, cSub)
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "HI ${snap.highScoreClassic}", cCx, classicModeRect.y + spec.MODE_HI_OFFSET_Y, SwarmUiTypography.CAPTION, cInk)

        val modeHintLines = if (selected == GameMode.DELUXE) spec.DELUXE_HINT_LINES else spec.CLASSIC_HINT_LINES
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, modeHintLines[0], cx, spec.HINT_LINE_1_Y, SwarmUiTypography.CAPTION, GameUiPalette.ACCENT_WARN)
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, modeHintLines[1], cx, spec.HINT_LINE_2_Y, SwarmUiTypography.CAPTION, GameUiPalette.ACCENT_WARN)
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, spec.LAUNCH_TEXT, cx, launchBtnRect.y + launchBtnRect.h * 0.5f, SwarmUiTypography.PRIMARY_CTA, GameUiPalette.BG_CANVAS)
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, spec.SETTINGS_TEXT, spec.settingsBtn.centerX + 13f, settingsBtnRect.y + settingsBtnRect.h * 0.5f, SwarmUiTypography.SECONDARY_CTA, GameUiPalette.TEXT_PRIMARY)
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, spec.HOW_TO_PLAY_TEXT, spec.howToPlayBtn.centerX + 13f, howToPlayBtnRect.y + howToPlayBtnRect.h * 0.5f, SwarmUiTypography.SECONDARY_CTA, GameUiPalette.TEXT_PRIMARY)
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, spec.FOOTER_TEXT, cx, spec.FOOTER_Y, SwarmUiTypography.CAPTION, GameUiPalette.TEXT_SECONDARY)
        batch.end()

        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        val setIx = iconCenterXForLabelButton(sprites, spec.SETTINGS_TEXT, settingsBtnRect, SwarmUiTypography.SECONDARY_CTA, iconW = 18f, gap = 8f)
        SwarmUiIcons.drawSettingsGearIcon(shapes, setIx, settingsBtnRect.y + settingsBtnRect.h * 0.5f, GameUiPalette.TEXT_PRIMARY, GameUiPalette.SURFACE_ELEVATED, scale = 0.78f)
        val helpIx = iconCenterXForLabelButton(sprites, spec.HOW_TO_PLAY_TEXT, howToPlayBtnRect, SwarmUiTypography.SECONDARY_CTA, iconW = 18f, gap = 8f)
        SwarmUiIcons.drawHelpIcon(shapes, helpIx, howToPlayBtnRect.y + howToPlayBtnRect.h * 0.5f, GameUiPalette.TEXT_PRIMARY, GameUiPalette.SURFACE_ELEVATED, scale = 0.76f)
        shapes.end()
    }

    private fun renderHowToPlayModal(
        batch: SpriteBatch,
        shapes: ShapeRenderer,
        sprites: SwarmSprites,
        leftX: Float,
        bottomY: Float,
        worldW: Float,
        worldH: Float,
    ) {
        val spec = SwarmUiLayout.HowToPlay
        modalCardRect.set(spec.card)
        val cx = spec.card.centerX
        subCloseRect.set(spec.backBtn)
        subCloseXRect.set(spec.closeBtn)

        GameUiPrimitives.drawModalBackdropAndCard(shapes, leftX, bottomY, worldW, worldH, modalCardRect, GameUiPalette.ACCENT_PRIMARY)
        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        GameUiPrimitives.drawButtonFilled(shapes, subCloseRect, GameUiPalette.ACCENT_PRIMARY)
        GameUiPrimitives.drawButtonFilled(shapes, subCloseXRect, GameUiPalette.SURFACE_ELEVATED, 10f)
        SwarmUiIcons.drawCloseIcon(shapes, spec.closeBtn.centerX, spec.closeBtn.centerY, GameUiPalette.TEXT_PRIMARY, scale = 0.85f)
        shapes.end()

        batch.begin()
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, spec.TITLE_TEXT, cx, spec.TITLE_Y, SwarmUiTypography.MODAL_TITLE, GameUiPalette.TEXT_PRIMARY)
        for (i in spec.lines.indices) {
            val line = spec.lines[i]
            GameUiPrimitives.drawLeftText(
                batch,
                sprites.font,
                layout,
                line.text,
                spec.textLeftX,
                line.y,
                if (line.isHeader) SwarmUiTypography.HOW_TO_HEADER else SwarmUiTypography.BODY,
                if (line.isHeader) GameUiPalette.ACCENT_PRIMARY else GameUiPalette.TEXT_PRIMARY,
            )
        }
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, spec.BACK_TEXT, cx + 13f, subCloseRect.y + subCloseRect.h * 0.5f, SwarmUiTypography.PRIMARY_CTA, GameUiPalette.BG_CANVAS)
        batch.end()

        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        val backIx = iconCenterXForLabelButton(sprites, spec.BACK_TEXT, subCloseRect, SwarmUiTypography.PRIMARY_CTA, iconW = 18f, gap = 8f)
        SwarmUiIcons.drawBackArrowIcon(shapes, backIx, subCloseRect.y + subCloseRect.h * 0.5f, GameUiPalette.BG_CANVAS, scale = 0.82f)
        shapes.end()
    }

    private fun renderShopModal(
        batch: SpriteBatch,
        shapes: ShapeRenderer,
        sprites: SwarmSprites,
        snap: HudSnapshot,
        leftX: Float,
        bottomY: Float,
        worldW: Float,
        worldH: Float,
    ) {
        val spec = SwarmUiLayout.Shop
        modalCardRect.set(spec.card)
        val cx = spec.card.centerX

        val offers = snap.shopOffers
        for (i in offers.indices) {
            if (i < shopItemRects.size) {
                shopItemRects[i].set(spec.itemRects[i])
            }
        }
        shopNextRect.set(spec.nextBtn)

        GameUiPrimitives.drawModalBackdropAndCard(shapes, leftX, bottomY, worldW, worldH, modalCardRect, GameUiPalette.ACCENT_WARN)
        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        for (i in offers.indices) {
            val offer = offers[i]
            val r = shopItemRects[i]
            val bg = when {
                offer.atMax -> GameUiPalette.SURFACE_ELEVATED
                offer.affordable -> COLOR_SHOP_AFFORDABLE
                else -> COLOR_SHOP_LOCKED
            }
            GameUiPrimitives.drawRoundedRectFilled(shapes, r.x, r.y, r.w, r.h, 10f, bg)
        }
        GameUiPrimitives.drawButtonFilled(shapes, shopNextRect, GameUiPalette.ACCENT_PRIMARY)
        shapes.end()

        batch.begin()
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, spec.TITLE_TEXT, cx, spec.TITLE_Y, SwarmUiTypography.MODAL_TITLE, GameUiPalette.ACCENT_WARN)
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "AVAILABLE CREDITS: ${snap.credits}", cx, spec.CREDITS_Y, SwarmUiTypography.SUBTITLE, GameUiPalette.ACCENT_SUCCESS)

        for (i in offers.indices) {
            val offer = offers[i]
            val r = shopItemRects[i]
            val titleCol = if (offer.affordable) GameUiPalette.TEXT_PRIMARY else GameUiPalette.TEXT_SECONDARY
            GameUiPrimitives.drawLeftText(batch, sprites.font, layout, offer.title, r.x + spec.ITEM_INSET_X, r.y + spec.ITEM_TITLE_OFFSET_Y, SwarmUiTypography.ROW_LABEL, titleCol)
            GameUiPrimitives.drawLeftText(batch, sprites.font, layout, offer.subtitle, r.x + spec.ITEM_INSET_X, r.y + spec.ITEM_SUB_OFFSET_Y, SwarmUiTypography.CAPTION, GameUiPalette.TEXT_SECONDARY)

            val priceText = if (offer.atMax) "MAX" else "${offer.cost} CR"
            val priceCol = when {
                offer.atMax -> GameUiPalette.ACCENT_SUCCESS
                offer.affordable -> GameUiPalette.ACCENT_WARN
                else -> GameUiPalette.TEXT_SECONDARY
            }
            GameUiPrimitives.drawRightText(batch, sprites.font, layout, priceText, r.x + r.w - spec.ITEM_INSET_X, r.y + spec.ITEM_PRICE_OFFSET_Y, SwarmUiTypography.ROW_LABEL, priceCol)
        }

        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, spec.NEXT_TEXT, cx, shopNextRect.y + shopNextRect.h * 0.5f, SwarmUiTypography.PRIMARY_CTA, GameUiPalette.BG_CANVAS)
        batch.end()
    }

    private fun renderPauseModal(
        batch: SpriteBatch,
        shapes: ShapeRenderer,
        sprites: SwarmSprites,
        snap: HudSnapshot,
        leftX: Float,
        bottomY: Float,
        worldW: Float,
        worldH: Float,
    ) {
        val spec = SwarmUiLayout.Pause
        modalCardRect.set(spec.card)
        val cx = spec.card.centerX

        primaryCtaRect.set(spec.resumeBtn)
        secondaryCtaRect.set(spec.settingsBtn)
        tertiaryCtaRect.set(spec.menuBtn)

        GameUiPrimitives.drawModalBackdropAndCard(shapes, leftX, bottomY, worldW, worldH, modalCardRect, GameUiPalette.ACCENT_PRIMARY)
        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        GameUiPrimitives.drawButtonFilled(shapes, primaryCtaRect, GameUiPalette.ACCENT_PRIMARY)
        GameUiPrimitives.drawButtonFilled(shapes, secondaryCtaRect, GameUiPalette.SURFACE_ELEVATED)
        GameUiPrimitives.drawButtonFilled(shapes, tertiaryCtaRect, GameUiPalette.SURFACE_ELEVATED)
        shapes.end()

        batch.begin()
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, spec.TITLE_TEXT, cx, spec.TITLE_Y, SwarmUiTypography.MODAL_TITLE, GameUiPalette.TEXT_PRIMARY)
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "Wave ${snap.waveNumber} - Score ${snap.score}", cx, spec.SUBTITLE_Y, SwarmUiTypography.SUBTITLE, GameUiPalette.TEXT_SECONDARY)
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, spec.RESUME_TEXT, cx, primaryCtaRect.y + primaryCtaRect.h * 0.5f, SwarmUiTypography.PRIMARY_CTA, GameUiPalette.BG_CANVAS)
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, spec.SETTINGS_TEXT, cx + 14f, secondaryCtaRect.y + secondaryCtaRect.h * 0.5f, SwarmUiTypography.SECONDARY_CTA, GameUiPalette.TEXT_PRIMARY)
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, spec.MENU_TEXT, cx + 14f, tertiaryCtaRect.y + tertiaryCtaRect.h * 0.5f, SwarmUiTypography.SECONDARY_CTA, GameUiPalette.ACCENT_DANGER)
        batch.end()

        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        val setIx = iconCenterXForLabelButton(sprites, spec.SETTINGS_TEXT, secondaryCtaRect, SwarmUiTypography.SECONDARY_CTA, iconW = 20f, gap = 8f)
        SwarmUiIcons.drawSettingsGearIcon(shapes, setIx, secondaryCtaRect.y + secondaryCtaRect.h * 0.5f, GameUiPalette.TEXT_PRIMARY, GameUiPalette.SURFACE_ELEVATED, scale = 0.78f)
        val homeIx = iconCenterXForLabelButton(sprites, spec.MENU_TEXT, tertiaryCtaRect, SwarmUiTypography.SECONDARY_CTA, iconW = 20f, gap = 8f)
        SwarmUiIcons.drawHomeIcon(shapes, homeIx, tertiaryCtaRect.y + tertiaryCtaRect.h * 0.5f, GameUiPalette.ACCENT_DANGER, GameUiPalette.SURFACE_ELEVATED, scale = 0.76f)
        shapes.end()
    }

    private fun renderSummaryModal(
        batch: SpriteBatch,
        shapes: ShapeRenderer,
        sprites: SwarmSprites,
        snap: HudSnapshot,
        leftX: Float,
        bottomY: Float,
        worldW: Float,
        worldH: Float,
    ) {
        val spec = SwarmUiLayout.Summary
        modalCardRect.set(spec.card)
        val cx = spec.card.centerX
        primaryCtaRect.set(spec.continueBtn)

        val sum = snap.challengeSummary
        GameUiPrimitives.drawModalBackdropAndCard(shapes, leftX, bottomY, worldW, worldH, modalCardRect, GameUiPalette.ACCENT_SUCCESS)
        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        GameUiPrimitives.drawButtonFilled(shapes, primaryCtaRect, GameUiPalette.ACCENT_SUCCESS)
        shapes.end()

        batch.begin()
        val title = if (sum?.isMeteorStorm == true) spec.METEOR_TITLE else spec.CHALLENGE_TITLE
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, title, cx, spec.TITLE_Y, SwarmUiTypography.MODAL_TITLE, GameUiPalette.ACCENT_PRIMARY)
        if (sum != null) {
            if (sum.isMeteorStorm) {
                GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "Rocks & Crates Blasted: ${sum.hits}", cx, spec.LINE_1_Y, SwarmUiTypography.SUBTITLE, GameUiPalette.TEXT_PRIMARY)
                GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "Treasure Crates: ${sum.cratesBroken} (+${sum.creditsEarned} CR)", cx, spec.LINE_2_Y, SwarmUiTypography.SUBTITLE, GameUiPalette.ACCENT_WARN)
            } else {
                GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "NUMBER OF HITS: ${sum.hits} / ${sum.totalTargets}", cx, spec.LINE_1_Y, SwarmUiTypography.SUBTITLE, GameUiPalette.TEXT_PRIMARY)
                val bonusLabel = if (sum.isPerfect) "PERFECT 40/40! +10,000 BONUS" else "BONUS: +${sum.bonusPoints} PTS"
                GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, bonusLabel, cx, spec.LINE_2_Y, SwarmUiTypography.SUBTITLE, if (sum.isPerfect) GameUiPalette.ACCENT_WARN else GameUiPalette.ACCENT_SUCCESS)
            }
        }
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, spec.CONTINUE_TEXT, cx, primaryCtaRect.y + primaryCtaRect.h * 0.5f, SwarmUiTypography.PRIMARY_CTA, GameUiPalette.BG_CANVAS)
        batch.end()
    }

    private fun renderSectorClearModal(
        batch: SpriteBatch,
        shapes: ShapeRenderer,
        sprites: SwarmSprites,
        snap: HudSnapshot,
        leftX: Float,
        bottomY: Float,
        worldW: Float,
        worldH: Float,
    ) {
        val spec = SwarmUiLayout.SectorClear
        modalCardRect.set(spec.card)
        val cx = spec.card.centerX
        primaryCtaRect.set(spec.nextBtn)

        GameUiPrimitives.drawModalBackdropAndCard(shapes, leftX, bottomY, worldW, worldH, modalCardRect, GameUiPalette.ACCENT_SUCCESS)
        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        GameUiPrimitives.drawButtonFilled(shapes, primaryCtaRect, GameUiPalette.ACCENT_SUCCESS)
        shapes.end()

        batch.begin()
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, spec.TITLE_TEXT, cx, spec.TITLE_Y, SwarmUiTypography.MODAL_TITLE, GameUiPalette.ACCENT_SUCCESS)
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, snap.sectorName, cx, spec.SECTOR_Y, SwarmUiTypography.STAT_HIGHLIGHT, GameUiPalette.TEXT_PRIMARY)
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "SCORE: ${snap.score}", cx, spec.SCORE_Y, SwarmUiTypography.STAT_HIGHLIGHT, GameUiPalette.ACCENT_WARN)
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, spec.NEXT_TEXT, cx, primaryCtaRect.y + primaryCtaRect.h * 0.5f, SwarmUiTypography.PRIMARY_CTA, GameUiPalette.BG_CANVAS)
        batch.end()
    }

    private fun renderGameOverModal(
        batch: SpriteBatch,
        shapes: ShapeRenderer,
        sprites: SwarmSprites,
        snap: HudSnapshot,
        leftX: Float,
        bottomY: Float,
        worldW: Float,
        worldH: Float,
    ) {
        val spec = SwarmUiLayout.GameOver
        modalCardRect.set(spec.card)
        val cx = spec.card.centerX

        primaryCtaRect.set(spec.playAgainBtn)
        secondaryCtaRect.set(spec.modeSelectBtn)

        GameUiPrimitives.drawModalBackdropAndCard(shapes, leftX, bottomY, worldW, worldH, modalCardRect, GameUiPalette.ACCENT_DANGER)
        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        GameUiPrimitives.drawButtonFilled(shapes, primaryCtaRect, GameUiPalette.ACCENT_PRIMARY)
        GameUiPrimitives.drawButtonFilled(shapes, secondaryCtaRect, GameUiPalette.SURFACE_ELEVATED)
        shapes.end()

        batch.begin()
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, spec.TITLE_TEXT, cx, spec.TITLE_Y, SwarmUiTypography.SPLASH_TITLE, GameUiPalette.ACCENT_DANGER)
        if (snap.isNewBest) {
            GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, spec.NEW_BEST_TEXT, cx, spec.NEW_BEST_Y, SwarmUiTypography.SUBTITLE, GameUiPalette.ACCENT_SUCCESS)
        }
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "FINAL SCORE: ${snap.score}", cx, spec.FINAL_SCORE_Y, SwarmUiTypography.STAT_HIGHLIGHT, GameUiPalette.TEXT_PRIMARY)
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "HIGH SCORE: ${snap.highScore} (Wave ${snap.waveNumber})", cx, spec.HIGH_SCORE_Y, SwarmUiTypography.BODY, GameUiPalette.TEXT_SECONDARY)
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, spec.PLAY_AGAIN_TEXT, cx, primaryCtaRect.y + primaryCtaRect.h * 0.5f, SwarmUiTypography.PRIMARY_CTA, GameUiPalette.BG_CANVAS)
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, spec.MODE_SELECT_TEXT, cx, secondaryCtaRect.y + secondaryCtaRect.h * 0.5f, SwarmUiTypography.SECONDARY_CTA, GameUiPalette.TEXT_PRIMARY)
        batch.end()
    }

    private fun renderSettingsModal(
        batch: SpriteBatch,
        shapes: ShapeRenderer,
        sprites: SwarmSprites,
        leftX: Float,
        bottomY: Float,
        worldW: Float,
        worldH: Float,
    ) {
        val spec = SwarmUiLayout.Settings
        modalCardRect.set(spec.card)
        val cx = spec.card.centerX

        for (i in settingsRowRects.indices) {
            settingsRowRects[i].set(spec.rowRects[i])
        }
        subCloseRect.set(spec.doneBtn)
        subCloseXRect.set(spec.closeBtn)

        val s = engine.settings
        val sysReduced = buildInfo.isSystemReducedMotion()
        val effectiveReduced = s.reducedMotion || sysReduced
        GameUiPrimitives.drawModalBackdropAndCard(shapes, leftX, bottomY, worldW, worldH, modalCardRect, GameUiPalette.ACCENT_PRIMARY)
        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        for (i in settingsRowRects.indices) {
            val r = settingsRowRects[i]
            GameUiPrimitives.drawRoundedRectFilled(shapes, r.x, r.y, r.w, r.h, 10f, GameUiPalette.SURFACE_ELEVATED)
        }
        GameUiPrimitives.drawButtonFilled(shapes, subCloseXRect, GameUiPalette.SURFACE_ELEVATED, 10f)
        GameUiPrimitives.drawButtonFilled(shapes, subCloseRect, GameUiPalette.ACCENT_PRIMARY)

        // Leading category icons (with muted slash when OFF) + About trailing chevron + top-right X
        val onColor = GameUiPalette.ACCENT_PRIMARY
        val offColor = GameUiPalette.TEXT_SECONDARY
        val rowBg = GameUiPalette.SURFACE_ELEVATED
        SwarmUiIcons.drawSpeakerIcon(shapes, sfxRowRect.x + spec.ROW_ICON_OFFSET_X, sfxRowRect.y + sfxRowRect.h * 0.5f, if (s.sfxEnabled) onColor else offColor, muted = !s.sfxEnabled, scale = 0.88f)
        val musicOn = s.musicMode != MusicMode.OFF
        SwarmUiIcons.drawMusicNoteIcon(shapes, musicRowRect.x + spec.ROW_ICON_OFFSET_X, musicRowRect.y + musicRowRect.h * 0.5f, if (musicOn) onColor else offColor, muted = !musicOn, scale = 0.88f)
        SwarmUiIcons.drawHapticsIcon(shapes, hapticsRowRect.x + spec.ROW_ICON_OFFSET_X, hapticsRowRect.y + hapticsRowRect.h * 0.5f, if (s.hapticsEnabled) onColor else offColor, rowBg, muted = !s.hapticsEnabled, scale = 0.88f)
        SwarmUiIcons.drawMotionIcon(shapes, reducedMotionRowRect.x + spec.ROW_ICON_OFFSET_X, reducedMotionRowRect.y + reducedMotionRowRect.h * 0.5f, if (effectiveReduced) onColor else offColor, reduced = effectiveReduced, scale = 0.88f)
        SwarmUiIcons.drawInfoIcon(shapes, aboutRowRect.x + spec.ROW_ICON_OFFSET_X, aboutRowRect.y + aboutRowRect.h * 0.5f, onColor, rowBg, scale = 0.86f)
        SwarmUiIcons.drawChevronRightIcon(shapes, aboutRowRect.x + aboutRowRect.w - 20f, aboutRowRect.y + aboutRowRect.h * 0.5f, GameUiPalette.TEXT_SECONDARY, scale = 0.90f)
        SwarmUiIcons.drawCloseIcon(shapes, spec.closeBtn.centerX, spec.closeBtn.centerY, GameUiPalette.TEXT_PRIMARY, scale = 0.85f)
        shapes.end()

        val musicLabel = when (s.musicMode) {
            MusicMode.ARCADE_16BIT -> "16-Bit Arcade"
            MusicMode.AMIGA_PAULA -> "Amiga Paula"
            MusicMode.OFF -> "Off"
        }
        val layoutLabel = if (s.controlLayout == ControlLayout.DRAG) "Thumb Drag" else "Arcade Buttons"
        val reducedMotionLabel = ReducedMotionVisuals.reducedMotionSettingLabel(s.reducedMotion, sysReduced)

        batch.begin()
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, spec.TITLE_TEXT, cx, spec.TITLE_Y, SwarmUiTypography.MODAL_TITLE, GameUiPalette.TEXT_PRIMARY)
        drawSettingsRow(batch, sprites, spec, sfxRowRect, "Sound Effects", if (s.sfxEnabled) "ON" else "OFF", hasLeadingIcon = true, isDanger = false, isAbout = false)
        drawSettingsRow(batch, sprites, spec, musicRowRect, "Music Mode", musicLabel, hasLeadingIcon = true, isDanger = false, isAbout = false)
        drawSettingsRow(batch, sprites, spec, hapticsRowRect, "Haptic Vibration", if (s.hapticsEnabled) "ON" else "OFF", hasLeadingIcon = true, isDanger = false, isAbout = false)
        drawSettingsRow(batch, sprites, spec, layoutRowRect, "Controls", layoutLabel, hasLeadingIcon = false, isDanger = false, isAbout = false)
        drawSettingsRow(batch, sprites, spec, autoFireRowRect, "Auto-Fire (Drag)", if (s.autoFire) "ON" else "OFF", hasLeadingIcon = false, isDanger = false, isAbout = false)
        drawSettingsRow(batch, sprites, spec, reducedMotionRowRect, "Reduced Motion", reducedMotionLabel, hasLeadingIcon = true, isDanger = false, isAbout = false)
        drawSettingsRow(batch, sprites, spec, resetScoresRowRect, "Reset High Scores", "CLEAR", hasLeadingIcon = false, isDanger = true, isAbout = false)
        drawSettingsRow(batch, sprites, spec, aboutRowRect, "About Galaxy Swarm", cachedVersionShort, hasLeadingIcon = true, isDanger = false, isAbout = true)
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, spec.DONE_TEXT, cx, subCloseRect.y + subCloseRect.h * 0.5f, SwarmUiTypography.PRIMARY_CTA, GameUiPalette.BG_CANVAS)
        batch.end()
    }

    private fun drawSettingsRow(
        batch: SpriteBatch,
        sprites: SwarmSprites,
        spec: SwarmUiLayout.Settings,
        r: HitRect,
        label: String,
        value: String,
        hasLeadingIcon: Boolean,
        isDanger: Boolean,
        isAbout: Boolean,
    ) {
        val valColor = when {
            isDanger -> GameUiPalette.ACCENT_DANGER
            value == "OFF" || value == "Off" -> GameUiPalette.TEXT_SECONDARY
            else -> GameUiPalette.ACCENT_PRIMARY
        }
        val labelX = r.x + if (hasLeadingIcon) spec.ROW_LABEL_WITH_ICON_X else spec.ROW_INSET_X
        val valueRightX = r.x + r.w - if (isAbout) spec.ROW_VALUE_WITH_CHEVRON_INSET_X else spec.ROW_INSET_X
        GameUiPrimitives.drawLeftText(batch, sprites.font, layout, label, labelX, r.y + r.h * 0.5f, SwarmUiTypography.ROW_LABEL, GameUiPalette.TEXT_PRIMARY)
        GameUiPrimitives.drawRightText(batch, sprites.font, layout, value, valueRightX, r.y + r.h * 0.5f, SwarmUiTypography.ROW_LABEL, valColor)
    }

    private fun renderConfirmResetModal(
        batch: SpriteBatch,
        shapes: ShapeRenderer,
        sprites: SwarmSprites,
        leftX: Float,
        bottomY: Float,
        worldW: Float,
        worldH: Float,
    ) {
        val spec = SwarmUiLayout.ConfirmReset
        modalCardRect.set(spec.card)
        val cx = spec.card.centerX

        confirmCancelRect.set(spec.cancelBtn)
        confirmResetRect.set(spec.resetBtn)

        GameUiPrimitives.drawModalBackdropAndCard(shapes, leftX, bottomY, worldW, worldH, modalCardRect, GameUiPalette.ACCENT_DANGER)
        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        GameUiPrimitives.drawButtonFilled(shapes, confirmCancelRect, GameUiPalette.ACCENT_PRIMARY)
        GameUiPrimitives.drawButtonFilled(shapes, confirmResetRect, GameUiPalette.SURFACE_ELEVATED)
        shapes.end()

        batch.begin()
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, spec.TITLE_TEXT, cx, spec.TITLE_Y, SwarmUiTypography.CONFIRM_TITLE, GameUiPalette.ACCENT_DANGER)
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, spec.BODY_TEXT, cx, spec.BODY_Y, SwarmUiTypography.BODY, GameUiPalette.TEXT_PRIMARY)
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, spec.CANCEL_TEXT, spec.cancelBtn.centerX, spec.cancelBtn.centerY, SwarmUiTypography.CONFIRM_CTA, GameUiPalette.BG_CANVAS)
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, spec.RESET_TEXT, spec.resetBtn.centerX, spec.resetBtn.centerY, SwarmUiTypography.CONFIRM_CTA, GameUiPalette.ACCENT_DANGER)
        batch.end()
    }

    private fun renderAboutModal(
        batch: SpriteBatch,
        shapes: ShapeRenderer,
        sprites: SwarmSprites,
        leftX: Float,
        bottomY: Float,
        worldW: Float,
        worldH: Float,
    ) {
        val spec = SwarmUiLayout.About
        modalCardRect.set(spec.card)
        val cx = spec.card.centerX

        privacyBtnRect.set(spec.privacyBtn)
        rateBtnRect.set(spec.rateBtn)
        subCloseRect.set(spec.backBtn)
        subCloseXRect.set(spec.closeBtn)

        GameUiPrimitives.drawModalBackdropAndCard(shapes, leftX, bottomY, worldW, worldH, modalCardRect, GameUiPalette.ACCENT_PRIMARY)
        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        GameUiPrimitives.drawRoundedRectFilled(
            shapes,
            spec.trustPill.x,
            spec.trustPill.y,
            spec.trustPill.w,
            spec.trustPill.h,
            spec.trustPill.h * 0.5f,
            GameUiPalette.SURFACE_ELEVATED,
        )
        GameUiPrimitives.drawButtonFilled(shapes, subCloseXRect, GameUiPalette.SURFACE_ELEVATED, 10f)
        GameUiPrimitives.drawButtonFilled(shapes, privacyBtnRect, GameUiPalette.SURFACE_ELEVATED)
        GameUiPrimitives.drawButtonFilled(shapes, rateBtnRect, GameUiPalette.SURFACE_ELEVATED)
        GameUiPrimitives.drawButtonFilled(shapes, subCloseRect, GameUiPalette.ACCENT_PRIMARY)
        SwarmUiIcons.drawCloseIcon(shapes, spec.closeBtn.centerX, spec.closeBtn.centerY, GameUiPalette.TEXT_PRIMARY, scale = 0.85f)
        shapes.end()

        batch.begin()
        batch.draw(sprites.happyPuppyLogo, spec.logoRect.x, spec.logoRect.y, spec.logoRect.w, spec.logoRect.h)
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, spec.APP_NAME_TEXT, cx, spec.APP_NAME_Y, SwarmUiTypography.ABOUT_APP_NAME, GameUiPalette.TEXT_PRIMARY)
        GameUiPrimitives.drawCenteredText(
            batch,
            sprites.font,
            layout,
            cachedVersionFull,
            cx,
            spec.VERSION_Y,
            SwarmUiTypography.SUBTITLE,
            GameUiPalette.ACCENT_PRIMARY,
        )
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, spec.TRUST_TEXT, cx, spec.trustPill.centerY, SwarmUiTypography.ABOUT_TRUST, GameUiPalette.ACCENT_SUCCESS)
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, spec.BODY_1_TEXT, cx, spec.BODY_1_Y, SwarmUiTypography.BODY, GameUiPalette.TEXT_SECONDARY)
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, spec.BODY_2_TEXT, cx, spec.BODY_2_Y, SwarmUiTypography.BODY, GameUiPalette.TEXT_SECONDARY)
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, spec.PRIVACY_TEXT, spec.privacyBtn.centerX, spec.privacyBtn.centerY, SwarmUiTypography.SECONDARY_CTA, GameUiPalette.TEXT_PRIMARY)
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, spec.RATE_TEXT, spec.rateBtn.centerX, spec.rateBtn.centerY, SwarmUiTypography.SECONDARY_CTA, GameUiPalette.ACCENT_WARN)
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, spec.BACK_TEXT, cx + 13f, spec.backBtn.centerY, SwarmUiTypography.PRIMARY_CTA, GameUiPalette.BG_CANVAS)
        batch.end()

        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        val backIx = iconCenterXForLabelButton(sprites, spec.BACK_TEXT, subCloseRect, SwarmUiTypography.PRIMARY_CTA, iconW = 18f, gap = 8f)
        SwarmUiIcons.drawBackArrowIcon(shapes, backIx, spec.backBtn.centerY, GameUiPalette.BG_CANVAS, scale = 0.82f)
        shapes.end()
    }

    private companion object {
        val COLOR_EXTRA_DIM = Color(0.48f, 0.56f, 0.72f, 1f)
        val COLOR_SHOP_AFFORDABLE = Color(0.11f, 0.18f, 0.30f, 1f)
        val COLOR_SHOP_LOCKED = Color(0.08f, 0.11f, 0.19f, 0.85f)
        val EXTRA_LETTER_STRINGS = arrayOf("E", "X", "T", "R", "A")
        val LIVES_SHORT_LABELS = arrayOf("x0", "x1", "x2", "x3", "x4", "x5")
        val LIVES_CLASSIC_LABELS = arrayOf("LIVES x0", "LIVES x1", "LIVES x2", "LIVES x3", "LIVES x4", "LIVES x5")
    }
}
