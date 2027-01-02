package com.emanuel5014.trainable.webserver

import android.content.Context
import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.emanuel5014.trainable.BuildConfig
import com.emanuel5014.trainable.data.model.AppStyle
import com.emanuel5014.trainable.data.repository.UserPreferencesRepository
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.redesign.peek
import com.emanuel5014.trainable.ui.redesign.redesignColors
import com.emanuel5014.trainable.ui.theme.getAppColorScheme
import com.emanuel5014.trainable.util.AppLocaleManager
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import javax.inject.Singleton

/** Paired browsers in a private SharedPreferences file (token hashes only). */
class SharedPrefsWebBrowserStore(context: Context) : WebBrowserStore {
    private val prefs = context.getSharedPreferences("web_dashboard", Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true }
    private val serializer = ListSerializer(WebBrowser.serializer())

    override fun load(): List<WebBrowser> =
        prefs.getString(KEY, null)?.let { runCatching { json.decodeFromString(serializer, it) }.getOrNull() } ?: emptyList()

    override fun save(browsers: List<WebBrowser>) {
        prefs.edit().putString(KEY, json.encodeToString(serializer, browsers)).apply()
    }

    private companion object {
        const val KEY = "browsers"
    }
}

@Module
@InstallIn(SingletonComponent::class)
object WebAccessModule {
    @Provides
    @Singleton
    fun provideWebAccess(@ApplicationContext context: Context): WebAccess = WebAccess(SharedPrefsWebBrowserStore(context))

    /** Saves whole routines for the web editor (one transaction, only over the routine it read). */
    @Provides
    @Singleton
    fun provideRoutineEditor(
        workoutRepository: com.emanuel5014.trainable.data.repository.WorkoutRepository,
        preferences: UserPreferencesRepository,
        transactions: com.emanuel5014.trainable.data.repository.TransactionRunner
    ): com.emanuel5014.trainable.data.repository.RoutineEditor =
        com.emanuel5014.trainable.data.repository.RoutineEditor(workoutRepository, preferences, transactions)

    /** Saves whole past workouts for the web editor (one transaction, only over the workout it read). */
    @Provides
    @Singleton
    fun provideWorkoutEditor(
        workoutRepository: com.emanuel5014.trainable.data.repository.WorkoutRepository,
        journalRepository: com.emanuel5014.trainable.data.repository.JournalRepository,
        transactions: com.emanuel5014.trainable.data.repository.TransactionRunner
    ): com.emanuel5014.trainable.data.repository.WorkoutEditor =
        com.emanuel5014.trainable.data.repository.WorkoutEditor(workoutRepository, journalRepository, transactions)
}

/** Reads the page's files from `assets/web/`; `fonts/app.woff2` is the app font the HTML report uses too. */
class AndroidWebAssets(private val context: Context) : WebAssets {
    private val font by lazy { runCatching { runBlocking { Res.readBytes("files/report_font.woff2") } }.getOrNull() }

    override fun read(path: String): ByteArray? {
        if (path == "fonts/app.woff2") return font
        return runCatching { context.assets.open("web/$path").use { it.readBytes() } }.getOrNull()
    }
}

object AndroidWebInfo {
    /** The app's colours, computed from its theme settings like the app does (wallpaper colours included). */
    suspend fun theme(context: Context, prefs: UserPreferencesRepository): WebTheme {
        val settings = prefs.themeSettings.first()
        val mode = when (prefs.themeMode.first()) {
            1 -> "light"
            2 -> "dark"
            else -> "auto"
        }
        val light = getAppColorScheme(context, settings, false)
        val dark = getAppColorScheme(context, settings, true)
        val ritmo = settings.appStyle == AppStyle.Ritmo
        return WebTheme(
            mode = mode,
            light = roles(light),
            dark = roles(dark),
            style = if (ritmo) "ritmo" else "material",
            mono = ritmo && settings.ritmoSource.accent == null,
            lightLook = look(redesignColors(settings, light, dark = false)),
            darkLook = look(redesignColors(settings, dark, dark = true))
        )
    }

    /** The colours of the app's redesign, named as the page's CSS variables. */
    fun look(colors: RedesignColors): Map<String, String> = mapOf(
        "page" to colors.page,
        "on" to colors.on,
        "on-variant" to colors.onVariant,
        "accent" to colors.accent,
        "gradient-start" to colors.gradientStart,
        "gradient-end" to colors.gradientEnd,
        "on-gradient" to colors.onGradientStart,
        "action" to colors.action,
        "on-action" to colors.onAction,
        "tile" to colors.tile,
        "on-tile" to colors.onTile,
        "done" to colors.done,
        "on-done" to colors.onDone,
        "card" to colors.cardMid,
        "veil" to colors.cardVeil,
        "track" to colors.track,
        "separator" to colors.separator,
        "row" to colors.rowBackground,
        "peek" to colors.peek
    ).mapValues { it.value.cssHex() }

    /** `#rrggbb`, with the alpha at the end as CSS wants it when the colour is see-through. */
    private fun Color.cssHex(): String {
        val argb = toArgb()
        val alpha = argb ushr 24
        return hex() + if (alpha == 0xFF) "" else "%02x".format(alpha)
    }

    suspend fun info(prefs: UserPreferencesRepository, locale: AppLocaleManager) = WebAppInfo(
        language = locale.getResolvedLanguage(),
        weightUnit = prefs.weightUnit.first(),
        appVersion = BuildConfig.VERSION_NAME
    )

    private fun Color.hex(): String = "#%06x".format(toArgb() and 0xFFFFFF)

    /** Every role of [scheme], named as CSS variables use them (`surface-container-high`). */
    fun roles(scheme: ColorScheme): Map<String, String> = mapOf(
        "primary" to scheme.primary,
        "on-primary" to scheme.onPrimary,
        "primary-container" to scheme.primaryContainer,
        "on-primary-container" to scheme.onPrimaryContainer,
        "inverse-primary" to scheme.inversePrimary,
        "secondary" to scheme.secondary,
        "on-secondary" to scheme.onSecondary,
        "secondary-container" to scheme.secondaryContainer,
        "on-secondary-container" to scheme.onSecondaryContainer,
        "tertiary" to scheme.tertiary,
        "on-tertiary" to scheme.onTertiary,
        "tertiary-container" to scheme.tertiaryContainer,
        "on-tertiary-container" to scheme.onTertiaryContainer,
        "background" to scheme.background,
        "on-background" to scheme.onBackground,
        "surface" to scheme.surface,
        "on-surface" to scheme.onSurface,
        "surface-variant" to scheme.surfaceVariant,
        "on-surface-variant" to scheme.onSurfaceVariant,
        "surface-tint" to scheme.surfaceTint,
        "inverse-surface" to scheme.inverseSurface,
        "inverse-on-surface" to scheme.inverseOnSurface,
        "error" to scheme.error,
        "on-error" to scheme.onError,
        "error-container" to scheme.errorContainer,
        "on-error-container" to scheme.onErrorContainer,
        "outline" to scheme.outline,
        "outline-variant" to scheme.outlineVariant,
        "scrim" to scheme.scrim,
        "surface-bright" to scheme.surfaceBright,
        "surface-dim" to scheme.surfaceDim,
        "surface-container" to scheme.surfaceContainer,
        "surface-container-high" to scheme.surfaceContainerHigh,
        "surface-container-highest" to scheme.surfaceContainerHighest,
        "surface-container-low" to scheme.surfaceContainerLow,
        "surface-container-lowest" to scheme.surfaceContainerLowest
    ).mapValues { it.value.hex() }
}
