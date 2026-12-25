package com.happypuppy.galaxyswarm.ui

import com.happypuppy.galaxyswarm.sim.SwarmConstants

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

    const val MIN_TOUCH_TARGET = 48f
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
)

/**
 * Pure-Kotlin geometry and copy specs for every modal and HUD bar in Galaxy Swarm.
 * Shared directly by SwarmHudAndModals and JVM glyph-fit tests.
 */
object SwarmUiLayout {
    fun topHud(topY: Float): TopHudSpec {
        val barH = 74f
        val barY = (topY - barH - 8f).coerceAtLeast(SwarmConstants.HUD_BOTTOM_Y)
        val pauseBtn = UiRect(SwarmConstants.WORLD_W - 68f, barY + 10f, 52f, 52f)
        return TopHudSpec(
            barY = barY,
            barH = barH,
            pauseBtn = pauseBtn,
            row1Y = barY + 52f,
            row2Y = barY + 24f,
            leftX = 16f,
            centerX = 224f,
            rightX = 456f,
            extraStartX = 340f,
            extraStepX = 18f,
            buffY = barY - 14f,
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
        val card = UiRect(30f, 148f, 480f, 684f)
        const val PAD = 20f
        const val GAP = 12f
        val innerW = card.w - PAD * 2f
        val halfW = (innerW - GAP) * 0.5f

        val deluxeCard = UiRect(card.x + PAD, 464f, halfW, 116f)
        val classicCard = UiRect(card.x + PAD + halfW + GAP, 464f, halfW, 116f)
        val launchBtn = UiRect(card.x + PAD, 300f, innerW, 62f)
        val settingsBtn = UiRect(card.x + PAD, 224f, halfW, 58f)
        val howToPlayBtn = UiRect(card.x + PAD + halfW + GAP, 224f, halfW, 58f)

        const val SHIP_SIZE = 64f
        const val SHIP_Y = 724f
        const val TITLE_Y = 668f
        const val SUBTITLE_Y = 620f

        const val MODE_TITLE_OFFSET_Y = 88f
        const val MODE_SUB_OFFSET_Y = 56f
        const val MODE_HI_OFFSET_Y = 24f

        const val HINT_LINE_1_Y = 430f
        const val HINT_LINE_2_Y = 398f
        const val FOOTER_Y = 186f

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
        val card = UiRect(28f, 112f, 484f, 736f)
        const val PAD = 22f
        val closeBtn = UiRect(card.right - 60f, card.top - 68f, 48f, 48f)
        val backBtn = UiRect(card.x + PAD, card.y + 24f, card.w - PAD * 2f, 58f)
        const val TITLE_Y = 804f
        const val TITLE_TEXT = "HOW TO PLAY"
        const val BACK_TEXT = "BACK"
        val textLeftX = card.x + PAD

        val lines = listOf(
            HowToPlayLine("1. SLIDE & BLAST", true, 738f),
            HowToPlayLine("Slide thumb in the lower deck to steer.", false, 704f),
            HowToPlayLine("Switch to Arcade Buttons in Settings.", false, 672f),
            HowToPlayLine("2. DUAL FIGHTER RESCUE", true, 624f),
            HowToPlayLine("Let a Scarab Commander beam your ship,", false, 590f),
            HowToPlayLine("then shoot it while DIVING to dock Twins!", false, 558f),
            HowToPlayLine("3. ESCORT COMBOS", true, 510f),
            HowToPlayLine("Blast a diving Commander with 2 Mantis", false, 476f),
            HowToPlayLine("Escorts for a 1,600 pt formation bonus.", false, 444f),
            HowToPlayLine("4. DELUXE DROPS & SHOP", true, 396f),
            HowToPlayLine("Collect Credits and E-X-T-R-A (5 = 1UP).", false, 362f),
            HowToPlayLine("Upgrade at the Outpost Shop every 4 waves.", false, 330f),
            HowToPlayLine("5. CURSED SKULL", true, 282f),
            HowToPlayLine("Dodge it or shoot it 3x for a jackpot!", false, 248f),
        )
    }

    object Shop {
        val card = UiRect(30f, 96f, 480f, 768f)
        const val PAD = 20f
        const val ITEM_INSET_X = 14f
        val innerW = card.w - PAD * 2f

        const val TITLE_TEXT = "SPACE OUTPOST SHOP"
        const val NEXT_TEXT = "NEXT SECTOR"
        const val TITLE_Y = 824f
        const val CREDITS_Y = 778f

        const val ITEM_HEIGHT = 78f
        const val ITEM_STEP = 88f
        const val ITEM_START_Y = 668f
        const val ITEM_TITLE_OFFSET_Y = 54f
        const val ITEM_SUB_OFFSET_Y = 22f
        const val ITEM_PRICE_OFFSET_Y = 39f

        val itemRects = List(6) { i ->
            UiRect(card.x + PAD, ITEM_START_Y - i * ITEM_STEP, innerW, ITEM_HEIGHT)
        }
        val nextBtn = UiRect(card.x + PAD, 132f, innerW, 60f)
    }

    object Pause {
        val card = UiRect(46f, 278f, 448f, 394f)
        const val PAD = 24f
        val btnW = card.w - PAD * 2f

        const val TITLE_TEXT = "GAME PAUSED"
        const val RESUME_TEXT = "RESUME SORTIE"
        const val SETTINGS_TEXT = "SETTINGS"
        const val MENU_TEXT = "MAIN MENU"

        const val TITLE_Y = 620f
        const val SUBTITLE_Y = 562f
        val resumeBtn = UiRect(card.x + PAD, 452f, btnW, 60f)
        val settingsBtn = UiRect(card.x + PAD, 378f, btnW, 58f)
        val menuBtn = UiRect(card.x + PAD, 304f, btnW, 58f)
    }

    object Summary {
        val card = UiRect(40f, 298f, 460f, 350f)
        const val PAD = 24f
        val btnW = card.w - PAD * 2f

        const val METEOR_TITLE = "METEOR STORM CLEAR"
        const val CHALLENGE_TITLE = "CHALLENGING STAGE"
        const val CONTINUE_TEXT = "CONTINUE"

        const val TITLE_Y = 594f
        const val LINE_1_Y = 512f
        const val LINE_2_Y = 456f
        val continueBtn = UiRect(card.x + PAD, 326f, btnW, 60f)
    }

    object SectorClear {
        val card = UiRect(46f, 294f, 448f, 368f)
        const val PAD = 24f
        val btnW = card.w - PAD * 2f

        const val TITLE_TEXT = "SECTOR CLEARED!"
        const val NEXT_TEXT = "NEXT SECTOR"

        const val TITLE_Y = 606f
        const val SECTOR_Y = 538f
        const val SCORE_Y = 482f
        val nextBtn = UiRect(card.x + PAD, 324f, btnW, 60f)
    }

    object GameOver {
        val card = UiRect(44f, 254f, 452f, 458f)
        const val PAD = 24f
        val btnW = card.w - PAD * 2f

        const val TITLE_TEXT = "GAME OVER"
        const val NEW_BEST_TEXT = "NEW BEST SCORE!"
        const val PLAY_AGAIN_TEXT = "PLAY AGAIN"
        const val MODE_SELECT_TEXT = "MODE SELECT"

        const val TITLE_Y = 656f
        const val NEW_BEST_Y = 598f
        const val FINAL_SCORE_Y = 540f
        const val HIGH_SCORE_Y = 488f
        val playAgainBtn = UiRect(card.x + PAD, 360f, btnW, 60f)
        val modeSelectBtn = UiRect(card.x + PAD, 282f, btnW, 58f)
    }

    object Settings {
        val card = UiRect(36f, 124f, 468f, 712f)
        const val PAD = 20f
        const val ROW_INSET_X = 16f
        const val ROW_ICON_OFFSET_X = 28f
        const val ROW_LABEL_WITH_ICON_X = 48f
        const val ROW_VALUE_WITH_CHEVRON_INSET_X = 36f
        val rowW = card.w - PAD * 2f

        const val TITLE_TEXT = "SETTINGS"
        const val DONE_TEXT = "DONE"
        const val TITLE_Y = 786f

        val closeBtn = UiRect(card.right - 60f, card.top - 74f, 48f, 48f)

        const val ROW_HEIGHT = 56f
        const val ROW_STEP = 64f
        const val ROW_START_Y = 678f

        val rowRects = List(8) { i ->
            UiRect(card.x + PAD, ROW_START_Y - i * ROW_STEP, rowW, ROW_HEIGHT)
        }
        val doneBtn = UiRect(card.x + PAD, 148f, rowW, 58f)
    }

    object ConfirmReset {
        val card = UiRect(40f, 304f, 460f, 332f)
        const val PAD = 24f
        const val GAP = 14f
        val halfW = (card.w - PAD * 2f - GAP) * 0.5f

        const val TITLE_TEXT = "RESET HIGH SCORES?"
        const val BODY_TEXT = "Clears Deluxe & Classic best scores."
        const val CANCEL_TEXT = "CANCEL"
        const val RESET_TEXT = "RESET"

        const val TITLE_Y = 576f
        const val BODY_Y = 496f
        val cancelBtn = UiRect(card.x + PAD, 336f, halfW, 58f)
        val resetBtn = UiRect(card.x + PAD + halfW + GAP, 336f, halfW, 58f)
    }

    object About {
        val card = UiRect(36f, 160f, 468f, 648f)
        const val PAD = 24f
        val btnW = card.w - PAD * 2f

        val closeBtn = UiRect(card.right - 60f, card.top - 60f, 48f, 48f)

        const val APP_NAME_TEXT = "GALAXY SWARM"
        const val TRUST_TEXT = "Offline - Ad-free - No data collected"
        const val BODY_1_TEXT = "16-bit retro formation space shooter"
        const val BODY_2_TEXT = "Happy Puppy Apps - MIT License"
        const val PRIVACY_TEXT = "PRIVACY POLICY"
        const val RATE_TEXT = "RATE ON PLAY"
        const val BACK_TEXT = "BACK"

        val logoRect = UiRect(card.centerX - 60f, 656f, 120f, 120f)
        const val APP_NAME_Y = 614f
        const val VERSION_Y = 568f
        val trustPill = UiRect(card.centerX - 204f, 490f, 408f, 46f)
        const val BODY_1_Y = 454f
        const val BODY_2_Y = 414f
        val privacyBtn = UiRect(card.x + PAD, 322f, btnW, 54f)
        val rateBtn = UiRect(card.x + PAD, 256f, btnW, 54f)
        val backBtn = UiRect(card.x + PAD, 184f, btnW, 58f)
    }
}
