package com.happypuppy.galaxyswarm.ui

import com.happypuppy.galaxyswarm.sim.SwarmConstants
import java.io.File
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure-Kotlin pinning tests for F7 (ASCII locale score formatting), F8 (safe-area insets),
 * F9 (physical >= 48dp touch targets & >= 8dp gaps), F10 (Reduced Motion strobe elimination &
 * system indicator), F11 (wide/tablet viewport centering), and F12 (tall 20:9 framing & Boss HP bar).
 */
class UiControlSpecsTest {

    @Test
    fun asciiScoreFormatterEmitsOnlyAsciiDigitsUnderArabicLocale() {
        val original = Locale.getDefault()
        try {
            Locale.setDefault(Locale.forLanguageTag("ar-EG"))
            val fntGlyphIds = loadFontGlyphIds()

            for (score in listOf(0, 42, 12_345, 9_876_543)) {
                val formatted = AsciiScoreFormatter.format7(score)
                assertEquals(7, formatted.length)
                for (ch in formatted) {
                    assertTrue("Score char '$ch' must be ASCII digit", ch in '0'..'9')
                    assertTrue("Score char '$ch' must exist in arcade_ui.fnt", ch.code in fntGlyphIds)
                }

                val hiFormatted = AsciiScoreFormatter.formatHi7(score)
                assertEquals(10, hiFormatted.length)
                assertTrue(hiFormatted.startsWith("HI "))
                for (ch in hiFormatted) {
                    assertTrue("HI char '$ch' must exist in arcade_ui.fnt", ch.code in fntGlyphIds)
                }
            }
        } finally {
            Locale.setDefault(original)
        }
    }

    @Test
    fun allInteractiveHudAndModalTargetsMeetPhysical48dpFloorAndSpacing() {
        val minSize = SwarmUiTypography.MIN_TOUCH_TARGET // 64u >= 48.7dp on 411dp Pixel_10
        val minGap = SwarmUiTypography.MIN_CONTROL_GAP // 11u >= 8.4dp on 411dp Pixel_10

        val hud = SwarmUiLayout.topHud(SwarmConstants.WORLD_H)
        assertMinSize("HUD pause", hud.pauseBtn, minSize)

        val deck = SwarmUiLayout.deckControls()
        assertMinSize("Deck left", deck.leftBtn, minSize)
        assertMinSize("Deck right", deck.rightBtn, minSize)
        assertMinSize("Deck fire", deck.fireBtn, minSize)
        assertMinSize("Deck nova", deck.novaBtn, minSize)
        assertNoOverlapWithGap("Deck controls", listOf(deck.leftBtn, deck.rightBtn, deck.fireBtn, deck.novaBtn), minGap)

        val titleControls = listOf(
            SwarmUiLayout.Title.deluxeCard,
            SwarmUiLayout.Title.classicCard,
            SwarmUiLayout.Title.launchBtn,
            SwarmUiLayout.Title.settingsBtn,
            SwarmUiLayout.Title.howToPlayBtn,
        )
        titleControls.forEachIndexed { i, r -> assertMinSize("Title[$i]", r, minSize) }
        assertNoOverlapWithGap("Title", titleControls, minGap)

        val htpControls = listOf(SwarmUiLayout.HowToPlay.closeBtn, SwarmUiLayout.HowToPlay.backBtn)
        htpControls.forEachIndexed { i, r -> assertMinSize("HowToPlay[$i]", r, minSize) }
        assertNoOverlapWithGap("HowToPlay", htpControls, minGap)

        val shopControls = SwarmUiLayout.Shop.itemRects + SwarmUiLayout.Shop.nextBtn
        shopControls.forEachIndexed { i, r -> assertMinSize("Shop[$i]", r, minSize) }
        assertNoOverlapWithGap("Shop", shopControls, minGap)

        val pauseControls = listOf(
            SwarmUiLayout.Pause.resumeBtn,
            SwarmUiLayout.Pause.settingsBtn,
            SwarmUiLayout.Pause.menuBtn,
        )
        pauseControls.forEachIndexed { i, r -> assertMinSize("Pause[$i]", r, minSize) }
        assertNoOverlapWithGap("Pause", pauseControls, minGap)

        assertMinSize("Summary continue", SwarmUiLayout.Summary.continueBtn, minSize)
        assertMinSize("SectorClear next", SwarmUiLayout.SectorClear.nextBtn, minSize)

        val gameOverControls = listOf(SwarmUiLayout.GameOver.playAgainBtn, SwarmUiLayout.GameOver.modeSelectBtn)
        gameOverControls.forEachIndexed { i, r -> assertMinSize("GameOver[$i]", r, minSize) }
        assertNoOverlapWithGap("GameOver", gameOverControls, minGap)

        val settingsControls = SwarmUiLayout.Settings.rowRects +
            SwarmUiLayout.Settings.doneBtn +
            SwarmUiLayout.Settings.closeBtn
        settingsControls.forEachIndexed { i, r -> assertMinSize("Settings[$i]", r, minSize) }
        assertNoOverlapWithGap("Settings", settingsControls, minGap)

        val confirmControls = listOf(SwarmUiLayout.ConfirmReset.cancelBtn, SwarmUiLayout.ConfirmReset.resetBtn)
        confirmControls.forEachIndexed { i, r -> assertMinSize("ConfirmReset[$i]", r, minSize) }
        assertNoOverlapWithGap("ConfirmReset", confirmControls, minGap)

        val aboutControls = listOf(
            SwarmUiLayout.About.closeBtn,
            SwarmUiLayout.About.privacyBtn,
            SwarmUiLayout.About.rateBtn,
            SwarmUiLayout.About.backBtn,
        )
        aboutControls.forEachIndexed { i, r -> assertMinSize("About[$i]", r, minSize) }
        assertNoOverlapWithGap("About", aboutControls, minGap)
    }

    @Test
    fun safeAreaInsetsKeepTopHudAndDeckControlsClearOfCutoutAndGestureBar() {
        // Pixel_10 portrait (~20:9, worldH = 1212f) with 60u display cutout top & 32u gesture bar bottom
        val frame = SwarmUiLayout.viewportCameraFrame(
            worldW = 540f,
            worldH = 1212f,
            topInsetU = 60f,
            bottomInsetU = 32f,
        )
        val hud = SwarmUiLayout.topHud(
            topY = frame.topY,
            leftX = frame.leftX,
            worldW = 540f,
            topInsetU = 60f,
        )
        assertTrue("Pause button top (${hud.pauseBtn.top}) must stay below safeTopY (${frame.safeTopY})", hud.pauseBtn.top <= frame.safeTopY)
        assertTrue("HUD row1 (${hud.row1Y}) must stay below safeTopY (${frame.safeTopY})", hud.row1Y + 8f <= frame.safeTopY)
        assertTrue("Boss HP bar (${hud.bossBarY}) must clear buff strip (${hud.buffY})", hud.bossBarY + 10f < hud.buffY - 8f)

        val deckTall = SwarmUiLayout.deckControls(
            bottomY = frame.bottomY,
            bottomInsetU = 32f,
            leftX = frame.leftX,
            worldW = 540f,
        )
        assertTrue("Tall deck leftBtn clears gesture bar", deckTall.leftBtn.y >= frame.safeBottomY + 10f)
        assertTrue("Tall deck fireBtn clears gesture bar", deckTall.fireBtn.y >= frame.safeBottomY + 10f)

        // 16:9 screen (worldH = 960f) with 24u gesture bar bottom
        val deckStandard = SwarmUiLayout.deckControls(
            bottomY = 0f,
            bottomInsetU = 24f,
            leftX = 0f,
            worldW = 540f,
        )
        assertTrue("16:9 deck leftBtn (${deckStandard.leftBtn.y}) clears 24u gesture bar", deckStandard.leftBtn.y >= 34f)
        assertTrue("16:9 deck fireBtn (${deckStandard.fireBtn.y}) clears 24u gesture bar", deckStandard.fireBtn.y >= 34f)
        assertTrue("16:9 deck fireBtn top (${deckStandard.fireBtn.top}) stays under deck line", deckStandard.fireBtn.top <= SwarmConstants.DECK_TOP_Y)
    }

    @Test
    fun viewportFramingCentersPlayfieldOnTabletsAndTallPhones() {
        // 3:4 portrait tablet: ExtendViewport(540, 960) -> worldW = 720, worldH = 960
        val tablet = SwarmUiLayout.viewportCameraFrame(worldW = 720f, worldH = 960f)
        assertEquals(270f, tablet.baseCamX, 0.01f)
        assertEquals(-90f, tablet.leftX, 0.01f)
        assertEquals(630f, tablet.rightX, 0.01f)
        val tabletHud = SwarmUiLayout.topHud(topY = tablet.topY, leftX = tablet.leftX, worldW = 720f)
        assertTrue("Tablet pauseBtn anchored near right edge (${tabletHud.pauseBtn.right} vs 630)", tabletHud.pauseBtn.right > 600f)
        assertTrue("Tablet HUD left text anchored near left edge (${tabletHud.leftX} vs -90)", tabletHud.leftX < -60f)

        // 20:9 Pixel_10 phone: worldW = 540, worldH = 1212, topInset = 60, bottomInset = 32
        val tall = SwarmUiLayout.viewportCameraFrame(worldW = 540f, worldH = 1212f, topInsetU = 60f, bottomInsetU = 32f)
        val distTop = tall.safeTopY - 480f
        val distBottom = 480f - tall.safeBottomY
        assertEquals("Logical center 480f should be vertically centered in safe area", distTop, distBottom, 0.01f)
        assertTrue("Tall topY >= WORLD_H", tall.topY >= SwarmConstants.WORLD_H)
        assertTrue("Tall bottomY <= 0", tall.bottomY <= 0f)
    }

    @Test
    fun reducedMotionVisualsEliminateStrobesAndReportSystemLock() {
        val sampleTimes = floatArrayOf(0f, 0.03f, 0.06f, 0.11f, 0.17f, 0.25f, 0.50f)
        val expectedPulse = ReducedMotionVisuals.tractorBeamPulse(0f, reducedMotion = true)
        val expectedBossAlpha = ReducedMotionVisuals.bossBeamWarnAlpha(0f, reducedMotion = true)
        val expectedShield = ReducedMotionVisuals.shieldAlpha(0f, reducedMotion = true)

        for (t in sampleTimes) {
            assertFalse("Respawn must never strobe-hide in Reduced Motion", ReducedMotionVisuals.shouldHideRespawnShip(1.0f, t, reducedMotion = true))
            assertEquals(0.55f, ReducedMotionVisuals.respawnShipAlpha(1.0f, reducedMotion = true), 0.001f)
            assertTrue("Morph telegraph stays steady in Reduced Motion", ReducedMotionVisuals.isMorphFlashActive(0.15f, reducedMotion = true))
            assertEquals(expectedPulse, ReducedMotionVisuals.tractorBeamPulse(t, reducedMotion = true), 0.0001f)
            assertEquals(expectedBossAlpha, ReducedMotionVisuals.bossBeamWarnAlpha(t, reducedMotion = true), 0.0001f)
            assertEquals(expectedShield, ReducedMotionVisuals.shieldAlpha(t, reducedMotion = true), 0.0001f)
            assertEquals(0f, ReducedMotionVisuals.capturedShipSpinDeg(isTransit = true, elapsed = t, reducedMotion = true), 0.0001f)
            assertEquals(0f, ReducedMotionVisuals.dropBobOffset(elapsed = t, dropId = 7, reducedMotion = true), 0.0001f)
        }

        assertEquals("ON (SYS)", ReducedMotionVisuals.reducedMotionSettingLabel(userEnabled = false, systemEnabled = true))
        assertEquals("ON (SYS)", ReducedMotionVisuals.reducedMotionSettingLabel(userEnabled = true, systemEnabled = true))
        assertEquals("ON", ReducedMotionVisuals.reducedMotionSettingLabel(userEnabled = true, systemEnabled = false))
        assertEquals("OFF", ReducedMotionVisuals.reducedMotionSettingLabel(userEnabled = false, systemEnabled = false))
    }

    private fun assertMinSize(tag: String, r: UiRect, minSize: Float) {
        assertTrue("$tag width (${r.w}) < $minSize", r.w >= minSize)
        assertTrue("$tag height (${r.h}) < $minSize", r.h >= minSize)
    }

    private fun assertNoOverlapWithGap(tag: String, rects: List<UiRect>, minGap: Float) {
        for (i in rects.indices) {
            for (j in i + 1 until rects.size) {
                val a = rects[i]
                val b = rects[j]
                val hGap = maxOf(a.x - b.right, b.x - a.right)
                val vGap = maxOf(a.y - b.top, b.y - a.top)
                val separation = maxOf(hGap, vGap)
                assertTrue(
                    "$tag: rect[$i]=$a and rect[$j]=$b separation ($separation) < $minGap",
                    separation >= minGap - 0.01f,
                )
            }
        }
    }

    private fun loadFontGlyphIds(): Set<Int> {
        val candidates = listOf(
            File("src/main/assets/fonts/arcade_ui.fnt"),
            File("app/src/main/assets/fonts/arcade_ui.fnt"),
        )
        val fnt = candidates.firstOrNull { it.exists() }
            ?: error("arcade_ui.fnt not found from ${File(".").absolutePath}")
        val ids = HashSet<Int>()
        fnt.readLines().filter { it.startsWith("char ") }.forEach { line ->
            val idToken = line.split(Regex("\\s+")).firstOrNull { it.startsWith("id=") } ?: return@forEach
            idToken.removePrefix("id=").toIntOrNull()?.let(ids::add)
        }
        return ids
    }
}
