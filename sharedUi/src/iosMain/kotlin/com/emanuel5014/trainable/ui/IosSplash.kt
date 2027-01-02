package com.emanuel5014.trainable.ui

import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.toArgb
import com.emanuel5014.trainable.data.model.OriginalLook
import com.emanuel5014.trainable.data.model.ThemeSettings
import com.emanuel5014.trainable.ui.screens.onboarding.rememberReduceMotion
import com.emanuel5014.trainable.ui.splash.SplashLanding
import com.emanuel5014.trainable.ui.splash.SplashLook
import com.emanuel5014.trainable.ui.splash.SplashTrail
import com.emanuel5014.trainable.ui.splash.drawSplashLogo
import com.emanuel5014.trainable.ui.splash.lerp
import com.emanuel5014.trainable.ui.splash.splashLook
import com.emanuel5014.trainable.ui.theme.AppColorSchemes
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.emanuel5014.trainable.ui.redesign.SectionWarmUp
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeSource
import platform.Foundation.NSBundle
import platform.Foundation.NSUserDefaults
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

internal const val SPLASH_COLOR_MILLIS = 250L
internal const val SPLASH_FADE_MILLIS = 280L
/** The system's launch screen knows nothing of the settings: from its colour to the page of the style in use. */
private const val SPLASH_PAGE_MILLIS = 160L
/** How long the logo waits for the one of the page it lands on. */
private const val SPLASH_PLACE_MILLIS = 400L

/** How long the still logo covers the sections while they are drawn for the first time ([SectionWarmUp]). */
internal const val SPLASH_WARM_MILLIS = 250L
/** The same at the first launch of a build: nothing of what the system kept for the last one is of use any more. */
internal const val SPLASH_WARM_NEW_BUILD_MILLIS = 900L
/** The longest the launch screen waits for the GPU's programs of a new build ([IosGpuPrimer]). */
internal const val SPLASH_PRIME_MAX_MILLIS = 8000L
/** With the programs ready, how long the screen's own drawing is given to pick them up before the logo leaves. */
internal const val SPLASH_PRIME_PICK_UP_MILLIS = 150L
private const val WARMED_BUILD_KEY = "splash.warmed_build"

private const val LOOK_KEY = "splash.look."
/** LaunchBackground in the asset catalogue: black also on a phone in the light, since the app is dark until told otherwise. */
private val launchBackground = Color.Black

internal data class SplashFade(val alpha: Float, val scale: Float)

private fun progress(millis: Long, duration: Long) = (millis.toFloat() / duration).coerceIn(0f, 1f)

/** The way out where there is no logo to land on, as on Android: AccelerateInterpolator on alpha and scale. */
internal fun splashFadeOut(millis: Long): SplashFade {
    val t = progress(millis, SPLASH_FADE_MILLIS)
    val eased = t * t
    return SplashFade(alpha = 1f - eased, scale = 1f + 0.08f * eased)
}

/** ValueAnimator's default AccelerateDecelerateInterpolator. */
private fun colorFraction(millis: Long) = ((cos((progress(millis, SPLASH_COLOR_MILLIS) + 1f) * PI) / 2f) + 0.5f).toFloat()

/** Whether the safe startup is over, so that the theme can be read: nothing reads the settings before it. */
internal object IosSplashGate {
    var startupFinished by mutableStateOf(false)
    var startupFailed by mutableStateOf(false)
}

/** The look the app has with [theme] on a phone in the light or in the dark. */
private fun lookOf(theme: ThemeSettings, mode: Int, systemDark: Boolean): SplashLook {
    val dark = when (mode) { 1 -> false; 2 -> true; else -> systemDark }
    return splashLook(theme, AppColorSchemes.scheme(theme, dark), dark)
}

internal fun SplashLook.encoded(): String = listOf(page, start, end, ink).joinToString(",") { it.toArgb().toString() } + if (dark) ",1" else ",0"

internal fun decodeSplashLook(text: String?): SplashLook? {
    val parts = text?.split(",")?.map { it.toIntOrNull() ?: return null } ?: return null
    if (parts.size != 5) return null
    return SplashLook(Color(parts[0]), Color(parts[1]), Color(parts[2]), Color(parts[3]), parts[4] == 1)
}

/**
 * The settings cannot be read before the safe startup is over, and the logo is on screen long before: its colours are
 * the ones of the last time, kept apart; at the first launch, those of the app as it comes.
 */
private fun rememberedLook(systemDark: Boolean): SplashLook =
    decodeSplashLook(NSUserDefaults.standardUserDefaults.stringForKey(LOOK_KEY + systemDark)) ?: lookOf(OriginalLook.theme, OriginalLook.MODE, systemDark)

/** Keeps the colours for the next launch, now and every time they change. */
private suspend fun keepLooks() {
    val prefs = IosAppGraph.preferences
    combine(prefs.themeSettings, prefs.themeMode) { theme, mode -> theme to (mode ?: 0) }.distinctUntilChanged().collect { (theme, mode) ->
        for (systemDark in listOf(false, true)) {
            NSUserDefaults.standardUserDefaults.setObject(lookOf(theme, mode, systemDark).encoded(), LOOK_KEY + systemDark)
        }
    }
}

/**
 * The launch animation, the same as Android's. The system Launch Screen before it cannot animate, so it shows only
 * the background: a light runs around the logo and fills it ([SplashTrail]), then, once the app is ready, the logo flies
 * to its place in the page's top bar while the page comes up ([SplashLanding]). Android runs its logo on a thread of its own;
 * here everything shares the main thread, so the app is built only when the logo has finished moving, or building it
 * would make the logo stutter.
 */
@Composable
internal fun IosSplash(content: @Composable () -> Unit) {
    var visible by remember { mutableStateOf(true.also { SplashLanding.covering = it }) }
    var appStarted by remember { mutableStateOf(false) }
    // The page goes on coming up for a moment after the launch screen has gone
    val scope = rememberCoroutineScope()
    Box(Modifier.fillMaxSize()) {
        if (appStarted) Box(with(IosGpuPrimer) { Modifier.fillMaxSize().recordedForGpuPrimer() }) { content() }
        if (visible) IosSplashOverlay(
            scope = scope,
            onLogoPlayed = { appStarted = true },
            onFinished = {
                visible = false
                SplashLanding.covering = false
                if (!IosSplashGate.startupFailed) scope.launch { runCatching { keepLooks() } }
            }
        )
    }
}

@Composable
private fun IosSplashOverlay(scope: CoroutineScope, onLogoPlayed: () -> Unit, onFinished: () -> Unit) {
    val systemDark = isSystemInDarkTheme()
    val reduceMotion = rememberReduceMotion()
    val firstLook = remember { rememberedLook(systemDark) }
    var logoMillis by remember { mutableLongStateOf(0L) }
    var colorMillis by remember { mutableLongStateOf(0L) }
    var fadeMillis by remember { mutableLongStateOf(0L) }
    var look by remember { mutableStateOf<SplashLook?>(null) }
    var place by remember { mutableStateOf<Rect?>(null) }
    var priming by remember { mutableStateOf(false) }

    // A slow frame (the app is starting underneath) slows the animation a little instead of skipping part of it
    suspend fun animate(duration: Long, onProgress: (Long) -> Unit) {
        var previous = withFrameMillis { it }
        var elapsed = 0L
        while (elapsed < duration) {
            val now = withFrameMillis { it }
            elapsed += SplashLanding.step(now - previous)
            previous = now
            onProgress(elapsed)
        }
    }

    LaunchedEffect(Unit) {
        if (reduceMotion) logoMillis = SplashTrail.DURATION
        else animate(SplashTrail.DURATION) { logoMillis = it }
        var recording: Job? = null
        try {
            // Every section is drawn for real under the still logo, so that none of that work is left for the first time
            // each one is opened; the app's first, heavy frames go by here too, not during the colour change
            val warm = !IosFrameProbe.legacyDrawing
            val build = NSBundle.mainBundle.objectForInfoDictionaryKey("CFBundleVersion") as? String ?: ""
            val defaults = NSUserDefaults.standardUserDefaults
            // Nothing of this build is compiled yet (a new build, or the system's store gone): it is done away from the
            // screen's own drawing, from the app's very first frame, and the logo leaves when it is over, however long
            // the device takes
            val cold = warm && (IosFrameProbe.gpuPrime ?: (defaults.stringForKey(WARMED_BUILD_KEY) != build || IosGpuPrimer.storeEmptyAtLaunch))
            SectionWarmUp.active = warm
            if (cold) {
                IosGpuPrimer.start()
                // What changes under the logo is recorded again at every frame, the startup's frames too
                recording = launch { while (true) withFrameMillis { IosGpuPrimer.frame++ } }
            }
            onLogoPlayed()
            snapshotFlow { IosSplashGate.startupFinished || IosSplashGate.startupFailed }.first { it }
            if (warm && !IosSplashGate.startupFailed) {
                val started = TimeSource.Monotonic.markNow()
                if (cold) {
                    priming = true
                    while (true) {
                        withFrameMillis { }
                        val elapsed = started.elapsedNow().inWholeMilliseconds
                        if (elapsed >= SPLASH_PRIME_MAX_MILLIS || (elapsed >= SPLASH_WARM_NEW_BUILD_MILLIS && IosGpuPrimer.settled)) break
                    }
                    recording?.cancel()
                    IosGpuPrimer.stop()
                    val ready = TimeSource.Monotonic.markNow()
                    while (ready.elapsedNow() < SPLASH_PRIME_PICK_UP_MILLIS.milliseconds) withFrameMillis { }
                    defaults.setObject(build, WARMED_BUILD_KEY)
                } else if (runCatching { IosAppGraph.preferences.hasCompletedOnboarding.first() }.getOrNull() == true) {
                    priming = true
                    while (started.elapsedNow() < SPLASH_WARM_MILLIS.milliseconds) withFrameMillis { }
                }
            }
        } finally {
            recording?.cancel()
            IosGpuPrimer.stop()
            SectionWarmUp.active = false
            priming = false
        }
        repeat(2) { withFrameMillis { } }
        // Without the theme (a failed startup, a failed read) the overlay just fades out, as on Android
        if (!IosSplashGate.startupFailed) look = runCatching {
            IosAppGraph.preferences.let { lookOf(it.themeSettings.first(), it.themeMode.first() ?: 0, systemDark) }
        }.getOrNull()
        val pageComes = look != null && !reduceMotion &&
            runCatching { IosAppGraph.preferences.hasCompletedOnboarding.first() }.getOrNull() == true
        place = if (pageComes) SplashLanding.awaitPlace(SPLASH_PLACE_MILLIS) else null
        if (place != null) {
            scope.launch {
                var over = false
                SplashLanding.play { time ->
                    colorMillis = time.toLong()
                    if (!over && time >= SplashLanding.OVER) {
                        over = true
                        onFinished()
                    }
                }
            }
        } else {
            if (look != null) animate(SPLASH_COLOR_MILLIS) { colorMillis = it }
            animate(SPLASH_FADE_MILLIS) { fadeMillis = it }
            onFinished()
        }
    }

    fun lookNow() = look?.let { lerp(firstLook, it, colorFraction(colorMillis)) } ?: firstLook
    Canvas(
        Modifier.fillMaxSize()
            .graphicsLayer { splashFadeOut(fadeMillis).let { alpha = it.alpha; scaleX = it.scale; scaleY = it.scale } }
            // The app underneath is not to be touched while the logo plays
            .pointerInput(Unit) { awaitPointerEventScope { while (true) awaitPointerEvent().changes.forEach { it.consume() } } }
    ) {
        val now = lookNow()
        val to = place
        val page = lerp(launchBackground, now.page, progress(logoMillis, SPLASH_PAGE_MILLIS))
            .copy(alpha = if (to == null) 1f else SplashLanding.cover(SplashLanding.time.takeIf { it < SplashLanding.TOTAL } ?: 0f))
        // In two pieces: one rectangle as large as the screen is taken as "clear everything", and what the app
        // drew underneath would be thrown away before reaching the GPU, which is the work to get done here
        if (IosFrameProbe.legacyDrawing) drawRect(page) else {
            val middle = (size.height / 2f).roundToInt().toFloat()
            // One over the other only while solid: see-through, the line where they meet would show
            drawRect(page, size = Size(size.width, middle + if (page.alpha == 1f) 2f else 0f))
            drawRect(page, topLeft = Offset(0f, middle), size = Size(size.width, size.height - middle))
        }
        val still = SplashLanding.boxAround(center, SplashLanding.BOX.dp.toPx())
        val box = if (to == null || SplashLanding.time >= SplashLanding.TOTAL) still else SplashLanding.flight(still, to, SplashLanding.time)
        drawSplashLogo(now, logoMillis.toFloat(), box.topLeft, box.width)
    }
    if (priming) SplashLayerPrime(firstLook)
}

/**
 * Sheets, dialogs and menus are drawn on a surface of their own, made at the first one with its own GPU programs: here it
 * is made behind the launch screen, with a little of what they are made of. Its strip is painted over in the launch
 * screen's own colour, at the bottom, away from the logo, so nothing of it is seen.
 */
@Composable
private fun SplashLayerPrime(look: SplashLook) {
    val cover = look.page
    Popup(alignment = Alignment.BottomCenter, properties = PopupProperties(focusable = false)) {
        Row(
            Modifier.fillMaxWidth().height(96.dp).clearAndSetSemantics { }
                .drawWithContent { drawContent(); drawRect(cover) },
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(shape = RoundedCornerShape(28.dp), shadowElevation = 6.dp, border = BorderStroke(1.dp, look.start)) {
                Column(Modifier.padding(8.dp)) {
                    Text("Aa 0123", fontWeight = FontWeight.Bold, fontSize = 22.sp)
                    Text("Aa 0123", fontWeight = FontWeight.Medium, fontSize = 14.sp, color = look.start)
                }
            }
            Box(Modifier.size(48.dp).clip(CircleShape).background(Brush.verticalGradient(listOf(look.start, cover))))
            Box(Modifier.size(48.dp).background(Color.Black.copy(alpha = 0.32f), RoundedCornerShape(12.dp)))
            Box(Modifier.size(48.dp).graphicsLayer { alpha = 0.5f }.background(look.start, RoundedCornerShape(12.dp)))
            Canvas(Modifier.size(48.dp)) { drawSplashLogo(look, SplashTrail.DURATION.toFloat(), Offset.Zero, size.width) }
        }
    }
}
