package com.happypuppy.galaxyswarm.render

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.GlyphLayout
import com.badlogic.gdx.graphics.g2d.SpriteBatch
import com.badlogic.gdx.graphics.glutils.ShapeRenderer
import com.happypuppy.galaxyswarm.sim.CapturedShipState
import com.happypuppy.galaxyswarm.sim.ControlLayout
import com.happypuppy.galaxyswarm.sim.DropEntity
import com.happypuppy.galaxyswarm.sim.DropType
import com.happypuppy.galaxyswarm.sim.EnemyState
import com.happypuppy.galaxyswarm.sim.EnemyType
import com.happypuppy.galaxyswarm.sim.EnemyUnit
import com.happypuppy.galaxyswarm.sim.GameMode
import com.happypuppy.galaxyswarm.sim.GamePhase
import com.happypuppy.galaxyswarm.sim.SwarmConstants
import com.happypuppy.galaxyswarm.sim.SwarmSettings
import com.happypuppy.galaxyswarm.sim.SwarmSimulation
import com.happypuppy.galaxyswarm.ui.GameUiPalette
import com.happypuppy.galaxyswarm.ui.GameUiPrimitives
import com.happypuppy.galaxyswarm.ui.HitRect
import com.happypuppy.galaxyswarm.ui.ReducedMotionVisuals
import com.happypuppy.galaxyswarm.ui.SwarmUiIcons
import com.happypuppy.galaxyswarm.ui.SwarmUiLayout
import com.happypuppy.galaxyswarm.ui.SwarmUiTypography

/**
 * Strict painter's-order 60 FPS gameplay renderer with zero per-frame allocations.
 */
class SwarmRenderer {
    private val layout = GlyphLayout()

    // Control deck hit geometry shared between renderer & input controller
    val leftBtnRect = HitRect(18f, 18f, 88f, 76f)
    val rightBtnRect = HitRect(118f, 18f, 88f, 76f)
    val fireBtnRect = HitRect(426f, 16f, 92f, 84f)
    val novaBtnRect = HitRect(442f, 114f, 80f, 64f)

    private var cachedDeckBottomY = Float.NaN
    private var cachedDeckBottomInsetU = Float.NaN
    private var cachedDeckLeftX = Float.NaN
    private var cachedDeckWorldW = Float.NaN
    private var cachedDeckLeftInsetU = Float.NaN
    private var cachedDeckRightInsetU = Float.NaN
    private var deckHintY = 62f

    fun render(
        batch: SpriteBatch,
        shapes: ShapeRenderer,
        sprites: SwarmSprites,
        starfield: StarfieldRenderer,
        sim: SwarmSimulation,
        settings: SwarmSettings,
        elapsed: Float,
        leftX: Float,
        bottomY: Float,
        worldW: Float,
        worldH: Float,
        systemReducedMotion: Boolean,
        bottomInsetU: Float = 0f,
        leftInsetU: Float = 0f,
        rightInsetU: Float = 0f,
        bossBarY: Float = SwarmConstants.HUD_BOTTOM_Y - 24f,
    ) {
        val reducedMotion = settings.reducedMotion || systemReducedMotion

        if (bottomY != cachedDeckBottomY ||
            bottomInsetU != cachedDeckBottomInsetU ||
            leftX != cachedDeckLeftX ||
            worldW != cachedDeckWorldW ||
            leftInsetU != cachedDeckLeftInsetU ||
            rightInsetU != cachedDeckRightInsetU
        ) {
            cachedDeckBottomY = bottomY
            cachedDeckBottomInsetU = bottomInsetU
            cachedDeckLeftX = leftX
            cachedDeckWorldW = worldW
            cachedDeckLeftInsetU = leftInsetU
            cachedDeckRightInsetU = rightInsetU
            val deck = SwarmUiLayout.deckControls(
                bottomY = bottomY,
                bottomInsetU = bottomInsetU,
                leftX = leftX,
                worldW = worldW,
                leftInsetU = leftInsetU,
                rightInsetU = rightInsetU,
            )
            leftBtnRect.set(deck.leftBtn)
            rightBtnRect.set(deck.rightBtn)
            fireBtnRect.set(deck.fireBtn)
            novaBtnRect.set(deck.novaBtn)
            deckHintY = deck.hintY
        }

        // Pass 1: Cover-aspect sector backdrop
        batch.begin()
        starfield.drawBackdrop(
            batch = batch,
            sprites = sprites,
            sectorIndex = sim.currentWaveSpec.sector.index,
            leftX = leftX,
            bottomY = bottomY,
            worldW = worldW,
            worldH = worldH,
        )
        batch.end()

        // Pass 1b: 3-layer twinkling parallax starfield
        starfield.drawStars(shapes, elapsed, reducedMotion)

        // Pass 2: Translucent tactical shapes (tractor beam cone, Leviathan beam, lower deck)
        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)

        // Tractor beam cone glow
        for (i in sim.enemies.indices) {
            val e = sim.enemies[i]
            if (e.alive && e.state == EnemyState.TRACTOR_BEAMING) {
                val pulse = ReducedMotionVisuals.tractorBeamPulse(elapsed, reducedMotion)
                val activeBeam = e.tractorTimer >= SwarmConstants.TRACTOR_BEAM_TELEGRAPH_S
                val alpha = if (activeBeam) 0.28f * pulse else 0.12f * pulse
                shapes.setColor(0.13f, 0.83f, 0.93f, alpha)
                shapes.triangle(
                    e.x - 10f,
                    e.y - 18f,
                    e.x - SwarmConstants.TRACTOR_BEAM_HALF_WIDTH,
                    SwarmConstants.TRACTOR_BEAM_BOTTOM_Y,
                    e.x + SwarmConstants.TRACTOR_BEAM_HALF_WIDTH,
                    SwarmConstants.TRACTOR_BEAM_BOTTOM_Y,
                )
                shapes.triangle(
                    e.x - 10f,
                    e.y - 18f,
                    e.x + SwarmConstants.TRACTOR_BEAM_HALF_WIDTH,
                    SwarmConstants.TRACTOR_BEAM_BOTTOM_Y,
                    e.x + 10f,
                    e.y - 18f,
                )
                if (activeBeam && !reducedMotion) {
                    val bandY = SwarmConstants.TRACTOR_BEAM_STOP_Y -
                        ((elapsed * 180f) % (SwarmConstants.TRACTOR_BEAM_STOP_Y - SwarmConstants.TRACTOR_BEAM_BOTTOM_Y))
                    shapes.setColor(0.85f, 0.98f, 1.0f, 0.45f)
                    shapes.rect(e.x - 24f, bandY, 48f, 4f)
                }
            }
        }

        // Boss Siege Cruiser Leviathan vertical beam lane & barrier
        val boss = sim.boss
        if (boss != null && boss.alive) {
            if (boss.beamTelegraphTimer > 0f) {
                val warnAlpha = ReducedMotionVisuals.bossBeamWarnAlpha(elapsed, reducedMotion)
                shapes.setColor(0.98f, 0.44f, 0.52f, warnAlpha)
                shapes.rect(boss.beamX - 28f, 124f, 56f, boss.y - 124f)
            } else if (boss.beamActiveTimer > 0f) {
                shapes.setColor(0.98f, 0.44f, 0.52f, 0.72f)
                shapes.rect(boss.beamX - 26f, 124f, 52f, boss.y - 124f)
                shapes.setColor(1f, 0.95f, 0.85f, 0.85f)
                shapes.rect(boss.beamX - 10f, 124f, 20f, boss.y - 124f)
            }
            if (boss.barrierActive) {
                shapes.setColor(0.13f, 0.83f, 0.93f, 0.25f)
                shapes.circle(boss.x, boss.y, 76f, 28)
            }
        }

        // Subtle lower thumb deck backdrop + Classic Buttons / Nova pad silhouettes
        if (sim.phase == GamePhase.PLAYING) {
            shapes.setColor(0.043f, 0.063f, 0.125f, 0.58f)
            shapes.rect(leftX, bottomY, worldW, SwarmConstants.DECK_TOP_Y - bottomY)
            shapes.setColor(0.169f, 0.227f, 0.361f, 0.80f)
            shapes.rect(leftX, SwarmConstants.DECK_TOP_Y, worldW, 2f)

            if (settings.controlLayout == ControlLayout.BUTTONS) {
                GameUiPrimitives.drawRoundedRectFilled(shapes, leftBtnRect.x, leftBtnRect.y, leftBtnRect.w, leftBtnRect.h, 12f, COLOR_DECK_BTN)
                GameUiPrimitives.drawRoundedRectFilled(shapes, rightBtnRect.x, rightBtnRect.y, rightBtnRect.w, rightBtnRect.h, 12f, COLOR_DECK_BTN)
                GameUiPrimitives.drawRoundedRectFilled(shapes, fireBtnRect.x, fireBtnRect.y, fireBtnRect.w, fireBtnRect.h, 18f, COLOR_FIRE_BTN)
                SwarmUiIcons.drawLeftArrowIcon(shapes, leftBtnRect.x + leftBtnRect.w * 0.5f, leftBtnRect.y + leftBtnRect.h * 0.5f, GameUiPalette.TEXT_PRIMARY, scale = 1.45f)
                SwarmUiIcons.drawRightArrowIcon(shapes, rightBtnRect.x + rightBtnRect.w * 0.5f, rightBtnRect.y + rightBtnRect.h * 0.5f, GameUiPalette.TEXT_PRIMARY, scale = 1.45f)
                SwarmUiIcons.drawFireReticleIcon(shapes, fireBtnRect.x + fireBtnRect.w * 0.5f, fireBtnRect.y + fireBtnRect.h * 0.5f, GameUiPalette.ACCENT_PRIMARY, GameUiPalette.ACCENT_WARN, scale = 1.32f)
            }

            if (sim.mode == GameMode.DELUXE && sim.player.novaBombs > 0) {
                GameUiPrimitives.drawRoundedRectFilled(
                    shapes,
                    novaBtnRect.x,
                    novaBtnRect.y,
                    novaBtnRect.w,
                    novaBtnRect.h,
                    14f,
                    COLOR_NOVA_BTN,
                )
                SwarmUiIcons.drawNovaStarburstIcon(
                    shapes,
                    novaBtnRect.x + 24f,
                    novaBtnRect.y + novaBtnRect.h * 0.5f,
                    GameUiPalette.BG_CANVAS,
                    GameUiPalette.ACCENT_WARN,
                    scale = 1.05f,
                )
            }
        }
        shapes.end()

        // Pass 3: Sprites (enemies, boss, meteors, drops, captured fighter, player, shots, explosions)
        batch.begin()

        // Meteors & Treasure Crates
        for (i in sim.meteors.indices) {
            val m = sim.meteors[i]
            if (!m.alive) continue
            val tex = when {
                m.isTreasureCrate -> sprites.crateTreasure
                m.maxHp >= 3 -> sprites.meteorLarge
                else -> sprites.meteorSmall
            }
            val size = m.radius * 2f
            batch.setColor(1f, if (m.hitFlashTimer > 0f) 0.55f else 1f, if (m.hitFlashTimer > 0f) 0.55f else 1f, 1f)
            drawCenteredRotated(batch, tex, m.x, m.y, size, size, m.rotationDeg)
        }
        batch.setColor(1f, 1f, 1f, 1f)

        // Collectible Drops
        for (i in sim.drops.indices) {
            val d = sim.drops[i]
            if (!d.alive) continue
            drawDrop(batch, sprites, d, elapsed, reducedMotion)
        }

        // Enemies
        val flapFrame = ((elapsed * 6f).toInt() % 2) == 0
        for (i in sim.enemies.indices) {
            val e = sim.enemies[i]
            if (!e.alive || e.state == EnemyState.QUEUED) continue
            drawEnemy(batch, sprites, e, flapFrame, reducedMotion)
        }

        // Boss & Wing Pods
        if (boss != null && boss.alive) {
            val bossTex = when (boss.type) {
                com.happypuppy.galaxyswarm.sim.BossType.DREADNOUGHT_CARRIER -> sprites.bossDreadnought
                com.happypuppy.galaxyswarm.sim.BossType.HIVE_QUEEN_MANTIS -> sprites.bossHiveQueen
                com.happypuppy.galaxyswarm.sim.BossType.SIEGE_CRUISER_LEVIATHAN -> sprites.bossLeviathan
                com.happypuppy.galaxyswarm.sim.BossType.OVERMIND_CORE -> sprites.bossOvermind
            }
            val bw = 186f
            val bh = bw * (bossTex.height.toFloat() / bossTex.width.toFloat())
            batch.setColor(1f, if (boss.hitFlashTimer > 0f) 0.45f else 1f, if (boss.hitFlashTimer > 0f) 0.45f else 1f, 1f)
            batch.draw(bossTex, boss.x - bw * 0.5f, boss.y - bh * 0.5f, bw, bh)

            for (pi in boss.pods.indices) {
                val pod = boss.pods[pi]
                if (!pod.alive) continue
                val podTex = if (flapFrame) sprites.enemyEscort1 else sprites.enemyEscort2
                batch.setColor(0.45f, 0.95f, 1f, 1f)
                drawCenteredRotated(batch, podTex, boss.x + pod.offsetX, boss.y + pod.offsetY, 42f, 42f, 0f)
            }
            batch.setColor(1f, 1f, 1f, 1f)
        }

        // Captured Fighter
        if (sim.captured.state != CapturedShipState.NONE) {
            val tex = sprites.shipCaptured
            val h = 52f
            val w = h * (tex.width.toFloat() / tex.height.toFloat())
            val isTransit = sim.captured.state == CapturedShipState.BEING_PULLED ||
                sim.captured.state == CapturedShipState.RESCUE_DESCENDING
            val spinDeg = ReducedMotionVisuals.capturedShipSpinDeg(isTransit, elapsed, reducedMotion)
            drawCenteredRotated(batch, tex, sim.captured.x, sim.captured.y, w, h, spinDeg)
        }

        // Player Starfighter (single or Dual Fighter) + Energy Shield
        if (sim.player.alive) {
            val blinkHidden = ReducedMotionVisuals.shouldHideRespawnShip(sim.player.respawnInvulnTimer, elapsed, reducedMotion)
            if (!blinkHidden) {
                val shipAlpha = ReducedMotionVisuals.respawnShipAlpha(sim.player.respawnInvulnTimer, reducedMotion)
                val shipTex = if (reducedMotion || ((elapsed * 14f).toInt() % 2) == 0) sprites.shipPlayer1 else sprites.shipPlayer2
                val sh = 58f
                val sw = sh * (shipTex.width.toFloat() / shipTex.height.toFloat())
                batch.setColor(1f, 1f, 1f, shipAlpha)
                if (sim.player.isDualFighter) {
                    batch.draw(shipTex, sim.player.x - SwarmConstants.DUAL_HULL_HALF_SPAN - sw * 0.5f, sim.player.y - sh * 0.5f, sw, sh)
                    batch.draw(shipTex, sim.player.x + SwarmConstants.DUAL_HULL_HALF_SPAN - sw * 0.5f, sim.player.y - sh * 0.5f, sw, sh)
                } else {
                    batch.draw(shipTex, sim.player.x - sw * 0.5f, sim.player.y - sh * 0.5f, sw, sh)
                }
                batch.setColor(1f, 1f, 1f, 1f)

                if (sim.player.shieldCharges > 0) {
                    val shieldSize = if (sim.player.isDualFighter) 96f else 78f
                    batch.setColor(1f, 1f, 1f, ReducedMotionVisuals.shieldAlpha(elapsed, reducedMotion))
                    batch.draw(sprites.shieldHex, sim.player.x - shieldSize * 0.5f, sim.player.y - shieldSize * 0.5f, shieldSize, shieldSize)
                    batch.setColor(1f, 1f, 1f, 1f)
                }
            }
        }

        // Projectiles
        for (i in sim.playerShots.indices) {
            val s = sim.playerShots[i]
            if (!s.alive) continue
            val tex = if (s.isPlasma) sprites.shotPlasma else sprites.shotLaser
            val h = if (s.isPlasma) 26f else 24f
            val w = h * (tex.width.toFloat() / tex.height.toFloat())
            batch.draw(tex, s.x - w * 0.5f, s.y - h * 0.5f, w, h)
        }

        for (i in sim.enemyShots.indices) {
            val s = sim.enemyShots[i]
            if (!s.alive) continue
            val tex = sprites.shotEnemy
            val size = 18f
            batch.draw(tex, s.x - size * 0.5f, s.y - size * 0.5f, size, size)
        }

        // Explosions
        for (i in sim.explosions.indices) {
            val ex = sim.explosions[i]
            val u = (ex.age / ex.duration).coerceIn(0f, 1f)
            val tex = when {
                u < 0.34f -> sprites.fxExplosion1
                u < 0.68f -> sprites.fxExplosion2
                else -> sprites.fxExplosion3
            }
            val size = 58f * ex.scale
            batch.setColor(1f, 1f, 1f, (1f - u * 0.4f).coerceIn(0f, 1f))
            batch.draw(tex, ex.x - size * 0.5f, ex.y - size * 0.5f, size, size)
        }
        batch.setColor(1f, 1f, 1f, 1f)

        // Floating Score Popups & Control Deck Labels
        for (i in sim.floatingTexts.indices) {
            val ft = sim.floatingTexts[i]
            val alpha = (1f - ft.age / ft.duration).coerceIn(0f, 1f)
            val col = if (ft.isAccent) GameUiPalette.ACCENT_WARN else GameUiPalette.TEXT_PRIMARY
            sprites.font.data.setScale(0.42f)
            sprites.font.setColor(col.r, col.g, col.b, alpha)
            layout.setText(sprites.font, ft.text)
            sprites.font.draw(batch, layout, ft.x - layout.width * 0.5f, ft.y + layout.height * 0.5f)
        }

        if (sim.phase == GamePhase.PLAYING) {
            if (settings.controlLayout == ControlLayout.DRAG) {
                GameUiPrimitives.drawCenteredText(
                    batch,
                    sprites.font,
                    layout,
                    if (sim.player.mirrorJamTimer > 0f) "MIRROR JAM ACTIVE - CONTROLS INVERTED" else "SLIDE THUMB HERE TO STEER",
                    SwarmConstants.WORLD_W * 0.5f,
                    deckHintY,
                    scale = SwarmUiTypography.DECK_HINT,
                    color = if (sim.player.mirrorJamTimer > 0f) GameUiPalette.ACCENT_DANGER else GameUiPalette.TEXT_SECONDARY,
                )
            }

            if (sim.mode == GameMode.DELUXE && sim.player.novaBombs > 0) {
                val countIdx = sim.player.novaBombs.coerceIn(0, NOVA_COUNT_LABELS.lastIndex)
                GameUiPrimitives.drawCenteredText(
                    batch,
                    sprites.font,
                    layout,
                    NOVA_COUNT_LABELS[countIdx],
                    novaBtnRect.x + 56f,
                    novaBtnRect.y + novaBtnRect.h * 0.5f,
                    scale = SwarmUiTypography.ROW_LABEL,
                    color = GameUiPalette.BG_CANVAS,
                )
            }
        }

        // Center Banner Text
        if (sim.phase == GamePhase.PLAYING && sim.bannerTimer > 0f && sim.bannerText.isNotBlank()) {
            val alpha = sim.bannerTimer.coerceIn(0f, 1f)
            sprites.font.data.setScale(0.62f)
            sprites.font.setColor(GameUiPalette.ACCENT_PRIMARY.r, GameUiPalette.ACCENT_PRIMARY.g, GameUiPalette.ACCENT_PRIMARY.b, alpha)
            layout.setText(sprites.font, sim.bannerText)
            sprites.font.draw(batch, layout, SwarmConstants.WORLD_W * 0.5f - layout.width * 0.5f, 520f)
        }
        batch.end()

        // Boss HP bar & Nova EMP flash
        if ((boss != null && boss.alive) || (!reducedMotion && sim.novaFlashTimer > 0f)) {
            GameUiPrimitives.enableAlphaBlend()
            shapes.begin(ShapeRenderer.ShapeType.Filled)
            if (boss != null && boss.alive) {
                val barW = 280f
                val barX = SwarmConstants.WORLD_W * 0.5f - barW * 0.5f
                shapes.color = GameUiPalette.SURFACE_ELEVATED
                shapes.rect(barX, bossBarY, barW, 10f)
                val frac = (boss.hp.toFloat() / boss.maxHp.coerceAtLeast(1)).coerceIn(0f, 1f)
                shapes.color = if (boss.barrierActive) GameUiPalette.ACCENT_PRIMARY else GameUiPalette.ACCENT_DANGER
                shapes.rect(barX, bossBarY, barW * frac, 10f)
            }
            if (!reducedMotion && sim.novaFlashTimer > 0f) {
                val flashAlpha = (sim.novaFlashTimer / 0.28f) * 0.55f
                shapes.setColor(0.65f, 0.95f, 1f, flashAlpha)
                shapes.rect(leftX, bottomY, worldW, worldH)
            }
            shapes.end()
        }
    }

    private fun drawEnemy(
        batch: SpriteBatch,
        sprites: SwarmSprites,
        e: EnemyUnit,
        flapFrame: Boolean,
        reducedMotion: Boolean,
    ) {
        val tex = when (e.type) {
            EnemyType.DRONE -> if (flapFrame) sprites.enemyDrone1 else sprites.enemyDrone2
            EnemyType.ESCORT -> if (flapFrame) sprites.enemyEscort1 else sprites.enemyEscort2
            EnemyType.COMMANDER -> if (e.hp >= 2) {
                if (flapFrame) sprites.enemyCommanderFull1 else sprites.enemyCommanderFull2
            } else {
                if (flapFrame) sprites.enemyCommanderDmg1 else sprites.enemyCommanderDmg2
            }
            EnemyType.DRAGONFLY -> if (flapFrame) sprites.enemyDragonfly1 else sprites.enemyDragonfly2
            EnemyType.SCORPION -> if (flapFrame) sprites.enemyScorpion1 else sprites.enemyScorpion2
        }
        val targetH = when (e.type) {
            EnemyType.COMMANDER -> 52f
            EnemyType.ESCORT -> 44f
            EnemyType.DRAGONFLY, EnemyType.SCORPION -> 44f
            EnemyType.DRONE -> 40f
        }
        val targetW = targetH * (tex.width.toFloat() / tex.height.toFloat())
        val morphFlash = ReducedMotionVisuals.isMorphFlashActive(e.morphTelegraphTimer, reducedMotion)
        if (e.hitFlashTimer > 0f || morphFlash) {
            batch.setColor(1f, 0.95f, 0.45f, 1f)
        } else {
            batch.setColor(1f, 1f, 1f, 1f)
        }
        // Assets face DOWN at 0 rotation; headingDeg == 180 means straight down -> rotation = headingDeg - 180
        val rot = if (e.state == EnemyState.FORMATION || e.state == EnemyState.TRACTOR_BEAMING || e.state == EnemyState.TRACTOR_RETURN) {
            0f
        } else {
            -(e.headingDeg - 180f)
        }
        drawCenteredRotated(batch, tex, e.x, e.y, targetW, targetH, rot)
        batch.setColor(1f, 1f, 1f, 1f)
    }

    private fun drawDrop(
        batch: SpriteBatch,
        sprites: SwarmSprites,
        d: DropEntity,
        elapsed: Float,
        reducedMotion: Boolean,
    ) {
        val tex = when (d.type) {
            DropType.CREDIT_50, DropType.CREDIT_100, DropType.CREDIT_250 -> sprites.dropCredit
            DropType.EXTRA_LETTER -> sprites.dropLetterCapsule
            DropType.SHIELD_ORB -> sprites.dropShield
            DropType.SCORE_X2 -> sprites.dropX2
            DropType.RAPID_BOOST -> sprites.dropRapid
            DropType.MAGNET_PULSE -> sprites.dropMagnet
            DropType.WARP_CAPSULE -> sprites.dropWarp
            DropType.CURSED_SKULL -> sprites.dropSkull
        }
        val h = 34f
        val w = h * (tex.width.toFloat() / tex.height.toFloat())
        val bob = ReducedMotionVisuals.dropBobOffset(elapsed, d.id, reducedMotion)
        batch.setColor(1f, if (d.hitFlashTimer > 0f) 0.5f else 1f, if (d.hitFlashTimer > 0f) 0.5f else 1f, 1f)
        batch.draw(tex, d.x - w * 0.5f, d.y + bob - h * 0.5f, w, h)
        batch.setColor(1f, 1f, 1f, 1f)

        if (d.type == DropType.EXTRA_LETTER) {
            val ch = EXTRA_LETTER_STRINGS[d.letterIndex.coerceIn(0, 4)]
            GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, ch, d.x, d.y + bob, 0.38f, GameUiPalette.TEXT_PRIMARY)
        }
    }

    private fun drawCenteredRotated(
        batch: SpriteBatch,
        tex: Texture,
        cx: Float,
        cy: Float,
        w: Float,
        h: Float,
        rotationDeg: Float,
    ) {
        batch.draw(
            tex,
            cx - w * 0.5f,
            cy - h * 0.5f,
            w * 0.5f,
            h * 0.5f,
            w,
            h,
            1f,
            1f,
            rotationDeg,
            0,
            0,
            tex.width,
            tex.height,
            false,
            false,
        )
    }

    private companion object {
        val COLOR_DECK_BTN = Color(0.094f, 0.133f, 0.239f, 0.86f)
        val COLOR_FIRE_BTN = Color(0.13f, 0.83f, 0.93f, 0.24f)
        val COLOR_NOVA_BTN = Color(0.96f, 0.62f, 0.04f, 0.88f)
        val NOVA_COUNT_LABELS = arrayOf("x0", "x1", "x2", "x3")
        val EXTRA_LETTER_STRINGS = arrayOf("E", "X", "T", "R", "A")
    }
}
