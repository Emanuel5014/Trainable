package com.emanuel5014.trainable.ui

import com.emanuel5014.trainable.ui.screens.settings.LanguageSettingRow
import androidx.compose.runtime.Composable
import com.emanuel5014.trainable.ui.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.emanuel5014.trainable.platform.IosAppLocale
import com.emanuel5014.trainable.sharedui.resources.language
import kotlinx.coroutines.launch

private const val LOADING = "\u0000loading"

/**
 * Rebuilds the app in the chosen language. Android restarts its activity for this; here the whole tree is keyed on
 * the language, so every screen, model and string is created again (navigation starts over at the dashboard).
 * Until the preference has loaded, the language applied last time is kept (it survives relaunches).
 */
@Composable
internal fun IosLanguageRoot(content: @Composable () -> Unit) {
    val preference by IosAppGraph.preferences.userLanguage.collectAsState(initial = LOADING)
    val language = remember(preference) {
        if (preference != LOADING) IosAppLocale.apply(preference)
        IosAppLocale.language()
    }
    key(language) { content() }
}

/** The Settings row; the change applies at once, where Android restarts. */
@Composable
internal fun IosLanguageSetting() {
    val preferences = IosAppGraph.preferences
    val scope = rememberCoroutineScope()
    val current by preferences.userLanguage.collectAsState(initial = null)
    LanguageSettingRow(current) { code -> scope.launch { preferences.setUserLanguage(code) } }
}
