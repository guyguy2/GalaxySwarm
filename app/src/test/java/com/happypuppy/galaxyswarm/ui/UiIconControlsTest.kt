package com.happypuppy.galaxyswarm.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * JVM verification of Galaxy Swarm's icon-over-text control registry, touch floors,
 * symmetric modal close-button clearance, and pure-Kotlin isolation.
 */
class UiIconControlsTest {

    @Test
    fun registryHasUniqueIdsDescriptionsAndValidTouchFloors() {
        val ids = HashSet<String>()
        for (spec in SwarmUiControls.ALL) {
            assertTrue("Duplicate control id '${spec.id}'", ids.add(spec.id))
            assertTrue("Empty contentDescription on '${spec.id}'", spec.contentDescription.isNotBlank())
            assertTrue(
                "Control '${spec.id}' minSize ${spec.minSize} must be >= ${SwarmUiControls.MIN_TOUCH_TARGET}",
                spec.minSize >= SwarmUiControls.MIN_TOUCH_TARGET,
            )
        }
        assertEquals(ControlPresentationTier.ICON_ONLY, SwarmUiControls.HUD_PAUSE.tier)
        assertEquals(ControlPresentationTier.ICON_ONLY, SwarmUiControls.DECK_LEFT.tier)
        assertEquals(ControlPresentationTier.ICON_ONLY, SwarmUiControls.DECK_RIGHT.tier)
        assertEquals(ControlPresentationTier.ICON_ONLY, SwarmUiControls.DECK_FIRE.tier)
        assertEquals(ControlPresentationTier.ICON_AND_LABEL, SwarmUiControls.DECK_NOVA.tier)
        assertEquals(ControlPresentationTier.ICON_ONLY, SwarmUiControls.SETTINGS_CLOSE.tier)
        assertEquals(ControlPresentationTier.ICON_ONLY, SwarmUiControls.ABOUT_CLOSE.tier)
        assertEquals(ControlPresentationTier.ICON_ONLY, SwarmUiControls.HOW_TO_PLAY_CLOSE.tier)
    }

    @Test
    fun modalCloseButtonsMeetTouchFloorsAndClearTitles() {
        val htp = SwarmUiLayout.HowToPlay
        assertTrue(htp.closeBtn.w >= 48f && htp.closeBtn.h >= 48f)
        assertTrue(htp.closeBtn.right <= htp.card.right - 8f)
        assertTrue(htp.closeBtn.y >= htp.lines.first().y + 16f)
        assertTrue("HowToPlay title clears closeBtn", htp.card.centerX + 95f <= htp.closeBtn.x - 16f)

        val set = SwarmUiLayout.Settings
        assertTrue(set.closeBtn.w >= 48f && set.closeBtn.h >= 48f)
        assertTrue(set.closeBtn.right <= set.card.right - 8f)
        assertTrue(set.closeBtn.y >= set.rowRects.first().top + 8f)
        assertTrue("Settings title clears closeBtn", set.card.centerX + 75f <= set.closeBtn.x - 16f)

        val about = SwarmUiLayout.About
        assertTrue(about.closeBtn.w >= 48f && about.closeBtn.h >= 48f)
        assertTrue(about.closeBtn.right <= about.card.right - 8f)
        assertFalse("About closeBtn must not overlap logo", overlaps(about.closeBtn, about.logoRect))
    }

    private fun overlaps(a: UiRect, b: UiRect): Boolean =
        a.x < b.right - 0.01f && a.right > b.x + 0.01f &&
            a.y < b.top - 0.01f && a.top > b.y + 0.01f
}
