package com.emanuel5014.trainable.ui.splash

import android.app.Activity
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.annotation.StyleRes
import com.emanuel5014.trainable.R
import com.emanuel5014.trainable.data.model.AppStyle
import com.emanuel5014.trainable.data.model.OriginalLook
import com.emanuel5014.trainable.data.model.RitmoPalette
import com.emanuel5014.trainable.data.model.ThemeSettings
import com.emanuel5014.trainable.data.repository.UserPreferencesRepository
import com.emanuel5014.trainable.data.repository.dataStore
import com.emanuel5014.trainable.ui.theme.getAppColorScheme
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/** What the launch screen has to know of the settings: its colours, and whether a page with the logo comes after it or the setup. */
class SplashStart(val look: SplashLook, val landing: Boolean)

/**
 * The colours the app resolves to with the saved settings, for the launch screen: read ahead of the first frame, since the
 * system draws it before any of the app runs.
 */
suspend fun loadSplashStart(context: Context): SplashStart {
    val prefs = context.dataStore.data.first()
    val isDark = when (prefs[UserPreferencesRepository.THEME_MODE] ?: OriginalLook.MODE) {
        1 -> false
        2 -> true
        else -> (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
    }
    val theme = UserPreferencesRepository.themeSettings(prefs)
    return SplashStart(
        splashLook(theme, getAppColorScheme(context, theme, isDark), isDark),
        landing = prefs[UserPreferencesRepository.HAS_COMPLETED_ONBOARDING] ?: false
    )
}

/**
 * Tells the system which colours to draw the launch screen with from the next time on, now and at every change of theme.
 * It can only pick among the styles of the app: with colours of the user's own it plays in black and white (or in the
 * wallpaper's), and takes the right ones as the logo flies.
 */
@RequiresApi(Build.VERSION_CODES.S)
suspend fun keepSplashTheme(activity: Activity) {
    activity.applicationContext.dataStore.data
        .map { splashTheme(UserPreferencesRepository.themeSettings(it), it[UserPreferencesRepository.THEME_MODE] ?: OriginalLook.MODE) }
        .distinctUntilChanged()
        .collect { activity.splashScreen.setSplashScreenTheme(it) }
}

/** The launch screen's style for [theme]: [mode] 1 is always light, 2 always dark, anything else follows the system. */
@StyleRes
internal fun splashTheme(theme: ThemeSettings, mode: Int): Int {
    fun pick(system: Int, light: Int, dark: Int) = when (mode) { 1 -> light; 2 -> dark; else -> system }
    if (theme.appStyle == AppStyle.Material)
        return pick(R.style.Theme_App_Starting_Material, R.style.Theme_App_Starting_Material_Light, R.style.Theme_App_Starting_Material_Dark)
    return when (theme.ritmoPalette) {
        RitmoPalette.Monochrome, RitmoPalette.Custom ->
            pick(R.style.Theme_App_Starting, R.style.Theme_App_Starting_Light, R.style.Theme_App_Starting_Dark)
        RitmoPalette.Ocean -> pick(R.style.Theme_App_Starting_Ocean, R.style.Theme_App_Starting_Ocean_Light, R.style.Theme_App_Starting_Ocean_Dark)
        RitmoPalette.Neon -> pick(R.style.Theme_App_Starting_Neon, R.style.Theme_App_Starting_Neon_Light, R.style.Theme_App_Starting_Neon_Dark)
        RitmoPalette.Sunset -> pick(R.style.Theme_App_Starting_Sunset, R.style.Theme_App_Starting_Sunset_Light, R.style.Theme_App_Starting_Sunset_Dark)
        RitmoPalette.Lime -> pick(R.style.Theme_App_Starting_Lime, R.style.Theme_App_Starting_Lime_Light, R.style.Theme_App_Starting_Lime_Dark)
        RitmoPalette.Coral -> pick(R.style.Theme_App_Starting_Coral, R.style.Theme_App_Starting_Coral_Light, R.style.Theme_App_Starting_Coral_Dark)
        RitmoPalette.Mint -> pick(R.style.Theme_App_Starting_Mint, R.style.Theme_App_Starting_Mint_Light, R.style.Theme_App_Starting_Mint_Dark)
    }
}
