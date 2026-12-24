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

    // Hit rects updated during render and used by handleTap
    private val pauseBtnRect = HitRect(468f, 898f, 56f, 52f)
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
    private val subCloseRect = HitRect()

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
                if (subCloseRect.contains(wx, wy)) {
                    onPlayClickSfx()
                    subOverlay = SubOverlay.NONE
                }
            }
            SubOverlay.SETTINGS -> {
                val s = engine.settings
                when {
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
                        engine.settings = s.copy(reducedMotion = !s.reducedMotion)
                        onPlayClickSfx()
                        onSaveSettings()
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
                    subCloseRect.contains(wx, wy) -> {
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
    ) {
        // Always draw Top HUD during active/paused/shop/summary runs
        if (snap.phase != GamePhase.INTRO && snap.phase != GamePhase.READY) {
            renderTopHud(batch, shapes, sprites, snap, leftX, worldW, bottomY + worldH)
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
    ) {
        val barH = 72f
        val barY = (topY - barH - 8f).coerceAtLeast(SwarmConstants.HUD_BOTTOM_Y)
        pauseBtnRect.set(SwarmConstants.WORLD_W - 68f, barY + 10f, 52f, 52f)

        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        shapes.color = GameUiPalette.SURFACE_HUD
        shapes.rect(leftX, barY, worldW, topY - barY)
        shapes.color = GameUiPalette.BORDER_SUBTLE
        shapes.rect(leftX, barY, worldW, 2f)

        // Pause button pill
        GameUiPrimitives.drawButtonFilled(shapes, pauseBtnRect, GameUiPalette.SURFACE_ELEVATED, 10f)
        shapes.color = GameUiPalette.TEXT_PRIMARY
        val px = pauseBtnRect.x + 18f
        val py = pauseBtnRect.y + 15f
        shapes.rect(px, py, 5f, 22f)
        shapes.rect(px + 10f, py, 5f, 22f)
        shapes.end()

        batch.begin()
        GameUiPrimitives.drawLeftText(batch, sprites.font, layout, "SCORE", 16f, barY + 54f, 0.34f, GameUiPalette.TEXT_SECONDARY)
        GameUiPrimitives.drawLeftText(batch, sprites.font, layout, String.format("%07d", snap.score), 16f, barY + 32f, 0.44f, GameUiPalette.TEXT_PRIMARY)

        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "HI ${String.format("%07d", snap.highScore)}", 225f, barY + 54f, 0.34f, GameUiPalette.ACCENT_WARN)
        GameUiPrimitives.drawCenteredText(
            batch,
            sprites.font,
            layout,
            "W${snap.waveNumber} L${snap.loopNumber}",
            225f,
            barY + 32f,
            0.40f,
            GameUiPalette.ACCENT_PRIMARY,
        )

        if (snap.mode == GameMode.DELUXE) {
            GameUiPrimitives.drawRightText(batch, sprites.font, layout, "CR ${snap.credits}", 452f, barY + 54f, 0.34f, GameUiPalette.ACCENT_SUCCESS)
            // E-X-T-R-A indicator strip
            val letters = "EXTRA"
            for (i in 0 until 5) {
                val lit = (snap.extraLettersMask and (1 shl i)) != 0
                GameUiPrimitives.drawCenteredText(
                    batch,
                    sprites.font,
                    layout,
                    letters[i].toString(),
                    342f + i * 16f,
                    barY + 32f,
                    0.36f,
                    if (lit) GameUiPalette.ACCENT_WARN else Color(0.48f, 0.56f, 0.72f, 1f),
                )
            }
            GameUiPrimitives.drawRightText(batch, sprites.font, layout, "x${snap.lives}", 452f, barY + 32f, 0.38f, GameUiPalette.TEXT_PRIMARY)
        } else {
            GameUiPrimitives.drawRightText(batch, sprites.font, layout, "CLASSIC", 452f, barY + 54f, 0.34f, GameUiPalette.TEXT_SECONDARY)
            GameUiPrimitives.drawRightText(batch, sprites.font, layout, "LIVES x${snap.lives}", 452f, barY + 32f, 0.38f, GameUiPalette.TEXT_PRIMARY)
        }

        // Active buff status strip just below HUD bar
        val buffs = buildString {
            if (snap.scoreX2Timer > 0f) append("2X ")
            if (snap.rapidBoostTimer > 0f) append("RAPID ")
            if (snap.shieldCharges > 0) append("SHIELD(${snap.shieldCharges}) ")
            if (snap.magnetTimer > 0f) append("MAGNET ")
            if (snap.mirrorJamTimer > 0f) append("MIRROR-JAM! ")
        }.trim()
        if (buffs.isNotEmpty()) {
            GameUiPrimitives.drawLeftText(batch, sprites.font, layout, buffs, 16f, barY - 12f, 0.32f, GameUiPalette.ACCENT_WARN)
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

            val pCol = Color(GameUiPalette.TEXT_PRIMARY.r, GameUiPalette.TEXT_PRIMARY.g, GameUiPalette.TEXT_PRIMARY.b, ca)
            val aCol = Color(GameUiPalette.ACCENT_PRIMARY.r, GameUiPalette.ACCENT_PRIMARY.g, GameUiPalette.ACCENT_PRIMARY.b, ca)
            val sCol = Color(GameUiPalette.TEXT_SECONDARY.r, GameUiPalette.TEXT_SECONDARY.g, GameUiPalette.TEXT_SECONDARY.b, ca)

            GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "HAPPY PUPPY APPS PRESENTS", SwarmConstants.WORLD_W * 0.5f, 420f, 0.38f, sCol)
            GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "GALAXY SWARM", SwarmConstants.WORLD_W * 0.5f, 265f, 0.65f, aCol)
            GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "TAP TO SKIP", SwarmConstants.WORLD_W * 0.5f, 150f, 0.36f, pCol)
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
        modalCardRect.set(42f, 150f, 456f, 650f)
        val cx = modalCardRect.x + modalCardRect.w * 0.5f
        val pad = 24f
        val innerW = modalCardRect.w - pad * 2f

        deluxeModeRect.set(modalCardRect.x + pad, 490f, innerW * 0.5f - 6f, 94f)
        classicModeRect.set(modalCardRect.x + pad + innerW * 0.5f + 6f, 490f, innerW * 0.5f - 6f, 94f)
        launchBtnRect.set(modalCardRect.x + pad, 336f, innerW, 60f)
        settingsBtnRect.set(modalCardRect.x + pad, 260f, innerW * 0.5f - 6f, 54f)
        howToPlayBtnRect.set(modalCardRect.x + pad + innerW * 0.5f + 6f, 260f, innerW * 0.5f - 6f, 54f)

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
        batch.draw(sprites.shipPlayer1, cx - 28f, 706f, 56f, 56f)
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "GALAXY SWARM", cx, 672f, 0.65f, GameUiPalette.TEXT_PRIMARY)
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "16-BIT ARCADE SPACE SHOOTER", cx, 626f, 0.34f, GameUiPalette.TEXT_SECONDARY)

        val dInk = if (selected == GameMode.DELUXE) GameUiPalette.BG_CANVAS else GameUiPalette.TEXT_PRIMARY
        val dSub = if (selected == GameMode.DELUXE) GameUiPalette.BG_CANVAS else GameUiPalette.TEXT_SECONDARY
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "DELUXE", deluxeModeRect.x + deluxeModeRect.w * 0.5f, deluxeModeRect.y + 64f, 0.44f, dInk)
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "Shop, Drops, Bosses", deluxeModeRect.x + deluxeModeRect.w * 0.5f, deluxeModeRect.y + 42f, 0.28f, dSub)
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "HI ${snap.highScoreDeluxe}", deluxeModeRect.x + deluxeModeRect.w * 0.5f, deluxeModeRect.y + 20f, 0.30f, dInk)

        val cInk = if (selected == GameMode.CLASSIC) GameUiPalette.BG_CANVAS else GameUiPalette.TEXT_PRIMARY
        val cSub = if (selected == GameMode.CLASSIC) GameUiPalette.BG_CANVAS else GameUiPalette.TEXT_SECONDARY
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "CLASSIC ARCADE", classicModeRect.x + classicModeRect.w * 0.5f, classicModeRect.y + 64f, 0.38f, cInk)
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "1981 Purist Rules", classicModeRect.x + deluxeModeRect.w * 0.5f, classicModeRect.y + 42f, 0.28f, cSub)
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "HI ${snap.highScoreClassic}", classicModeRect.x + classicModeRect.w * 0.5f, classicModeRect.y + 20f, 0.30f, cInk)

        val modeHint = if (selected == GameMode.DELUXE) {
            "4 Weapon Tiers, Space Outpost Shop, Meteor Storms & 4 Bosses"
        } else {
            "Pure 1981 waves: Tractor Beam Dual Fighter & Challenging Stages"
        }
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, modeHint, cx, 444f, 0.31f, GameUiPalette.ACCENT_WARN)
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "LAUNCH SORTIE", cx, launchBtnRect.y + launchBtnRect.h * 0.5f, 0.50f, GameUiPalette.BG_CANVAS)
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "SETTINGS", settingsBtnRect.x + settingsBtnRect.w * 0.5f, settingsBtnRect.y + settingsBtnRect.h * 0.5f, 0.40f, GameUiPalette.TEXT_PRIMARY)
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "HOW TO PLAY", howToPlayBtnRect.x + howToPlayBtnRect.w * 0.5f, howToPlayBtnRect.y + howToPlayBtnRect.h * 0.5f, 0.38f, GameUiPalette.TEXT_PRIMARY)
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "Offline-first - Zero ads - HappyPuppyApps", cx, 194f, 0.30f, GameUiPalette.TEXT_SECONDARY)
        batch.end()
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
        modalCardRect.set(44f, 180f, 452f, 590f)
        val cx = modalCardRect.x + modalCardRect.w * 0.5f
        subCloseRect.set(modalCardRect.x + 24f, modalCardRect.y + 24f, modalCardRect.w - 48f, 54f)

        GameUiPrimitives.drawModalBackdropAndCard(shapes, leftX, bottomY, worldW, worldH, modalCardRect, GameUiPalette.ACCENT_PRIMARY)
        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        GameUiPrimitives.drawButtonFilled(shapes, subCloseRect, GameUiPalette.ACCENT_PRIMARY)
        shapes.end()

        batch.begin()
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "HOW TO PLAY", cx, 728f, 0.58f, GameUiPalette.TEXT_PRIMARY)
        val lines = listOf(
            "1. SLIDE & BLAST: Slide thumb in the lower deck to steer.",
            "   Switch to Classic Buttons anytime in Settings.",
            "2. DUAL FIGHTER RESCUE: Let a Scarab Commander beam",
            "   your ship (with spare lives), then shoot the captor",
            "   while it DIVES to rescue and dock Twin Fighters!",
            "3. ESCORT COMBOS: Destroy a diving Commander with",
            "   2 Mantis Escorts for a 1,600 pt formation bonus.",
            "4. DELUXE DROPS & SHOP: Collect Credits, E-X-T-R-A",
            "   letters (5 = 1UP), and upgrade weapons in the",
            "   Space Outpost Shop every 4 waves.",
            "5. CURSED SKULL: Dodge it or shoot it 3x for jackpot!",
        )
        for (i in lines.indices) {
            GameUiPrimitives.drawLeftText(
                batch,
                sprites.font,
                layout,
                lines[i],
                modalCardRect.x + 24f,
                666f - i * 34f,
                0.31f,
                if (i == 0 || i == 2 || i == 5 || i == 7 || i == 10) GameUiPalette.ACCENT_PRIMARY else GameUiPalette.TEXT_PRIMARY,
            )
        }
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "BACK", cx, subCloseRect.y + subCloseRect.h * 0.5f, 0.44f, GameUiPalette.BG_CANVAS)
        batch.end()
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
        modalCardRect.set(36f, 110f, 468f, 730f)
        val cx = modalCardRect.x + modalCardRect.w * 0.5f
        val pad = 20f
        val innerW = modalCardRect.w - pad * 2f

        val offers = snap.shopOffers
        for (i in offers.indices) {
            if (i < shopItemRects.size) {
                shopItemRects[i].set(modalCardRect.x + pad, 622f - i * 74f, innerW, 64f)
            }
        }
        shopNextRect.set(modalCardRect.x + pad, 134f, innerW, 56f)

        GameUiPrimitives.drawModalBackdropAndCard(shapes, leftX, bottomY, worldW, worldH, modalCardRect, GameUiPalette.ACCENT_WARN)
        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        for (i in offers.indices) {
            val offer = offers[i]
            val r = shopItemRects[i]
            val bg = when {
                offer.atMax -> GameUiPalette.SURFACE_ELEVATED
                offer.affordable -> Color(0.11f, 0.18f, 0.30f, 1f)
                else -> Color(0.08f, 0.11f, 0.19f, 0.85f)
            }
            GameUiPrimitives.drawRoundedRectFilled(shapes, r.x, r.y, r.w, r.h, 10f, bg)
        }
        GameUiPrimitives.drawButtonFilled(shapes, shopNextRect, GameUiPalette.ACCENT_PRIMARY)
        shapes.end()

        batch.begin()
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "SPACE OUTPOST SHOP", cx, 798f, 0.52f, GameUiPalette.ACCENT_WARN)
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "AVAILABLE CREDITS: ${snap.credits}", cx, 758f, 0.38f, GameUiPalette.ACCENT_SUCCESS)

        for (i in offers.indices) {
            val offer = offers[i]
            val r = shopItemRects[i]
            val titleCol = if (offer.affordable) GameUiPalette.TEXT_PRIMARY else GameUiPalette.TEXT_SECONDARY
            GameUiPrimitives.drawLeftText(batch, sprites.font, layout, offer.title, r.x + 14f, r.y + 42f, 0.36f, titleCol)
            GameUiPrimitives.drawLeftText(batch, sprites.font, layout, offer.subtitle, r.x + 14f, r.y + 18f, 0.28f, GameUiPalette.TEXT_SECONDARY)

            val priceText = if (offer.atMax) "MAX" else "${offer.cost} CR"
            val priceCol = when {
                offer.atMax -> GameUiPalette.ACCENT_SUCCESS
                offer.affordable -> GameUiPalette.ACCENT_WARN
                else -> GameUiPalette.TEXT_SECONDARY
            }
            GameUiPrimitives.drawRightText(batch, sprites.font, layout, priceText, r.x + r.w - 14f, r.y + 32f, 0.38f, priceCol)
        }

        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "NEXT SECTOR", cx, shopNextRect.y + shopNextRect.h * 0.5f, 0.46f, GameUiPalette.BG_CANVAS)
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
        modalCardRect.set(60f, 260f, 420f, 420f)
        val cx = modalCardRect.x + modalCardRect.w * 0.5f
        val pad = 24f
        val bw = modalCardRect.w - pad * 2f

        primaryCtaRect.set(modalCardRect.x + pad, 466f, bw, 56f)
        secondaryCtaRect.set(modalCardRect.x + pad, 392f, bw, 54f)
        tertiaryCtaRect.set(modalCardRect.x + pad, 318f, bw, 54f)

        GameUiPrimitives.drawModalBackdropAndCard(shapes, leftX, bottomY, worldW, worldH, modalCardRect, GameUiPalette.ACCENT_PRIMARY)
        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        GameUiPrimitives.drawButtonFilled(shapes, primaryCtaRect, GameUiPalette.ACCENT_PRIMARY)
        GameUiPrimitives.drawButtonFilled(shapes, secondaryCtaRect, GameUiPalette.SURFACE_ELEVATED)
        GameUiPrimitives.drawButtonFilled(shapes, tertiaryCtaRect, GameUiPalette.SURFACE_ELEVATED)
        shapes.end()

        batch.begin()
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "GAME PAUSED", cx, 628f, 0.58f, GameUiPalette.TEXT_PRIMARY)
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "Wave ${snap.waveNumber} - Score ${snap.score}", cx, 570f, 0.36f, GameUiPalette.TEXT_SECONDARY)
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "RESUME SORTIE", cx, primaryCtaRect.y + primaryCtaRect.h * 0.5f, 0.46f, GameUiPalette.BG_CANVAS)
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "SETTINGS", cx, secondaryCtaRect.y + secondaryCtaRect.h * 0.5f, 0.44f, GameUiPalette.TEXT_PRIMARY)
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "MAIN MENU", cx, tertiaryCtaRect.y + tertiaryCtaRect.h * 0.5f, 0.44f, GameUiPalette.ACCENT_DANGER)
        batch.end()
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
        modalCardRect.set(60f, 270f, 420f, 390f)
        val cx = modalCardRect.x + modalCardRect.w * 0.5f
        primaryCtaRect.set(modalCardRect.x + 24f, 304f, modalCardRect.w - 48f, 56f)

        val sum = snap.challengeSummary
        GameUiPrimitives.drawModalBackdropAndCard(shapes, leftX, bottomY, worldW, worldH, modalCardRect, GameUiPalette.ACCENT_SUCCESS)
        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        GameUiPrimitives.drawButtonFilled(shapes, primaryCtaRect, GameUiPalette.ACCENT_SUCCESS)
        shapes.end()

        batch.begin()
        val title = if (sum?.isMeteorStorm == true) "METEOR STORM CLEAR" else "CHALLENGING STAGE"
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, title, cx, 608f, 0.48f, GameUiPalette.ACCENT_PRIMARY)
        if (sum != null) {
            if (sum.isMeteorStorm) {
                GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "Rocks & Crates Blasted: ${sum.hits}", cx, 534f, 0.38f, GameUiPalette.TEXT_PRIMARY)
                GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "Treasure Crates: ${sum.cratesBroken} (+${sum.creditsEarned} CR)", cx, 490f, 0.36f, GameUiPalette.ACCENT_WARN)
            } else {
                GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "NUMBER OF HITS: ${sum.hits} / ${sum.totalTargets}", cx, 534f, 0.40f, GameUiPalette.TEXT_PRIMARY)
                val bonusLabel = if (sum.isPerfect) "PERFECT 40/40! +10,000 BONUS" else "BONUS: +${sum.bonusPoints} PTS"
                GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, bonusLabel, cx, 488f, 0.38f, if (sum.isPerfect) GameUiPalette.ACCENT_WARN else GameUiPalette.ACCENT_SUCCESS)
            }
        }
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "CONTINUE", cx, primaryCtaRect.y + primaryCtaRect.h * 0.5f, 0.46f, GameUiPalette.BG_CANVAS)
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
        modalCardRect.set(60f, 290f, 420f, 350f)
        val cx = modalCardRect.x + modalCardRect.w * 0.5f
        primaryCtaRect.set(modalCardRect.x + 24f, 322f, modalCardRect.w - 48f, 56f)

        GameUiPrimitives.drawModalBackdropAndCard(shapes, leftX, bottomY, worldW, worldH, modalCardRect, GameUiPalette.ACCENT_SUCCESS)
        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        GameUiPrimitives.drawButtonFilled(shapes, primaryCtaRect, GameUiPalette.ACCENT_SUCCESS)
        shapes.end()

        batch.begin()
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "SECTOR CLEARED!", cx, 588f, 0.56f, GameUiPalette.ACCENT_SUCCESS)
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, snap.sectorName, cx, 534f, 0.40f, GameUiPalette.TEXT_PRIMARY)
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "SCORE: ${snap.score}", cx, 480f, 0.42f, GameUiPalette.ACCENT_WARN)
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "NEXT SECTOR", cx, primaryCtaRect.y + primaryCtaRect.h * 0.5f, 0.46f, GameUiPalette.BG_CANVAS)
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
        modalCardRect.set(60f, 240f, 420f, 440f)
        val cx = modalCardRect.x + modalCardRect.w * 0.5f
        val pad = 24f
        val bw = modalCardRect.w - pad * 2f

        primaryCtaRect.set(modalCardRect.x + pad, 358f, bw, 58f)
        secondaryCtaRect.set(modalCardRect.x + pad, 282f, bw, 54f)

        GameUiPrimitives.drawModalBackdropAndCard(shapes, leftX, bottomY, worldW, worldH, modalCardRect, GameUiPalette.ACCENT_DANGER)
        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        GameUiPrimitives.drawButtonFilled(shapes, primaryCtaRect, GameUiPalette.ACCENT_PRIMARY)
        GameUiPrimitives.drawButtonFilled(shapes, secondaryCtaRect, GameUiPalette.SURFACE_ELEVATED)
        shapes.end()

        batch.begin()
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "GAME OVER", cx, 624f, 0.62f, GameUiPalette.ACCENT_DANGER)
        if (snap.isNewBest) {
            GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "NEW BEST SCORE!", cx, 574f, 0.40f, GameUiPalette.ACCENT_SUCCESS)
        }
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "FINAL SCORE: ${snap.score}", cx, 520f, 0.44f, GameUiPalette.TEXT_PRIMARY)
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "HIGH SCORE: ${snap.highScore} (Wave ${snap.waveNumber})", cx, 476f, 0.34f, GameUiPalette.TEXT_SECONDARY)
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "PLAY AGAIN", cx, primaryCtaRect.y + primaryCtaRect.h * 0.5f, 0.46f, GameUiPalette.BG_CANVAS)
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "MODE SELECT", cx, secondaryCtaRect.y + secondaryCtaRect.h * 0.5f, 0.42f, GameUiPalette.TEXT_PRIMARY)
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
        modalCardRect.set(36f, 96f, 468f, 756f)
        val cx = modalCardRect.x + modalCardRect.w * 0.5f
        val pad = 20f
        val rw = modalCardRect.w - pad * 2f

        val rowRects = listOf(
            sfxRowRect,
            musicRowRect,
            hapticsRowRect,
            layoutRowRect,
            autoFireRowRect,
            reducedMotionRowRect,
            resetScoresRowRect,
            aboutRowRect,
        )
        for (i in rowRects.indices) {
            rowRects[i].set(modalCardRect.x + pad, 694f - i * 64f, rw, 54f)
        }
        subCloseRect.set(modalCardRect.x + pad, 120f, rw, 54f)

        GameUiPrimitives.drawModalBackdropAndCard(shapes, leftX, bottomY, worldW, worldH, modalCardRect, GameUiPalette.ACCENT_PRIMARY)
        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        for (r in rowRects) {
            GameUiPrimitives.drawRoundedRectFilled(shapes, r.x, r.y, r.w, r.h, 10f, GameUiPalette.SURFACE_ELEVATED)
        }
        GameUiPrimitives.drawButtonFilled(shapes, subCloseRect, GameUiPalette.ACCENT_PRIMARY)
        shapes.end()

        val s = engine.settings
        val musicLabel = when (s.musicMode) {
            MusicMode.ARCADE_16BIT -> "16-Bit Arcade"
            MusicMode.AMIGA_PAULA -> "Amiga Paula"
            MusicMode.OFF -> "Off"
        }
        val layoutLabel = if (s.controlLayout == ControlLayout.DRAG) "Thumb Drag" else "Arcade Buttons"

        val rows = listOf(
            Triple(sfxRowRect, "Sound Effects", if (s.sfxEnabled) "ON" else "OFF"),
            Triple(musicRowRect, "Music Mode", musicLabel),
            Triple(hapticsRowRect, "Haptic Vibration", if (s.hapticsEnabled) "ON" else "OFF"),
            Triple(layoutRowRect, "Controls", layoutLabel),
            Triple(autoFireRowRect, "Auto-Fire (Drag)", if (s.autoFire) "ON" else "OFF"),
            Triple(reducedMotionRowRect, "Reduced Motion", if (s.reducedMotion) "ON" else "OFF"),
            Triple(resetScoresRowRect, "Reset High Scores", "CLEAR"),
            Triple(aboutRowRect, "About Galaxy Swarm", "v${buildInfo.versionName}"),
        )

        batch.begin()
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "SETTINGS", cx, 804f, 0.56f, GameUiPalette.TEXT_PRIMARY)
        for ((r, label, value) in rows) {
            val isDanger = r === resetScoresRowRect
            val valColor = when {
                isDanger -> GameUiPalette.ACCENT_DANGER
                value == "OFF" -> GameUiPalette.TEXT_SECONDARY
                else -> GameUiPalette.ACCENT_PRIMARY
            }
            GameUiPrimitives.drawLeftText(batch, sprites.font, layout, label, r.x + 14f, r.y + r.h * 0.5f, 0.36f, GameUiPalette.TEXT_PRIMARY)
            GameUiPrimitives.drawRightText(batch, sprites.font, layout, value, r.x + r.w - 14f, r.y + r.h * 0.5f, 0.36f, valColor)
        }
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "DONE", cx, subCloseRect.y + subCloseRect.h * 0.5f, 0.46f, GameUiPalette.BG_CANVAS)
        batch.end()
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
        modalCardRect.set(60f, 320f, 420f, 300f)
        val cx = modalCardRect.x + modalCardRect.w * 0.5f
        val pad = 24f
        val hw = (modalCardRect.w - pad * 2f - 12f) * 0.5f

        confirmCancelRect.set(modalCardRect.x + pad, 352f, hw, 56f)
        confirmResetRect.set(modalCardRect.x + pad + hw + 12f, 352f, hw, 56f)

        GameUiPrimitives.drawModalBackdropAndCard(shapes, leftX, bottomY, worldW, worldH, modalCardRect, GameUiPalette.ACCENT_DANGER)
        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        GameUiPrimitives.drawButtonFilled(shapes, confirmCancelRect, GameUiPalette.ACCENT_PRIMARY)
        GameUiPrimitives.drawButtonFilled(shapes, confirmResetRect, GameUiPalette.SURFACE_ELEVATED)
        shapes.end()

        batch.begin()
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "RESET HIGH SCORES?", cx, 562f, 0.46f, GameUiPalette.ACCENT_DANGER)
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "Clears Deluxe & Classic best scores.", cx, 494f, 0.34f, GameUiPalette.TEXT_PRIMARY)
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "CANCEL", confirmCancelRect.x + hw * 0.5f, confirmCancelRect.y + 28f, 0.42f, GameUiPalette.BG_CANVAS)
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "RESET", confirmResetRect.x + hw * 0.5f, confirmResetRect.y + 28f, 0.42f, GameUiPalette.ACCENT_DANGER)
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
        modalCardRect.set(48f, 170f, 444f, 610f)
        val cx = modalCardRect.x + modalCardRect.w * 0.5f
        val pad = 24f
        val bw = modalCardRect.w - pad * 2f

        privacyBtnRect.set(modalCardRect.x + pad, 272f, 192f, 52f)
        rateBtnRect.set(modalCardRect.x + pad + 192f + 12f, 272f, 192f, 52f)
        subCloseRect.set(modalCardRect.x + pad, 202f, bw, 54f)

        GameUiPrimitives.drawModalBackdropAndCard(shapes, leftX, bottomY, worldW, worldH, modalCardRect, GameUiPalette.ACCENT_PRIMARY)
        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        GameUiPrimitives.drawRoundedRectFilled(shapes, cx - 160f, 446f, 320f, 38f, 19f, GameUiPalette.SURFACE_ELEVATED)
        GameUiPrimitives.drawButtonFilled(shapes, privacyBtnRect, GameUiPalette.SURFACE_ELEVATED)
        GameUiPrimitives.drawButtonFilled(shapes, rateBtnRect, GameUiPalette.SURFACE_ELEVATED)
        GameUiPrimitives.drawButtonFilled(shapes, subCloseRect, GameUiPalette.ACCENT_PRIMARY)
        shapes.end()

        batch.begin()
        batch.draw(sprites.happyPuppyLogo, cx - 64f, 594f, 128f, 128f)
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "GALAXY SWARM", cx, 558f, 0.55f, GameUiPalette.TEXT_PRIMARY)
        GameUiPrimitives.drawCenteredText(
            batch,
            sprites.font,
            layout,
            "Version ${buildInfo.versionName} (${buildInfo.versionCode})",
            cx,
            514f,
            0.36f,
            GameUiPalette.ACCENT_PRIMARY,
        )
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "Offline - Ad-free - No data collected", cx, 465f, 0.32f, GameUiPalette.ACCENT_SUCCESS)
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "16-bit retro formation space shooter", cx, 404f, 0.32f, GameUiPalette.TEXT_SECONDARY)
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "Happy Puppy Apps - MIT License", cx, 366f, 0.32f, GameUiPalette.TEXT_SECONDARY)
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "PRIVACY POLICY", privacyBtnRect.x + 96f, privacyBtnRect.y + privacyBtnRect.h * 0.5f, 0.34f, GameUiPalette.TEXT_PRIMARY)
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "RATE ON PLAY", rateBtnRect.x + 96f, rateBtnRect.y + rateBtnRect.h * 0.5f, 0.36f, GameUiPalette.ACCENT_WARN)
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "BACK", cx, subCloseRect.y + subCloseRect.h * 0.5f, 0.44f, GameUiPalette.BG_CANVAS)
        batch.end()
    }
}
