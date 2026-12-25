package com.happypuppy.galaxyswarm.ui

import com.happypuppy.galaxyswarm.sim.SwarmConstants
import kotlin.math.sin

/**
 * Pure-Kotlin typography scale tokens for Galaxy Swarm (`540x960` portrait, `arcade_ui.fnt` 36px atlas).
 * Strictly zero android.* or com.badlogic.gdx.* imports so JVM unit tests verify exact glyph fit.
 *
 * Equivalent sp on a 411 dp-wide portrait phone: `eqSp = 27.43f * scale`.
 */
object SwarmUiTypography {
    const val ATLAS_EM_SIZE = 36f
    const val ATLAS_LINE_HEIGHT = 44f
    const val ATLAS_GLYPH_OVERHANG = 4f
    const val EQ_SP_PER_SCALE = 27.43f

    // Modal and screen titles (target 0.66-0.72 -> 18.1-19.8 sp)
    const val TITLE_HERO = 0.72f
    const val SPLASH_TITLE = 0.70f
    const val MODAL_TITLE = 0.68f
    const val CONFIRM_TITLE = 0.66f

    // About app name (target 0.62-0.68 -> 17.0-18.7 sp)
    const val ABOUT_APP_NAME = 0.66f

    // Primary CTAs (target 0.56-0.60 -> 15.4-16.5 sp)
    const val PRIMARY_CTA = 0.58f

    // Settings / menu row labels, secondary buttons, mode card headers (target 0.50-0.54 -> 13.7-14.8 sp)
    const val CONFIRM_CTA = 0.54f
    const val ROW_LABEL = 0.52f
    const val SECONDARY_CTA = 0.52f
    const val MODE_CARD_TITLE = 0.50f
    const val STAT_HIGHLIGHT = 0.50f

    // Subtitles, body copy, trust pill, captions, footer (target 0.42-0.46 -> 11.5-12.6 sp)
    const val SUBTITLE = 0.46f
    const val HOW_TO_HEADER = 0.46f
    const val BODY = 0.44f
    const val ABOUT_TRUST = 0.44f
    const val CAPTION = 0.42f
    const val DECK_HINT = 0.42f

    // Top HUD values & micro-labels (micro-labels target 0.38-0.42 -> 10.4-11.5 sp)
    const val HUD_VALUE = 0.46f
    const val HUD_WAVE = 0.44f
    const val HUD_LIVES = 0.42f
    const val HUD_EXTRA_LETTER = 0.42f
    const val HUD_LABEL = 0.40f
    const val HUD_BUFF = 0.40f
    const val NOVA_BUTTON = 0.40f

    // 64u guarantees >= 48.7dp physical touch targets on 411dp portrait phones (Pixel_10).
    const val MIN_TOUCH_TARGET = 64f
    const val MIN_CONTROL_GAP = 11f
}

/** Pure-Kotlin axis-aligned rectangle in Y-up world coordinates (`540x960`). */
data class UiRect(
    val x: Float,
    val y: Float,
    val w: Float,
    val h: Float,
) {
    val centerX: Float get() = x + w * 0.5f
    val centerY: Float get() = y + h * 0.5f
    val right: Float get() = x + w
    val top: Float get() = y + h
}

data class HowToPlayLine(
    val text: String,
    val isHeader: Boolean,
    val y: Float,
)

/**
 * Thread-safe mutable pixel safe-area inset holder (UI thread writer, GL thread reader, zero alloc).
 */
class SafeAreaInsetsPx {
    @Volatile var top: Int = 0
    @Volatile var bottom: Int = 0
    @Volatile var left: Int = 0
    @Volatile var right: Int = 0

    fun set(topPx: Int, bottomPx: Int, leftPx: Int, rightPx: Int) {
        top = topPx.coerceAtLeast(0)
        bottom = bottomPx.coerceAtLeast(0)
        left = leftPx.coerceAtLeast(0)
        right = rightPx.coerceAtLeast(0)
    }
}

data class ViewportCameraFrame(
    val baseCamX: Float,
    val baseCamY: Float,
    val leftX: Float,
    val bottomY: Float,
    val rightX: Float,
    val topY: Float,
    val safeTopY: Float,
    val safeBottomY: Float,
)

data class DeckControlSpec(
    val leftBtn: UiRect,
    val rightBtn: UiRect,
    val fireBtn: UiRect,
    val novaBtn: UiRect,
    val hintY: Float,
)

data class TopHudSpec(
    val barY: Float,
    val barH: Float,
    val pauseBtn: UiRect,
    val row1Y: Float,
    val row2Y: Float,
    val leftX: Float,
    val centerX: Float,
    val rightX: Float,
    val extraStartX: Float,
    val extraStepX: Float,
    val buffY: Float,
    val bossBarY: Float,
)

/**
 * Pure-Kotlin locale-independent ASCII digit formatter for `arcade_ui.fnt` (ASCII 32..126).
 * Prevents Arabic/Persian/Nepali default locales from emitting unsupported non-ASCII digits.
 */
object AsciiScoreFormatter {
    fun formatPaddedInto(value: Int, digits: Int, out: CharArray, offset: Int = 0) {
        var n = value.coerceAtLeast(0)
        for (i in digits - 1 downTo 0) {
            out[offset + i] = ('0'.code + (n % 10)).toChar()
            n /= 10
        }
    }

    fun format7(value: Int): String {
        val buf = CharArray(7)
        formatPaddedInto(value, 7, buf, 0)
        return String(buf)
    }

    fun formatHi7(value: Int): String {
        val buf = CharArray(10)
        buf[0] = 'H'
        buf[1] = 'I'
        buf[2] = ' '
        formatPaddedInto(value, 7, buf, 3)
        return String(buf)
    }
}

/**
 * Pure-Kotlin visual modulation helpers ensuring Reduced Motion eliminates all high-frequency
 * strobes, flashing telegraphs, oscillations, and spins.
 */
object ReducedMotionVisuals {
    fun shouldHideRespawnShip(respawnInvulnTimer: Float, elapsed: Float, reducedMotion: Boolean): Boolean =
        !reducedMotion && respawnInvulnTimer > 0f && ((elapsed * 16f).toInt() % 2 == 0)

    fun respawnShipAlpha(respawnInvulnTimer: Float, reducedMotion: Boolean): Float =
        if (reducedMotion && respawnInvulnTimer > 0f) 0.55f else 1f

    fun isMorphFlashActive(morphTelegraphTimer: Float, reducedMotion: Boolean): Boolean =
        when {
            morphTelegraphTimer <= 0f -> false
            reducedMotion -> true
            else -> ((morphTelegraphTimer * 24f).toInt() % 2 == 0)
        }

    fun tractorBeamPulse(elapsed: Float, reducedMotion: Boolean): Float =
        if (reducedMotion) 0.85f else (0.70f + 0.30f * sin(elapsed * 16f))

    fun bossBeamWarnAlpha(elapsed: Float, reducedMotion: Boolean): Float =
        if (reducedMotion) 0.28f else (0.22f + 0.15f * sin(elapsed * 22f))

    fun shieldAlpha(elapsed: Float, reducedMotion: Boolean): Float =
        if (reducedMotion) 0.80f else (0.72f + 0.18f * sin(elapsed * 8f))

    fun capturedShipSpinDeg(isTransit: Boolean, elapsed: Float, reducedMotion: Boolean): Float =
        if (!reducedMotion && isTransit) elapsed * 540f else 0f

    fun dropBobOffset(elapsed: Float, dropId: Int, reducedMotion: Boolean): Float =
        if (reducedMotion) 0f else sin(elapsed * 6f + dropId) * 1.5f

    fun reducedMotionSettingLabel(userEnabled: Boolean, systemEnabled: Boolean): String =
        when {
            systemEnabled -> "ON (SYS)"
            userEnabled -> "ON"
            else -> "OFF"
        }
}

/**
 * Pure-Kotlin geometry and copy specs for every modal, viewport frame, deck control, and HUD bar
 * in Galaxy Swarm. Shared directly by SwarmHudAndModals, SwarmRenderer, and JVM layout tests.
 */
object SwarmUiLayout {
    fun viewportCameraFrame(
        worldW: Float,
        worldH: Float,
        topInsetU: Float = 0f,
        bottomInsetU: Float = 0f,
    ): ViewportCameraFrame {
        // Center horizontally on the 540u logical playfield so wide/tablet screens never pin left.
        val baseCamX = SwarmConstants.WORLD_W * 0.5f
        val leftX = baseCamX - worldW * 0.5f
        val rightX = baseCamX + worldW * 0.5f

        val baseCamY = if (worldH <= SwarmConstants.WORLD_H + 0.01f) {
            SwarmConstants.WORLD_H * 0.5f
        } else {
            val centeredY = SwarmConstants.WORLD_H * 0.5f + (topInsetU - bottomInsetU) * 0.5f
            val minCamY = SwarmConstants.WORLD_H - worldH * 0.5f
            val maxCamY = worldH * 0.5f
            centeredY.coerceIn(minCamY, maxCamY)
        }
        val bottomY = baseCamY - worldH * 0.5f
        val topY = baseCamY + worldH * 0.5f
        return ViewportCameraFrame(
            baseCamX = baseCamX,
            baseCamY = baseCamY,
            leftX = leftX,
            bottomY = bottomY,
            rightX = rightX,
            topY = topY,
            safeTopY = topY - topInsetU,
            safeBottomY = bottomY + bottomInsetU,
        )
    }

    fun deckControls(
        bottomY: Float = 0f,
        bottomInsetU: Float = 0f,
        leftX: Float = 0f,
        worldW: Float = SwarmConstants.WORLD_W,
        leftInsetU: Float = 0f,
        rightInsetU: Float = 0f,
    ): DeckControlSpec {
        val safeBottomY = bottomY + bottomInsetU
        val btnY = maxOf(18f, safeBottomY + 12f).coerceAtMost(SwarmConstants.DECK_TOP_Y - 82f)
        val fireBtnY = (btnY - 2f).coerceAtLeast(safeBottomY + 10f).coerceAtMost(SwarmConstants.DECK_TOP_Y - 86f)
        val contentLeft = leftX + leftInsetU
        val contentRight = leftX + worldW - rightInsetU

        val leftBtn = UiRect(contentLeft + 18f, btnY, 88f, 76f)
        val rightBtn = UiRect(contentLeft + 118f, btnY, 88f, 76f)
        val fireBtn = UiRect(contentRight - 114f, fireBtnY, 92f, 84f)
        val novaBtn = UiRect(contentRight - 98f, maxOf(114f, fireBtn.top + 14f), 80f, 64f)
        val hintY = ((safeBottomY + SwarmConstants.DECK_TOP_Y) * 0.5f)
            .coerceIn(safeBottomY + 24f, 68f)

        return DeckControlSpec(
            leftBtn = leftBtn,
            rightBtn = rightBtn,
            fireBtn = fireBtn,
            novaBtn = novaBtn,
            hintY = hintY,
        )
    }

    fun topHud(
        topY: Float,
        leftX: Float = 0f,
        worldW: Float = SwarmConstants.WORLD_W,
        topInsetU: Float = 0f,
        leftInsetU: Float = 0f,
        rightInsetU: Float = 0f,
    ): TopHudSpec {
        val barH = 76f
        val safeTopY = topY - topInsetU
        val barY = if (topInsetU > 0f) {
            (safeTopY - barH).coerceAtLeast(852f)
        } else {
            (safeTopY - barH).coerceAtLeast(884f)
        }
        val contentLeft = leftX + leftInsetU
        val contentRight = leftX + worldW - rightInsetU
        val contentW = (contentRight - contentLeft).coerceAtLeast(SwarmConstants.WORLD_W)
        val pauseBtn = UiRect(contentRight - 72f, barY + 6f, 64f, 64f)
        val hudLeftX = contentLeft + 16f
        val hudRightX = pauseBtn.x - 12f
        val hudCenterX = contentLeft + contentW * 0.415f
        val extraStartX = hudRightX - 116f

        return TopHudSpec(
            barY = barY,
            barH = barH,
            pauseBtn = pauseBtn,
            row1Y = barY + 54f,
            row2Y = barY + 24f,
            leftX = hudLeftX,
            centerX = hudCenterX,
            rightX = hudRightX,
            extraStartX = extraStartX,
            extraStepX = 18f,
            buffY = barY - 14f,
            bossBarY = barY - 36f,
        )
    }

    object Splash {
        const val PRESENTS_TEXT = "HAPPY PUPPY APPS PRESENTS"
        const val TITLE_TEXT = "GALAXY SWARM"
        const val SKIP_TEXT = "TAP TO SKIP"
        const val PRESENTS_Y = 420f
        const val TITLE_Y = 265f
        const val SKIP_Y = 148f
    }

    object Title {
        val card = UiRect(30f, 134f, 480f, 706f)
        const val PAD = 20f
        const val GAP = 12f
        val innerW = card.w - PAD * 2f
        val halfW = (innerW - GAP) * 0.5f

        val deluxeCard = UiRect(card.x + PAD, 480f, halfW, 116f)
        val classicCard = UiRect(card.x + PAD + halfW + GAP, 480f, halfW, 116f)
        val launchBtn = UiRect(card.x + PAD, 314f, innerW, 64f)
        val settingsBtn = UiRect(card.x + PAD, 236f, halfW, 64f)
        val howToPlayBtn = UiRect(card.x + PAD + halfW + GAP, 236f, halfW, 64f)

        const val SHIP_SIZE = 64f
        const val SHIP_Y = 740f
        const val TITLE_Y = 684f
        const val SUBTITLE_Y = 636f

        const val MODE_TITLE_OFFSET_Y = 88f
        const val MODE_SUB_OFFSET_Y = 56f
        const val MODE_HI_OFFSET_Y = 24f

        const val HINT_LINE_1_Y = 448f
        const val HINT_LINE_2_Y = 416f
        const val FOOTER_Y = 178f

        const val TITLE_TEXT = "GALAXY SWARM"
        const val SUBTITLE_TEXT = "16-BIT ARCADE SPACE SHOOTER"
        const val DELUXE_TITLE = "DELUXE"
        const val DELUXE_SUB = "Shop, Drops, Bosses"
        const val CLASSIC_TITLE = "CLASSIC ARCADE"
        const val CLASSIC_SUB = "1981 Purist Rules"
        val DELUXE_HINT_LINES = listOf(
            "4 Weapon Tiers, Space Outpost Shop,",
            "Meteor Storms & 4 Bosses",
        )
        val CLASSIC_HINT_LINES = listOf(
            "Pure 1981 waves: Tractor Beam",
            "Dual Fighter & Challenging Stages",
        )
        const val LAUNCH_TEXT = "LAUNCH SORTIE"
        const val SETTINGS_TEXT = "SETTINGS"
        const val HOW_TO_PLAY_TEXT = "HOW TO PLAY"
        const val FOOTER_TEXT = "Offline-first - Zero ads - HappyPuppyApps"
    }

    object HowToPlay {
        val card = UiRect(28f, 102f, 484f, 756f)
        const val PAD = 22f
        val closeBtn = UiRect(card.right - 76f, card.top - 76f, 64f, 64f)
        val backBtn = UiRect(card.x + PAD, card.y + 24f, card.w - PAD * 2f, 64f)
        const val TITLE_Y = 814f
        const val TITLE_TEXT = "HOW TO PLAY"
        const val BACK_TEXT = "BACK"
        val textLeftX = card.x + PAD

        val lines = listOf(
            HowToPlayLine("1. SLIDE & BLAST", true, 748f),
            HowToPlayLine("Slide thumb in the lower deck to steer.", false, 714f),
            HowToPlayLine("Switch to Arcade Buttons in Settings.", false, 682f),
            HowToPlayLine("2. DUAL FIGHTER RESCUE", true, 634f),
            HowToPlayLine("Let a Scarab Commander beam your ship,", false, 600f),
            HowToPlayLine("then shoot it while DIVING to dock Twins!", false, 568f),
            HowToPlayLine("3. ESCORT COMBOS", true, 520f),
            HowToPlayLine("Blast a diving Commander with 2 Mantis", false, 486f),
            HowToPlayLine("Escorts for a 1,600 pt formation bonus.", false, 454f),
            HowToPlayLine("4. DELUXE DROPS & SHOP", true, 406f),
            HowToPlayLine("Collect Credits and E-X-T-R-A (5 = 1UP).", false, 372f),
            HowToPlayLine("Upgrade at the Outpost Shop every 4 waves.", false, 340f),
            HowToPlayLine("5. CURSED SKULL", true, 292f),
            HowToPlayLine("Dodge it or shoot it 3x for a jackpot!", false, 258f),
        )
    }

    object Shop {
        val card = UiRect(30f, 104f, 480f, 768f)
        const val PAD = 20f
        const val ITEM_INSET_X = 14f
        val innerW = card.w - PAD * 2f

        const val TITLE_TEXT = "SPACE OUTPOST SHOP"
        const val NEXT_TEXT = "NEXT SECTOR"
        const val TITLE_Y = 834f
        const val CREDITS_Y = 790f

        const val ITEM_HEIGHT = 76f
        const val ITEM_STEP = 88f
        const val ITEM_START_Y = 684f
        const val ITEM_TITLE_OFFSET_Y = 52f
        const val ITEM_SUB_OFFSET_Y = 22f
        const val ITEM_PRICE_OFFSET_Y = 38f

        val itemRects = List(6) { i ->
            UiRect(card.x + PAD, ITEM_START_Y - i * ITEM_STEP, innerW, ITEM_HEIGHT)
        }
        val nextBtn = UiRect(card.x + PAD, 134f, innerW, 64f)
    }

    object Pause {
        val card = UiRect(46f, 282f, 448f, 408f)
        const val PAD = 24f
        val btnW = card.w - PAD * 2f

        const val TITLE_TEXT = "GAME PAUSED"
        const val RESUME_TEXT = "RESUME SORTIE"
        const val SETTINGS_TEXT = "SETTINGS"
        const val MENU_TEXT = "MAIN MENU"

        const val TITLE_Y = 636f
        const val SUBTITLE_Y = 580f
        val resumeBtn = UiRect(card.x + PAD, 464f, btnW, 64f)
        val settingsBtn = UiRect(card.x + PAD, 386f, btnW, 64f)
        val menuBtn = UiRect(card.x + PAD, 308f, btnW, 64f)
    }

    object Summary {
        val card = UiRect(40f, 294f, 460f, 358f)
        const val PAD = 24f
        val btnW = card.w - PAD * 2f

        const val METEOR_TITLE = "METEOR STORM CLEAR"
        const val CHALLENGE_TITLE = "CHALLENGING STAGE"
        const val CONTINUE_TEXT = "CONTINUE"

        const val TITLE_Y = 598f
        const val LINE_1_Y = 516f
        const val LINE_2_Y = 460f
        val continueBtn = UiRect(card.x + PAD, 322f, btnW, 64f)
    }

    object SectorClear {
        val card = UiRect(46f, 290f, 448f, 376f)
        const val PAD = 24f
        val btnW = card.w - PAD * 2f

        const val TITLE_TEXT = "SECTOR CLEARED!"
        const val NEXT_TEXT = "NEXT SECTOR"

        const val TITLE_Y = 610f
        const val SECTOR_Y = 542f
        const val SCORE_Y = 486f
        val nextBtn = UiRect(card.x + PAD, 320f, btnW, 64f)
    }

    object GameOver {
        val card = UiRect(44f, 246f, 452f, 474f)
        const val PAD = 24f
        val btnW = card.w - PAD * 2f

        const val TITLE_TEXT = "GAME OVER"
        const val NEW_BEST_TEXT = "NEW BEST SCORE!"
        const val PLAY_AGAIN_TEXT = "PLAY AGAIN"
        const val MODE_SELECT_TEXT = "MODE SELECT"

        const val TITLE_Y = 664f
        const val NEW_BEST_Y = 606f
        const val FINAL_SCORE_Y = 548f
        const val HIGH_SCORE_Y = 496f
        val playAgainBtn = UiRect(card.x + PAD, 362f, btnW, 64f)
        val modeSelectBtn = UiRect(card.x + PAD, 282f, btnW, 64f)
    }

    object Settings {
        val card = UiRect(36f, 68f, 468f, 804f)
        const val PAD = 20f
        const val ROW_INSET_X = 16f
        const val ROW_ICON_OFFSET_X = 28f
        const val ROW_LABEL_WITH_ICON_X = 48f
        const val ROW_VALUE_WITH_CHEVRON_INSET_X = 36f
        val rowW = card.w - PAD * 2f

        const val TITLE_TEXT = "SETTINGS"
        const val DONE_TEXT = "DONE"
        const val TITLE_Y = 828f

        val closeBtn = UiRect(card.right - 76f, card.top - 76f, 64f, 64f)

        const val ROW_HEIGHT = 64f
        const val ROW_STEP = 76f
        const val ROW_START_Y = 716f

        val rowRects = List(8) { i ->
            UiRect(card.x + PAD, ROW_START_Y - i * ROW_STEP, rowW, ROW_HEIGHT)
        }
        val doneBtn = UiRect(card.x + PAD, 96f, rowW, 64f)
    }

    object ConfirmReset {
        val card = UiRect(40f, 300f, 460f, 340f)
        const val PAD = 24f
        const val GAP = 14f
        val halfW = (card.w - PAD * 2f - GAP) * 0.5f

        const val TITLE_TEXT = "RESET HIGH SCORES?"
        const val BODY_TEXT = "Clears Deluxe & Classic best scores."
        const val CANCEL_TEXT = "CANCEL"
        const val RESET_TEXT = "RESET"

        const val TITLE_Y = 580f
        const val BODY_Y = 500f
        val cancelBtn = UiRect(card.x + PAD, 332f, halfW, 64f)
        val resetBtn = UiRect(card.x + PAD + halfW + GAP, 332f, halfW, 64f)
    }

    object About {
        val card = UiRect(36f, 176f, 468f, 670f)
        const val PAD = 24f
        val btnW = card.w - PAD * 2f

        val closeBtn = UiRect(card.right - 76f, card.top - 76f, 64f, 64f)

        const val APP_NAME_TEXT = "GALAXY SWARM"
        const val TRUST_TEXT = "Offline - Ad-free - No data collected"
        const val BODY_1_TEXT = "16-bit retro formation space shooter"
        const val BODY_2_TEXT = "Happy Puppy Apps - MIT License"
        const val PRIVACY_TEXT = "PRIVACY POLICY"
        const val RATE_TEXT = "RATE ON PLAY"
        const val BACK_TEXT = "BACK"

        val logoRect = UiRect(card.centerX - 58f, 704f, 116f, 116f)
        const val APP_NAME_Y = 664f
        const val VERSION_Y = 618f
        val trustPill = UiRect(card.centerX - 204f, 540f, 408f, 46f)
        const val BODY_1_Y = 504f
        const val BODY_2_Y = 464f
        val privacyBtn = UiRect(card.x + PAD, 362f, btnW, 64f)
        val rateBtn = UiRect(card.x + PAD, 284f, btnW, 64f)
        val backBtn = UiRect(card.x + PAD, 204f, btnW, 64f)
    }
}
