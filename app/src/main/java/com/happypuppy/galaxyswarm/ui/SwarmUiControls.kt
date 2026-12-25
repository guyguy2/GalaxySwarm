package com.happypuppy.galaxyswarm.ui

/**
 * Pure-Kotlin icon control registry for Galaxy Swarm (zero libGDX / Android imports).
 * Aligns with games/common_ui/STANDARDS.md Section 2.4 for JVM touch-target and tier verification.
 */
enum class ControlPresentationTier {
    ICON_ONLY,
    ICON_AND_LABEL,
}

data class IconControlSpec(
    val id: String,
    val contentDescription: String,
    val tier: ControlPresentationTier,
    val minSize: Float = SwarmUiControls.MIN_TOUCH_TARGET,
)

object SwarmUiControls {
    const val MIN_TOUCH_TARGET: Float = 64f
    const val MIN_CONTROL_GAP: Float = 11f

    val HUD_PAUSE = IconControlSpec("hud_pause", "Pause game", ControlPresentationTier.ICON_ONLY)
    val DECK_LEFT = IconControlSpec("deck_left", "Steer ship left", ControlPresentationTier.ICON_ONLY)
    val DECK_RIGHT = IconControlSpec("deck_right", "Steer ship right", ControlPresentationTier.ICON_ONLY)
    val DECK_FIRE = IconControlSpec("deck_fire", "Fire laser", ControlPresentationTier.ICON_ONLY)
    val DECK_NOVA = IconControlSpec("deck_nova", "Trigger Nova EMP bomb", ControlPresentationTier.ICON_AND_LABEL)

    val TITLE_SETTINGS = IconControlSpec("title_settings", "Open settings", ControlPresentationTier.ICON_AND_LABEL)
    val TITLE_HOW_TO_PLAY = IconControlSpec("title_how_to_play", "How to play", ControlPresentationTier.ICON_AND_LABEL)

    val PAUSE_SETTINGS = IconControlSpec("pause_settings", "Open settings", ControlPresentationTier.ICON_AND_LABEL)
    val PAUSE_MAIN_MENU = IconControlSpec("pause_main_menu", "Return to main menu", ControlPresentationTier.ICON_AND_LABEL)

    val HOW_TO_PLAY_CLOSE = IconControlSpec("how_to_play_close", "Close how to play", ControlPresentationTier.ICON_ONLY)
    val HOW_TO_PLAY_BACK = IconControlSpec("how_to_play_back", "Back to title", ControlPresentationTier.ICON_AND_LABEL)

    val SETTINGS_CLOSE = IconControlSpec("settings_close", "Close settings", ControlPresentationTier.ICON_ONLY)
    val SETTINGS_SFX = IconControlSpec("settings_sfx", "Toggle sound effects", ControlPresentationTier.ICON_AND_LABEL)
    val SETTINGS_MUSIC = IconControlSpec("settings_music", "Cycle music mode", ControlPresentationTier.ICON_AND_LABEL)
    val SETTINGS_HAPTICS = IconControlSpec("settings_haptics", "Toggle haptic vibration", ControlPresentationTier.ICON_AND_LABEL)
    val SETTINGS_MOTION = IconControlSpec("settings_motion", "Toggle reduced motion", ControlPresentationTier.ICON_AND_LABEL)
    val SETTINGS_ABOUT = IconControlSpec("settings_about", "About Galaxy Swarm", ControlPresentationTier.ICON_AND_LABEL)

    val ABOUT_CLOSE = IconControlSpec("about_close", "Close about", ControlPresentationTier.ICON_ONLY)
    val ABOUT_BACK = IconControlSpec("about_back", "Back to settings", ControlPresentationTier.ICON_AND_LABEL)

    val ALL: List<IconControlSpec> = listOf(
        HUD_PAUSE,
        DECK_LEFT,
        DECK_RIGHT,
        DECK_FIRE,
        DECK_NOVA,
        TITLE_SETTINGS,
        TITLE_HOW_TO_PLAY,
        PAUSE_SETTINGS,
        PAUSE_MAIN_MENU,
        HOW_TO_PLAY_CLOSE,
        HOW_TO_PLAY_BACK,
        SETTINGS_CLOSE,
        SETTINGS_SFX,
        SETTINGS_MUSIC,
        SETTINGS_HAPTICS,
        SETTINGS_MOTION,
        SETTINGS_ABOUT,
        ABOUT_CLOSE,
        ABOUT_BACK,
    )
}
