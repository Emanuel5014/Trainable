package com.emanuel5014.trainable.data.model

/**
 * The look Trainable was designed with, which whoever never chose anything gets: Ritmo in black and white, dark, on a
 * plain page, with the floating bar and the plain frost of the design (Liquid Glass is an extra). Material 3 starts from
 * the same greys, in the Tonal Spot scheme.
 */
object OriginalLook {
    val theme = ThemeSettings(
        source = ThemeSource.Preset, palette = ThemeSettings.MONOCHROME_PALETTE, appStyle = AppStyle.Ritmo, ritmoPalette = RitmoPalette.Monochrome
    )

    /** 0 the system's, 1 light, 2 dark. */
    const val MODE = 2
    val navBar = NavBarStyle.Floating

    /** Whether the app looks as designed; [workoutGlow] is 0 when it is off. Material's colours do not count: they do not show in Ritmo. */
    fun isInUse(theme: ThemeSettings, mode: Int, background: ScreenBackground, navBar: NavBarStyle, glass: GlassSettings, workoutGlow: Float): Boolean =
        theme.appStyle == this.theme.appStyle && theme.ritmoPalette == this.theme.ritmoPalette && mode == MODE &&
            background.style == ScreenBackgroundStyle.Default && navBar == this.navBar && !glass.enabled && glass.frost && workoutGlow == WorkoutGlow.DEFAULT_INTENSITY
}
