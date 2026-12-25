package com.happypuppy.galaxyswarm.ui

import com.happypuppy.galaxyswarm.sim.DeluxeShopAndDrops
import com.happypuppy.galaxyswarm.sim.PlayerState
import com.happypuppy.galaxyswarm.sim.SectorCatalog
import com.happypuppy.galaxyswarm.sim.SwarmConstants
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Verifies enlarged typography tokens, real `arcade_ui.fnt` glyph fit, non-overlapping vertical
 * stacks, and `>= 48` touch target heights across every Galaxy Swarm screen and modal.
 */
class SwarmUiTypographyAndLayoutTest {
    private val advances: Map<Char, Int> by lazy { loadFontAdvances() }

    private fun loadFontAdvances(): Map<Char, Int> {
        val candidates = listOf(
            File("src/main/assets/fonts/arcade_ui.fnt"),
            File("app/src/main/assets/fonts/arcade_ui.fnt"),
        )
        val fnt = candidates.firstOrNull { it.exists() }
            ?: error("arcade_ui.fnt not found from ${File(".").absolutePath}")
        val map = HashMap<Char, Int>()
        fnt.readLines().filter { it.startsWith("char ") }.forEach { line ->
            val fields = line.split(Regex("\\s+")).mapNotNull { token ->
                val parts = token.split("=")
                if (parts.size == 2) parts[0] to parts[1] else null
            }.toMap()
            val id = fields["id"]?.toIntOrNull() ?: return@forEach
            val adv = fields["xadvance"]?.toIntOrNull() ?: return@forEach
            map[id.toChar()] = adv
        }
        return map
    }

    private fun textWidth(text: String, scale: Float): Float {
        val atlasPx = text.sumOf { ch ->
            advances[ch] ?: error("Glyph '$ch' missing from arcade_ui.fnt")
        } + SwarmUiTypography.ATLAS_GLYPH_OVERHANG.toInt()
        return atlasPx * scale
    }

    /** Conservative vertical glyph band centered on `centerY` using em height (`36 * scale`). */
    private fun bandTop(centerY: Float, scale: Float): Float =
        centerY + SwarmUiTypography.ATLAS_EM_SIZE * scale * 0.5f

    private fun bandBottom(centerY: Float, scale: Float): Float =
        centerY - SwarmUiTypography.ATLAS_EM_SIZE * scale * 0.5f

    private fun assertFitsCentered(tag: String, text: String, scale: Float, containerW: Float, minPadEachSide: Float = 10f) {
        val w = textWidth(text, scale)
        assertTrue(
            "$tag: '$text' width ($w) exceeds container ($containerW) with ${minPadEachSide}u pad each side",
            w <= containerW - minPadEachSide * 2f,
        )
    }

    private fun assertTouchTarget(tag: String, rect: UiRect) {
        assertTrue("$tag width (${rect.w}) < ${SwarmUiTypography.MIN_TOUCH_TARGET}", rect.w >= SwarmUiTypography.MIN_TOUCH_TARGET)
        assertTrue("$tag height (${rect.h}) < ${SwarmUiTypography.MIN_TOUCH_TARGET}", rect.h >= SwarmUiTypography.MIN_TOUCH_TARGET)
    }

    private fun assertInsideWorld(tag: String, card: UiRect) {
        assertTrue("$tag left (${card.x}) < 0", card.x >= 0f)
        assertTrue("$tag right (${card.right}) > ${SwarmConstants.WORLD_W}", card.right <= SwarmConstants.WORLD_W)
        assertTrue("$tag bottom (${card.y}) < 0", card.y >= 0f)
        assertTrue("$tag top (${card.top}) > ${SwarmConstants.WORLD_H}", card.top <= SwarmConstants.WORLD_H)
    }

    private fun assertVerticalOrder(tag: String, bands: List<Triple<String, Float, Float>>, minGap: Float = 2f) {
        for (i in 0 until bands.size - 1) {
            val (upperName, _, upperBottom) = bands[i]
            val (lowerName, lowerTop, _) = bands[i + 1]
            assertTrue(
                "$tag: $upperName bottom ($upperBottom) overlaps $lowerName top ($lowerTop), gap=${upperBottom - lowerTop}",
                upperBottom - lowerTop >= minGap,
            )
        }
    }

    @Test
    fun typographyTokensMeetTargetRangesAndStayCrisp() {
        val titleTokens = listOf(
            "TITLE_HERO" to SwarmUiTypography.TITLE_HERO,
            "SPLASH_TITLE" to SwarmUiTypography.SPLASH_TITLE,
            "MODAL_TITLE" to SwarmUiTypography.MODAL_TITLE,
            "CONFIRM_TITLE" to SwarmUiTypography.CONFIRM_TITLE,
        )
        for ((name, v) in titleTokens) {
            assertTrue("$name ($v) outside 0.66..0.72", v in 0.66f..0.72f)
        }
        assertTrue("ABOUT_APP_NAME outside 0.62..0.68", SwarmUiTypography.ABOUT_APP_NAME in 0.62f..0.68f)
        assertTrue("PRIMARY_CTA outside 0.56..0.60", SwarmUiTypography.PRIMARY_CTA in 0.56f..0.60f)

        val rowAndSecondary = listOf(
            "CONFIRM_CTA" to SwarmUiTypography.CONFIRM_CTA,
            "ROW_LABEL" to SwarmUiTypography.ROW_LABEL,
            "SECONDARY_CTA" to SwarmUiTypography.SECONDARY_CTA,
            "MODE_CARD_TITLE" to SwarmUiTypography.MODE_CARD_TITLE,
            "STAT_HIGHLIGHT" to SwarmUiTypography.STAT_HIGHLIGHT,
        )
        for ((name, v) in rowAndSecondary) {
            assertTrue("$name ($v) outside 0.50..0.54", v in 0.50f..0.54f)
        }

        val bodyTokens = listOf(
            "SUBTITLE" to SwarmUiTypography.SUBTITLE,
            "HOW_TO_HEADER" to SwarmUiTypography.HOW_TO_HEADER,
            "BODY" to SwarmUiTypography.BODY,
            "ABOUT_TRUST" to SwarmUiTypography.ABOUT_TRUST,
            "CAPTION" to SwarmUiTypography.CAPTION,
            "DECK_HINT" to SwarmUiTypography.DECK_HINT,
        )
        for ((name, v) in bodyTokens) {
            assertTrue("$name ($v) outside 0.42..0.46", v in 0.42f..0.46f)
        }

        val hudMicroTokens = listOf(
            "HUD_LABEL" to SwarmUiTypography.HUD_LABEL,
            "HUD_BUFF" to SwarmUiTypography.HUD_BUFF,
            "HUD_LIVES" to SwarmUiTypography.HUD_LIVES,
            "HUD_EXTRA_LETTER" to SwarmUiTypography.HUD_EXTRA_LETTER,
            "NOVA_BUTTON" to SwarmUiTypography.NOVA_BUTTON,
        )
        for ((name, v) in hudMicroTokens) {
            assertTrue("$name ($v) outside 0.38..0.42", v in 0.38f..0.42f)
        }

        // Crisp downsampling: all scales <= 1.0 of 36px atlas
        assertTrue(SwarmUiTypography.TITLE_HERO <= 1.0f)
    }

    @Test
    fun topHudFitsWithoutOverlapAcrossStandardAndTallViewports() {
        for (topY in listOf(960f, 1212f)) {
            val tag = "HUD(topY=$topY)"
            val hud = SwarmUiLayout.topHud(topY)
            assertTouchTarget("$tag pauseBtn", hud.pauseBtn)

            // Vertical separation between row1 and row2 inside bar
            assertTrue(
                "$tag row1 top fits inside topY",
                bandTop(hud.row1Y, SwarmUiTypography.HUD_LABEL) <= topY - 4f,
            )
            assertTrue(
                "$tag row1 clears row2",
                bandBottom(hud.row1Y, SwarmUiTypography.HUD_LABEL) >= bandTop(hud.row2Y, SwarmUiTypography.HUD_VALUE) + 4f,
            )
            assertTrue(
                "$tag row2 stays above bar bottom",
                bandBottom(hud.row2Y, SwarmUiTypography.HUD_VALUE) >= hud.barY + 4f,
            )

            // Horizontal separation row 1: SCORE | HI 9999999 | CR 99999 (or CLASSIC) | pauseBtn
            val scoreRight = hud.leftX + textWidth("SCORE", SwarmUiTypography.HUD_LABEL)
            val hiW = textWidth("HI 9999999", SwarmUiTypography.HUD_LABEL)
            val hiLeft = hud.centerX - hiW * 0.5f
            val hiRight = hud.centerX + hiW * 0.5f
            val crLeft = hud.rightX - textWidth("CR 99999", SwarmUiTypography.HUD_LABEL)
            val classicLeft = hud.rightX - textWidth("CLASSIC", SwarmUiTypography.HUD_LABEL)
            assertTrue("$tag SCORE clears HI", scoreRight <= hiLeft - 12f)
            assertTrue("$tag HI clears CR", hiRight <= crLeft - 12f)
            assertTrue("$tag HI clears CLASSIC", hiRight <= classicLeft - 12f)
            assertTrue("$tag rightX clears pauseBtn", hud.rightX <= hud.pauseBtn.x - 10f)

            // Horizontal separation row 2: 0000000 | W16 L9 | E X T R A | x5 (or LIVES x5)
            val scoreValRight = hud.leftX + textWidth("9999999", SwarmUiTypography.HUD_VALUE)
            val waveW = textWidth("W16 L9", SwarmUiTypography.HUD_WAVE)
            val waveLeft = hud.centerX - waveW * 0.5f
            val waveRight = hud.centerX + waveW * 0.5f
            val extraFirstLeft = hud.extraStartX - textWidth("E", SwarmUiTypography.HUD_EXTRA_LETTER) * 0.5f
            val extraLastRight = hud.extraStartX + 4 * hud.extraStepX + textWidth("A", SwarmUiTypography.HUD_EXTRA_LETTER) * 0.5f
            val livesShortLeft = hud.rightX - textWidth("x5", SwarmUiTypography.HUD_LIVES)
            val livesClassicLeft = hud.rightX - textWidth("LIVES x5", SwarmUiTypography.HUD_LIVES)
            assertTrue("$tag scoreVal clears wave", scoreValRight <= waveLeft - 12f)
            assertTrue("$tag wave clears EXTRA", waveRight <= extraFirstLeft - 12f)
            assertTrue("$tag EXTRA clears x5", extraLastRight <= livesShortLeft - 8f)
            assertTrue("$tag wave clears LIVES x5", waveRight <= livesClassicLeft - 12f)

            // Max simultaneous buffs fit across world width
            val maxBuffs = "2X RAPID SHIELD(2) MAGNET MIRROR-JAM!"
            assertTrue(
                "$tag max buffs fit",
                hud.leftX + textWidth(maxBuffs, SwarmUiTypography.HUD_BUFF) <= SwarmConstants.WORLD_W - 16f,
            )
        }
    }

    @Test
    fun titleModalFitsAndHasValidTouchTargets() {
        val s = SwarmUiLayout.Title
        assertInsideWorld("Title", s.card)
        assertTouchTarget("Title deluxeCard", s.deluxeCard)
        assertTouchTarget("Title classicCard", s.classicCard)
        assertTouchTarget("Title launchBtn", s.launchBtn)
        assertTouchTarget("Title settingsBtn", s.settingsBtn)
        assertTouchTarget("Title howToPlayBtn", s.howToPlayBtn)

        assertFitsCentered("Title hero", s.TITLE_TEXT, SwarmUiTypography.TITLE_HERO, s.innerW)
        assertFitsCentered("Title sub", s.SUBTITLE_TEXT, SwarmUiTypography.BODY, s.innerW)

        // Mode cards horizontal & internal vertical fit
        assertFitsCentered("Deluxe title", s.DELUXE_TITLE, SwarmUiTypography.MODE_CARD_TITLE, s.deluxeCard.w)
        assertFitsCentered("Deluxe sub", s.DELUXE_SUB, SwarmUiTypography.CAPTION, s.deluxeCard.w)
        assertFitsCentered("Deluxe HI", "HI 9999999", SwarmUiTypography.CAPTION, s.deluxeCard.w)

        assertFitsCentered("Classic title", s.CLASSIC_TITLE, SwarmUiTypography.MODE_CARD_TITLE, s.classicCard.w)
        assertFitsCentered("Classic sub", s.CLASSIC_SUB, SwarmUiTypography.CAPTION, s.classicCard.w)
        assertFitsCentered("Classic HI", "HI 9999999", SwarmUiTypography.CAPTION, s.classicCard.w)

        assertVerticalOrder(
            "ModeCard internal",
            listOf(
                Triple("top", s.deluxeCard.top, s.deluxeCard.top),
                Triple("title", bandTop(s.deluxeCard.y + s.MODE_TITLE_OFFSET_Y, SwarmUiTypography.MODE_CARD_TITLE), bandBottom(s.deluxeCard.y + s.MODE_TITLE_OFFSET_Y, SwarmUiTypography.MODE_CARD_TITLE)),
                Triple("sub", bandTop(s.deluxeCard.y + s.MODE_SUB_OFFSET_Y, SwarmUiTypography.CAPTION), bandBottom(s.deluxeCard.y + s.MODE_SUB_OFFSET_Y, SwarmUiTypography.CAPTION)),
                Triple("hi", bandTop(s.deluxeCard.y + s.MODE_HI_OFFSET_Y, SwarmUiTypography.CAPTION), bandBottom(s.deluxeCard.y + s.MODE_HI_OFFSET_Y, SwarmUiTypography.CAPTION)),
                Triple("bottom", s.deluxeCard.y, s.deluxeCard.y),
            ),
            minGap = 6f,
        )

        for (line in s.DELUXE_HINT_LINES + s.CLASSIC_HINT_LINES) {
            assertFitsCentered("Mode hint", line, SwarmUiTypography.CAPTION, s.innerW)
        }
        assertFitsCentered("Launch CTA", s.LAUNCH_TEXT, SwarmUiTypography.PRIMARY_CTA, s.launchBtn.w)
        assertFitsCentered("Settings CTA", s.SETTINGS_TEXT, SwarmUiTypography.SECONDARY_CTA, s.settingsBtn.w)
        assertFitsCentered("HowToPlay CTA", s.HOW_TO_PLAY_TEXT, SwarmUiTypography.SECONDARY_CTA, s.howToPlayBtn.w)
        assertFitsCentered("Title footer", s.FOOTER_TEXT, SwarmUiTypography.CAPTION, s.innerW)

        assertVerticalOrder(
            "Title stack",
            listOf(
                Triple("cardTop", s.card.top, s.card.top),
                Triple("ship", s.SHIP_Y + s.SHIP_SIZE, s.SHIP_Y),
                Triple("title", bandTop(s.TITLE_Y, SwarmUiTypography.TITLE_HERO), bandBottom(s.TITLE_Y, SwarmUiTypography.TITLE_HERO)),
                Triple("subtitle", bandTop(s.SUBTITLE_Y, SwarmUiTypography.BODY), bandBottom(s.SUBTITLE_Y, SwarmUiTypography.BODY)),
                Triple("modeCards", s.deluxeCard.top, s.deluxeCard.y),
                Triple("hint1", bandTop(s.HINT_LINE_1_Y, SwarmUiTypography.CAPTION), bandBottom(s.HINT_LINE_1_Y, SwarmUiTypography.CAPTION)),
                Triple("hint2", bandTop(s.HINT_LINE_2_Y, SwarmUiTypography.CAPTION), bandBottom(s.HINT_LINE_2_Y, SwarmUiTypography.CAPTION)),
                Triple("launchBtn", s.launchBtn.top, s.launchBtn.y),
                Triple("secondaryBtns", s.settingsBtn.top, s.settingsBtn.y),
                Triple("footer", bandTop(s.FOOTER_Y, SwarmUiTypography.CAPTION), bandBottom(s.FOOTER_Y, SwarmUiTypography.CAPTION)),
                Triple("cardBottom", s.card.y, s.card.y),
            ),
            minGap = 6f,
        )
    }

    @Test
    fun settingsModalFitsAllRowStatesAndTouchTargets() {
        val s = SwarmUiLayout.Settings
        assertInsideWorld("Settings", s.card)
        assertFitsCentered("Settings title", s.TITLE_TEXT, SwarmUiTypography.MODAL_TITLE, s.rowW)
        assertFitsCentered("Settings DONE", s.DONE_TEXT, SwarmUiTypography.PRIMARY_CTA, s.doneBtn.w)
        assertTouchTarget("Settings DONE", s.doneBtn)

        val worstCaseRows = listOf(
            Triple("Sound Effects", "OFF", true),
            Triple("Music Mode", "16-Bit Arcade", true),
            Triple("Music Mode", "Amiga Paula", true),
            Triple("Haptic Vibration", "OFF", true),
            Triple("Controls", "Arcade Buttons", false),
            Triple("Controls", "Thumb Drag", false),
            Triple("Auto-Fire (Drag)", "OFF", false),
            Triple("Reduced Motion", "ON (SYS)", true),
            Triple("Reduced Motion", "OFF", true),
            Triple("Reset High Scores", "CLEAR", false),
            Triple("About Galaxy Swarm", "v10.10.10", true),
        )
        for ((label, value, hasIcon) in worstCaseRows) {
            val leftOffset = if (hasIcon) s.ROW_LABEL_WITH_ICON_X else s.ROW_INSET_X
            val rightInset = if (label.startsWith("About")) s.ROW_VALUE_WITH_CHEVRON_INSET_X else s.ROW_INSET_X
            val leftRightEdge = leftOffset + textWidth(label, SwarmUiTypography.ROW_LABEL)
            val rightLeftEdge = s.rowW - rightInset - textWidth(value, SwarmUiTypography.ROW_LABEL)
            assertTrue(
                "Settings '$label' ($leftRightEdge) overlaps '$value' ($rightLeftEdge)",
                rightLeftEdge - leftRightEdge >= 20f,
            )
        }
        assertTouchTarget("Settings closeBtn", s.closeBtn)

        val bands = mutableListOf(
            Triple("cardTop", s.card.top, s.card.top),
            Triple("title", bandTop(s.TITLE_Y, SwarmUiTypography.MODAL_TITLE), bandBottom(s.TITLE_Y, SwarmUiTypography.MODAL_TITLE)),
        )
        s.rowRects.forEachIndexed { idx, rect ->
            assertTouchTarget("Settings row $idx", rect)
            assertTrue(
                "Settings row $idx text height fits row",
                SwarmUiTypography.ATLAS_EM_SIZE * SwarmUiTypography.ROW_LABEL <= rect.h - 16f,
            )
            bands.add(Triple("row$idx", rect.top, rect.y))
        }
        bands.add(Triple("doneBtn", s.doneBtn.top, s.doneBtn.y))
        bands.add(Triple("cardBottom", s.card.y, s.card.y))
        assertVerticalOrder("Settings stack", bands, minGap = 6f)
    }

    @Test
    fun aboutModalFitsWidenedTrustPillButtonsAndStack() {
        val s = SwarmUiLayout.About
        assertInsideWorld("About", s.card)
        assertTrue("About trust pill width (${s.trustPill.w}) must be in 390..410", s.trustPill.w in 390f..410f)
        assertTouchTarget("About privacyBtn", s.privacyBtn)
        assertTouchTarget("About rateBtn", s.rateBtn)
        assertTouchTarget("About backBtn", s.backBtn)
        assertTouchTarget("About closeBtn", s.closeBtn)

        assertFitsCentered("About app name", s.APP_NAME_TEXT, SwarmUiTypography.ABOUT_APP_NAME, s.btnW)
        assertFitsCentered("About version", "Version 10.10.10 (1000)", SwarmUiTypography.SUBTITLE, s.btnW)
        assertFitsCentered("About trust pill", s.TRUST_TEXT, SwarmUiTypography.ABOUT_TRUST, s.trustPill.w, minPadEachSide = 16f)
        assertTrue(
            "About trust text height fits pill",
            SwarmUiTypography.ATLAS_EM_SIZE * SwarmUiTypography.ABOUT_TRUST <= s.trustPill.h - 12f,
        )
        assertFitsCentered("About body1", s.BODY_1_TEXT, SwarmUiTypography.BODY, s.btnW)
        assertFitsCentered("About body2", s.BODY_2_TEXT, SwarmUiTypography.BODY, s.btnW)
        assertFitsCentered("About privacy", s.PRIVACY_TEXT, SwarmUiTypography.SECONDARY_CTA, s.privacyBtn.w)
        assertFitsCentered("About rate", s.RATE_TEXT, SwarmUiTypography.SECONDARY_CTA, s.rateBtn.w)
        assertFitsCentered("About back", s.BACK_TEXT, SwarmUiTypography.PRIMARY_CTA, s.backBtn.w)

        assertVerticalOrder(
            "About stack",
            listOf(
                Triple("cardTop", s.card.top, s.card.top),
                Triple("logo", s.logoRect.top, s.logoRect.y),
                Triple("appName", bandTop(s.APP_NAME_Y, SwarmUiTypography.ABOUT_APP_NAME), bandBottom(s.APP_NAME_Y, SwarmUiTypography.ABOUT_APP_NAME)),
                Triple("version", bandTop(s.VERSION_Y, SwarmUiTypography.SUBTITLE), bandBottom(s.VERSION_Y, SwarmUiTypography.SUBTITLE)),
                Triple("trustPill", s.trustPill.top, s.trustPill.y),
                Triple("body1", bandTop(s.BODY_1_Y, SwarmUiTypography.BODY), bandBottom(s.BODY_1_Y, SwarmUiTypography.BODY)),
                Triple("body2", bandTop(s.BODY_2_Y, SwarmUiTypography.BODY), bandBottom(s.BODY_2_Y, SwarmUiTypography.BODY)),
                Triple("privacyBtn", s.privacyBtn.top, s.privacyBtn.y),
                Triple("rateBtn", s.rateBtn.top, s.rateBtn.y),
                Triple("backBtn", s.backBtn.top, s.backBtn.y),
                Triple("cardBottom", s.card.y, s.card.y),
            ),
            minGap = 6f,
        )
    }

    @Test
    fun shopModalFitsAllOffersAcrossTiersAndTouchTargets() {
        val s = SwarmUiLayout.Shop
        assertInsideWorld("Shop", s.card)
        assertTrue("Shop card clears HUD_BOTTOM_Y", s.card.top <= SwarmConstants.HUD_BOTTOM_Y - 12f)
        assertTouchTarget("Shop nextBtn", s.nextBtn)
        assertFitsCentered("Shop title", s.TITLE_TEXT, SwarmUiTypography.MODAL_TITLE, s.innerW)
        assertFitsCentered("Shop credits", "AVAILABLE CREDITS: 99999", SwarmUiTypography.SUBTITLE, s.innerW)
        assertFitsCentered("Shop next", s.NEXT_TEXT, SwarmUiTypography.PRIMARY_CTA, s.nextBtn.w)

        val playerStates = listOf(
            PlayerState(weaponLevel = 1, volleyCap = 2, thrusterTier = 0, shieldCharges = 0, novaBombs = 0, lives = 3, credits = 1500),
            PlayerState(weaponLevel = 3, volleyCap = 6, thrusterTier = 2, shieldCharges = 2, novaBombs = 3, lives = 5, credits = 1500),
            PlayerState(weaponLevel = 4, volleyCap = 8, thrusterTier = 3, shieldCharges = 2, novaBombs = 3, lives = 5, credits = 0),
        )
        for (player in playerStates) {
            val offers = DeluxeShopAndDrops.buildShopOffers(player)
            offers.forEachIndexed { idx, offer ->
                val r = s.itemRects[idx]
                assertTouchTarget("Shop item $idx", r)
                val priceText = if (offer.atMax) "MAX" else "${offer.cost} CR"
                val priceLeft = r.w - s.ITEM_INSET_X - textWidth(priceText, SwarmUiTypography.ROW_LABEL)
                val titleRight = s.ITEM_INSET_X + textWidth(offer.title, SwarmUiTypography.ROW_LABEL)
                val subRight = s.ITEM_INSET_X + textWidth(offer.subtitle, SwarmUiTypography.CAPTION)
                assertTrue("Shop '${offer.title}' clears '$priceText'", priceLeft - titleRight >= 16f)
                assertTrue("Shop '${offer.subtitle}' clears '$priceText'", priceLeft - subRight >= 16f)

                assertVerticalOrder(
                    "Shop item $idx internal",
                    listOf(
                        Triple("top", r.top, r.top),
                        Triple("title", bandTop(r.y + s.ITEM_TITLE_OFFSET_Y, SwarmUiTypography.ROW_LABEL), bandBottom(r.y + s.ITEM_TITLE_OFFSET_Y, SwarmUiTypography.ROW_LABEL)),
                        Triple("sub", bandTop(r.y + s.ITEM_SUB_OFFSET_Y, SwarmUiTypography.CAPTION), bandBottom(r.y + s.ITEM_SUB_OFFSET_Y, SwarmUiTypography.CAPTION)),
                        Triple("bottom", r.y, r.y),
                    ),
                    minGap = 4f,
                )
            }
        }

        val bands = mutableListOf(
            Triple("cardTop", s.card.top, s.card.top),
            Triple("title", bandTop(s.TITLE_Y, SwarmUiTypography.MODAL_TITLE), bandBottom(s.TITLE_Y, SwarmUiTypography.MODAL_TITLE)),
            Triple("credits", bandTop(s.CREDITS_Y, SwarmUiTypography.SUBTITLE), bandBottom(s.CREDITS_Y, SwarmUiTypography.SUBTITLE)),
        )
        s.itemRects.forEachIndexed { idx, r -> bands.add(Triple("item$idx", r.top, r.y)) }
        bands.add(Triple("nextBtn", s.nextBtn.top, s.nextBtn.y))
        bands.add(Triple("cardBottom", s.card.y, s.card.y))
        assertVerticalOrder("Shop stack", bands, minGap = 6f)
    }

    @Test
    fun howToPlayLinesWrapAndFitCleanly() {
        val s = SwarmUiLayout.HowToPlay
        assertInsideWorld("HowToPlay", s.card)
        assertTouchTarget("HowToPlay backBtn", s.backBtn)
        assertTouchTarget("HowToPlay closeBtn", s.closeBtn)
        val innerW = s.card.w - s.PAD * 2f
        assertFitsCentered("HowToPlay title", s.TITLE_TEXT, SwarmUiTypography.MODAL_TITLE, innerW)
        assertFitsCentered("HowToPlay back", s.BACK_TEXT, SwarmUiTypography.PRIMARY_CTA, s.backBtn.w)

        val bands = mutableListOf(
            Triple("cardTop", s.card.top, s.card.top),
            Triple("title", bandTop(s.TITLE_Y, SwarmUiTypography.MODAL_TITLE), bandBottom(s.TITLE_Y, SwarmUiTypography.MODAL_TITLE)),
        )
        for (line in s.lines) {
            val sc = if (line.isHeader) SwarmUiTypography.HOW_TO_HEADER else SwarmUiTypography.BODY
            val w = textWidth(line.text, sc)
            assertTrue("HowToPlay '${line.text}' ($w) exceeds innerW ($innerW)", w <= innerW - 8f)
            bands.add(Triple(line.text, bandTop(line.y, sc), bandBottom(line.y, sc)))
        }
        bands.add(Triple("backBtn", s.backBtn.top, s.backBtn.y))
        bands.add(Triple("cardBottom", s.card.y, s.card.y))
        assertVerticalOrder("HowToPlay stack", bands, minGap = 6f)
    }

    @Test
    fun pauseSummarySectorGameOverConfirmResetAndSplashFitCleanly() {
        // Pause
        val p = SwarmUiLayout.Pause
        assertInsideWorld("Pause", p.card)
        assertTouchTarget("Pause resume", p.resumeBtn)
        assertTouchTarget("Pause settings", p.settingsBtn)
        assertTouchTarget("Pause menu", p.menuBtn)
        assertFitsCentered("Pause title", p.TITLE_TEXT, SwarmUiTypography.MODAL_TITLE, p.btnW)
        assertFitsCentered("Pause sub", "Wave 99 - Score 9999999", SwarmUiTypography.SUBTITLE, p.btnW)
        assertFitsCentered("Pause resume", p.RESUME_TEXT, SwarmUiTypography.PRIMARY_CTA, p.resumeBtn.w)
        assertFitsCentered("Pause settings", p.SETTINGS_TEXT, SwarmUiTypography.SECONDARY_CTA, p.settingsBtn.w)
        assertFitsCentered("Pause menu", p.MENU_TEXT, SwarmUiTypography.SECONDARY_CTA, p.menuBtn.w)
        assertVerticalOrder(
            "Pause stack",
            listOf(
                Triple("top", p.card.top, p.card.top),
                Triple("title", bandTop(p.TITLE_Y, SwarmUiTypography.MODAL_TITLE), bandBottom(p.TITLE_Y, SwarmUiTypography.MODAL_TITLE)),
                Triple("sub", bandTop(p.SUBTITLE_Y, SwarmUiTypography.SUBTITLE), bandBottom(p.SUBTITLE_Y, SwarmUiTypography.SUBTITLE)),
                Triple("resume", p.resumeBtn.top, p.resumeBtn.y),
                Triple("settings", p.settingsBtn.top, p.settingsBtn.y),
                Triple("menu", p.menuBtn.top, p.menuBtn.y),
                Triple("bottom", p.card.y, p.card.y),
            ),
            minGap = 6f,
        )

        // Summary (Challenge + Meteor Storm)
        val sum = SwarmUiLayout.Summary
        assertInsideWorld("Summary", sum.card)
        assertTouchTarget("Summary continue", sum.continueBtn)
        assertFitsCentered("Summary meteor", sum.METEOR_TITLE, SwarmUiTypography.MODAL_TITLE, sum.btnW)
        assertFitsCentered("Summary challenge", sum.CHALLENGE_TITLE, SwarmUiTypography.MODAL_TITLE, sum.btnW)
        assertFitsCentered("Summary l1a", "Rocks & Crates Blasted: 99", SwarmUiTypography.SUBTITLE, sum.btnW)
        assertFitsCentered("Summary l2a", "Treasure Crates: 9 (+999 CR)", SwarmUiTypography.SUBTITLE, sum.btnW)
        assertFitsCentered("Summary l1b", "NUMBER OF HITS: 40 / 40", SwarmUiTypography.SUBTITLE, sum.btnW)
        assertFitsCentered("Summary l2b", "PERFECT 40/40! +10,000 BONUS", SwarmUiTypography.SUBTITLE, sum.btnW)
        assertFitsCentered("Summary continue", sum.CONTINUE_TEXT, SwarmUiTypography.PRIMARY_CTA, sum.continueBtn.w)
        assertVerticalOrder(
            "Summary stack",
            listOf(
                Triple("top", sum.card.top, sum.card.top),
                Triple("title", bandTop(sum.TITLE_Y, SwarmUiTypography.MODAL_TITLE), bandBottom(sum.TITLE_Y, SwarmUiTypography.MODAL_TITLE)),
                Triple("line1", bandTop(sum.LINE_1_Y, SwarmUiTypography.SUBTITLE), bandBottom(sum.LINE_1_Y, SwarmUiTypography.SUBTITLE)),
                Triple("line2", bandTop(sum.LINE_2_Y, SwarmUiTypography.SUBTITLE), bandBottom(sum.LINE_2_Y, SwarmUiTypography.SUBTITLE)),
                Triple("continue", sum.continueBtn.top, sum.continueBtn.y),
                Triple("bottom", sum.card.y, sum.card.y),
            ),
            minGap = 6f,
        )

        // Sector Clear
        val sc = SwarmUiLayout.SectorClear
        assertInsideWorld("SectorClear", sc.card)
        assertTouchTarget("SectorClear next", sc.nextBtn)
        assertFitsCentered("SectorClear title", sc.TITLE_TEXT, SwarmUiTypography.MODAL_TITLE, sc.btnW)
        for (sector in SectorCatalog.SECTORS) {
            assertFitsCentered("Sector ${sector.name}", sector.name, SwarmUiTypography.STAT_HIGHLIGHT, sc.btnW)
        }
        assertFitsCentered("SectorClear score", "SCORE: 9999999", SwarmUiTypography.STAT_HIGHLIGHT, sc.btnW)
        assertFitsCentered("SectorClear next", sc.NEXT_TEXT, SwarmUiTypography.PRIMARY_CTA, sc.nextBtn.w)
        assertVerticalOrder(
            "SectorClear stack",
            listOf(
                Triple("top", sc.card.top, sc.card.top),
                Triple("title", bandTop(sc.TITLE_Y, SwarmUiTypography.MODAL_TITLE), bandBottom(sc.TITLE_Y, SwarmUiTypography.MODAL_TITLE)),
                Triple("sector", bandTop(sc.SECTOR_Y, SwarmUiTypography.STAT_HIGHLIGHT), bandBottom(sc.SECTOR_Y, SwarmUiTypography.STAT_HIGHLIGHT)),
                Triple("score", bandTop(sc.SCORE_Y, SwarmUiTypography.STAT_HIGHLIGHT), bandBottom(sc.SCORE_Y, SwarmUiTypography.STAT_HIGHLIGHT)),
                Triple("next", sc.nextBtn.top, sc.nextBtn.y),
                Triple("bottom", sc.card.y, sc.card.y),
            ),
            minGap = 6f,
        )

        // Game Over
        val go = SwarmUiLayout.GameOver
        assertInsideWorld("GameOver", go.card)
        assertTouchTarget("GameOver playAgain", go.playAgainBtn)
        assertTouchTarget("GameOver modeSelect", go.modeSelectBtn)
        assertFitsCentered("GameOver title", go.TITLE_TEXT, SwarmUiTypography.SPLASH_TITLE, go.btnW)
        assertFitsCentered("GameOver best", go.NEW_BEST_TEXT, SwarmUiTypography.SUBTITLE, go.btnW)
        assertFitsCentered("GameOver final", "FINAL SCORE: 9999999", SwarmUiTypography.STAT_HIGHLIGHT, go.btnW)
        assertFitsCentered("GameOver high", "HIGH SCORE: 9999999 (Wave 99)", SwarmUiTypography.BODY, go.btnW)
        assertFitsCentered("GameOver play", go.PLAY_AGAIN_TEXT, SwarmUiTypography.PRIMARY_CTA, go.playAgainBtn.w)
        assertFitsCentered("GameOver mode", go.MODE_SELECT_TEXT, SwarmUiTypography.SECONDARY_CTA, go.modeSelectBtn.w)
        assertVerticalOrder(
            "GameOver stack",
            listOf(
                Triple("top", go.card.top, go.card.top),
                Triple("title", bandTop(go.TITLE_Y, SwarmUiTypography.SPLASH_TITLE), bandBottom(go.TITLE_Y, SwarmUiTypography.SPLASH_TITLE)),
                Triple("newBest", bandTop(go.NEW_BEST_Y, SwarmUiTypography.SUBTITLE), bandBottom(go.NEW_BEST_Y, SwarmUiTypography.SUBTITLE)),
                Triple("final", bandTop(go.FINAL_SCORE_Y, SwarmUiTypography.STAT_HIGHLIGHT), bandBottom(go.FINAL_SCORE_Y, SwarmUiTypography.STAT_HIGHLIGHT)),
                Triple("high", bandTop(go.HIGH_SCORE_Y, SwarmUiTypography.BODY), bandBottom(go.HIGH_SCORE_Y, SwarmUiTypography.BODY)),
                Triple("playAgain", go.playAgainBtn.top, go.playAgainBtn.y),
                Triple("modeSelect", go.modeSelectBtn.top, go.modeSelectBtn.y),
                Triple("bottom", go.card.y, go.card.y),
            ),
            minGap = 6f,
        )

        // Confirm Reset
        val cr = SwarmUiLayout.ConfirmReset
        assertInsideWorld("ConfirmReset", cr.card)
        assertTouchTarget("ConfirmReset cancel", cr.cancelBtn)
        assertTouchTarget("ConfirmReset reset", cr.resetBtn)
        assertFitsCentered("ConfirmReset title", cr.TITLE_TEXT, SwarmUiTypography.CONFIRM_TITLE, cr.card.w - cr.PAD * 2f)
        assertFitsCentered("ConfirmReset body", cr.BODY_TEXT, SwarmUiTypography.BODY, cr.card.w - cr.PAD * 2f)
        assertFitsCentered("ConfirmReset cancel", cr.CANCEL_TEXT, SwarmUiTypography.CONFIRM_CTA, cr.cancelBtn.w)
        assertFitsCentered("ConfirmReset reset", cr.RESET_TEXT, SwarmUiTypography.CONFIRM_CTA, cr.resetBtn.w)
        assertVerticalOrder(
            "ConfirmReset stack",
            listOf(
                Triple("top", cr.card.top, cr.card.top),
                Triple("title", bandTop(cr.TITLE_Y, SwarmUiTypography.CONFIRM_TITLE), bandBottom(cr.TITLE_Y, SwarmUiTypography.CONFIRM_TITLE)),
                Triple("body", bandTop(cr.BODY_Y, SwarmUiTypography.BODY), bandBottom(cr.BODY_Y, SwarmUiTypography.BODY)),
                Triple("btns", cr.cancelBtn.top, cr.cancelBtn.y),
                Triple("bottom", cr.card.y, cr.card.y),
            ),
            minGap = 6f,
        )

        // Splash & Deck
        assertFitsCentered("Splash presents", SwarmUiLayout.Splash.PRESENTS_TEXT, SwarmUiTypography.SUBTITLE, SwarmConstants.WORLD_W)
        assertFitsCentered("Splash title", SwarmUiLayout.Splash.TITLE_TEXT, SwarmUiTypography.SPLASH_TITLE, SwarmConstants.WORLD_W)
        assertFitsCentered("Splash skip", SwarmUiLayout.Splash.SKIP_TEXT, SwarmUiTypography.BODY, SwarmConstants.WORLD_W)
        assertFitsCentered("Deck mirror jam", "MIRROR JAM ACTIVE - CONTROLS INVERTED", SwarmUiTypography.DECK_HINT, SwarmConstants.WORLD_W)
        assertFitsCentered("Nova button", "NOVA x3", SwarmUiTypography.NOVA_BUTTON, 80f, minPadEachSide = 6f)
    }
}
