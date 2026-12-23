package com.emanuel5014.trainable.ui

import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.ui.draw.drawBehind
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** The animated logo's length; the colours and the fade-out wait for it, as Android's windowSplashScreenAnimationDuration. */
internal const val SPLASH_LOGO_MILLIS = 700L
internal const val SPLASH_COLOR_MILLIS = 250L
internal const val SPLASH_FADE_MILLIS = 280L
internal const val SPLASH_MAX_STEP_MILLIS = 33L

/** How long the still logo covers the sections while they are drawn for the first time ([SectionWarmUp]). */
internal const val SPLASH_WARM_MILLIS = 250L
/** The same at the first launch of a build: nothing of what the system kept for the last one is of use any more. */
internal const val SPLASH_WARM_NEW_BUILD_MILLIS = 900L
/** The longest the launch screen waits for the GPU's programs of a new build ([IosGpuPrimer]). */
internal const val SPLASH_PRIME_MAX_MILLIS = 8000L
/** With the programs ready, how long the screen's own drawing is given to pick them up before the logo leaves. */
internal const val SPLASH_PRIME_PICK_UP_MILLIS = 150L
private const val WARMED_BUILD_KEY = "splash.warmed_build"

private const val ICON_VIEWPORT = 10000f
private const val LOGO_OFFSET = 2531f
private val splashLightBackground = Color(0xFFFBF8FF)
private val splashDarkBackground = Color(0xFF0E0E11)
private val splashLogoColor = Color(0xFF3A59D1)

internal data class SplashPart(val scale: Float, val rotation: Float, val alpha: Float)
internal data class SplashFade(val alpha: Float, val scale: Float)

private fun progress(millis: Long, duration: Long) = (millis.toFloat() / duration).coerceIn(0f, 1f)

/** Android's OvershootInterpolator with its default tension. */
private fun overshoot(t: Float): Float {
    val x = t - 1f
    return x * x * (3f * x + 2f) + 1f
}

private fun part(millis: Long, scaleMillis: Long, rotationMillis: Long, fromRotation: Float, alphaMillis: Long) = SplashPart(
    scale = 0.2f + 0.8f * overshoot(progress(millis, scaleMillis)),
    rotation = fromRotation * (1f - FastOutSlowInEasing.transform(progress(millis, rotationMillis))),
    alpha = progress(millis, alphaMillis)
)

/** The logo's two pieces, as ic_splash_logo_animated: they pop in from small, spinning in opposite directions. */
internal fun splashPartA(millis: Long) = part(millis, 520, 560, -35f, 220)
internal fun splashPartB(millis: Long) = part(millis, 640, 660, 35f, 260)

/** MainActivity's fadeOut: AccelerateInterpolator on alpha and scale. */
internal fun splashFadeOut(millis: Long): SplashFade {
    val t = progress(millis, SPLASH_FADE_MILLIS)
    val eased = t * t
    return SplashFade(alpha = 1f - eased, scale = 1f + 0.08f * eased)
}

internal fun splashFrameStep(frameMillis: Long) = frameMillis.coerceIn(0L, SPLASH_MAX_STEP_MILLIS)

/** ValueAnimator's default AccelerateDecelerateInterpolator. */
private fun colorFraction(millis: Long) = ((cos((progress(millis, SPLASH_COLOR_MILLIS) + 1f) * PI) / 2f) + 0.5f).toFloat()

/** The pieces of ic_splash_logo, in its 10000-unit viewport. */
internal object SplashLogo {
    val partA: Path by lazy { PathParser().parsePathString(PART_A).toPath() }
    val partB: Path by lazy { PathParser().parsePathString(PART_B).toPath() }
    private const val PART_A = "M1094,596.1c-73.5,4.5 -135.9,19.8 -200.8,49.3 -68.1,30.9 -135.9,82 -184.8,139.1 -68.5,80.2 -112.2,177.6 -125,278.5 -4.1,32.7 -5.4,82.7 -2.7,106 2.3,19.6 4.3,35.5 5.2,41.5 12.6,80.3 34.4,145.7 67.3,202.1 62.3,106.9 161,177.7 303.3,217.7 31,8.8 66.5,16.5 99.5,21.7 10.7,1.7 22.2,3.5 25.5,4 7.2,1.2 43.4,5.4 59.5,6.9 6.3,0.6 16,1.6 21.5,2.1 30.5,3.1 77.6,4.9 152.5,5.9 60.6,0.8 65,1 73.5,3 13.7,3.2 21,5.9 32.5,11.7 24.6,12.5 44.6,32.9 57.4,58.3 10.3,20.4 16.2,50.1 13.7,69.3 -2.8,21.4 -5.6,31.8 -12.7,46.4 -5.8,12 -12.6,21.6 -25.9,36.9 -6,7 -12.3,14.3 -14,16.4 -1.6,2 -9.7,11.7 -18,21.5 -19.6,23.4 -60.2,73.1 -69.5,85.1 -1.4,1.8 -5.3,6.8 -8.7,11.1 -23.5,30 -32.8,42.1 -55.3,71.9 -144.2,191.4 -267.4,389 -371.4,596 -37,73.4 -58.5,119.6 -92.3,197.5 -9.6,22.1 -33.6,80.5 -41.5,101 -36,93.2 -57.4,154.9 -86.8,250.1 -8.7,28.1 -16.4,55.4 -34.4,122.4 -7.5,27.7 -25.3,103.3 -32.1,136.5 -7.2,35.1 -14.2,70.6 -16.5,84 -9.4,54.5 -14.7,87.1 -17,105 -0.5,3.6 -1.6,11.7 -2.5,18 -0.9,6.3 -2,14.6 -2.5,18.5 -0.5,3.8 -1.5,12.6 -2.4,19.5 -0.9,6.9 -1.8,14.5 -2.1,17 -0.3,2.5 -0.9,8.1 -1.5,12.5 -0.5,4.4 -1.4,12.7 -2,18.5 -0.5,5.8 -1.7,16.5 -2.5,23.8 -1.8,15.7 -2,40.3 -0.5,55.2 4.1,40.5 7.4,60.5 14.5,89 22.1,88.1 68.8,171.3 131.5,234.1 65.9,66 154.1,112.5 248,130.8 25.1,4.9 30.7,5.7 65,9.1 13.9,1.4 76.9,0.8 94,-0.8 27,-2.7 58.9,-8.2 83.5,-14.3 82.4,-20.6 150.6,-54.2 216,-106.3 20.6,-16.4 59.1,-54.9 75.4,-75.6 43.1,-54.1 74.4,-117.7 90.4,-183 4.5,-18.5 9,-41.6 10.2,-52 0.3,-3 1,-8.4 1.5,-12 0.5,-3.6 1.4,-11.5 2,-17.5 1.3,-13 3.6,-33 5,-43.5 0.5,-4.1 1.6,-13.1 2.5,-20 0.8,-6.9 2,-15.2 2.5,-18.5 0.5,-3.3 1.7,-11 2.5,-17 0.8,-6.1 1.9,-13.7 2.5,-17 0.5,-3.3 2.1,-13.2 3.5,-22 3,-18.5 4.3,-26.2 5.6,-32.5 0.5,-2.5 1.3,-7.4 1.9,-11 1.7,-12 13.7,-75.4 19.6,-103.5 22.4,-107.4 58.6,-220.7 114.9,-360 47.9,-118.6 75.1,-177.4 119.8,-259.5 12.8,-23.6 40.4,-71.6 51.7,-90 65.5,-106.7 123.8,-191 220.2,-318.5 22,-29.1 81.5,-105.7 116.9,-150.5 6.8,-8.5 13.9,-17.6 15.8,-20.1 18.5,-23.8 66.5,-83.9 74.7,-93.5 41.5,-48.5 107.2,-116.9 159.4,-165.9 4.7,-4.4 13.5,-12.8 19.5,-18.5 10.2,-9.8 24.4,-22.9 62.1,-57.1 13.7,-12.5 34.6,-30.9 71.5,-62.9 21.8,-19.1 51.7,-44.4 78.4,-66.5 13.2,-10.9 26.5,-22 29.5,-24.5 11.5,-9.7 39.4,-32.3 61.5,-50 12.7,-10.1 27.3,-22.1 32.5,-26.5 15.4,-13.2 32.4,-26 50.5,-38 96.2,-63.8 210.8,-100.1 364.5,-115.4 46,-4.6 81.7,-6.9 119,-7.7 12.9,-0.2 27.8,-0.9 33.1,-1.4 5.3,-0.5 54.8,-1.2 110,-1.5 55.2,-0.4 110.4,-1 122.7,-1.6 12.3,-0.5 30,-0.9 39.3,-0.9 9.4,-0 20,-0.4 23.7,-1 3.7,-0.5 14.8,-1.1 24.7,-1.4 9.9,-0.3 26.6,-1.2 37,-2 10.5,-0.9 21.9,-1.8 25.5,-2.1 9.5,-0.7 14.6,-1.3 34,-3.5 126.3,-14.7 219.1,-46.8 292.9,-101.3 34.4,-25.4 63.6,-55.8 92.3,-96.2 23,-32.4 46.7,-81 63.7,-130.9 11.6,-33.9 23.8,-82.7 29.2,-116.6 0.6,-4.1 1.5,-9.5 2,-12 0.9,-5 5.5,-36.2 7,-48.5 1.7,-13.1 2.2,-41.1 1,-53.5 -3.3,-33.4 -3.3,-33.7 -5.7,-49 -7,-44.5 -20.3,-89.5 -39.3,-132.2 -19,-42.9 -45.4,-85.2 -78.2,-125.3 -18.4,-22.4 -50.1,-53.4 -76.4,-74.6 -62.9,-50.7 -135.5,-86.4 -212.5,-104.5 -12.7,-3 -19.6,-4.3 -44,-8.4 -9.7,-1.6 -33,-3.9 -51,-5 -21.2,-1.2 -2736,-1.1 -2757,0.1z"
    private const val PART_B = "M3619,1887.1c-68.4,1.2 -97.3,1.9 -114.5,2.9 -9.3,0.6 -37.7,1.2 -63,1.4 -56.5,0.5 -79.3,2.4 -120,10.2 -104.9,20.1 -216.8,68.9 -339,147.6 -23.7,15.2 -28.6,18.6 -65.5,44.7 -28.8,20.3 -77.5,58.1 -109,84.5 -16.3,13.7 -51.6,44.1 -61,52.7 -51.9,47.2 -60.9,55.8 -108.5,103.4 -162.2,162 -326.1,368.4 -456,574 -5.9,9.3 -12.3,19.4 -14.2,22.4 -14.8,22.8 -66,109 -85.5,144.1 -93.8,168.6 -157.8,312.7 -208.3,469 -13.4,41.5 -28.3,97.9 -38.1,144.5 -3.1,14.8 -10.2,54.6 -11.4,64 -0.5,3.8 -1.6,12.2 -2.5,18.5 -1.9,13.1 -3.1,24.8 -4.5,43.5 -0.5,7.1 -1.4,18.4 -2,25 -0.5,6.6 -0.8,26.2 -0.6,43.5 0.4,41.4 2,58.3 9.6,103 1.5,8.7 7.5,32.5 11,43.5 7.9,24.8 24,60.1 34.4,75.5 2.4,3.6 6.5,10.1 9.1,14.5 11.2,18.7 25.2,38.8 39.8,57 8.2,10.1 46,48.7 55.2,56.2 2.8,2.3 7.9,6.5 11.5,9.5 14.2,11.8 39.5,29.2 60.5,41.5 59,34.7 132.3,58.2 198,63.6 29.4,2.4 79.5,1.1 103,-2.6 29.8,-4.8 62.5,-11 62.5,-11.9 0,-0.5 0.4,-0.7 0.9,-0.4 1.1,0.7 15.6,-3.2 33.4,-9 56.9,-18.5 107.9,-50 152.1,-93.8 45.6,-45.4 77.8,-91.7 113.1,-163.1 30.1,-61 56.4,-129.5 90.3,-236 46,-144.1 45.7,-143.4 56.5,-159.5 10.1,-15.1 21.4,-26 33.6,-32.4 18.5,-9.7 42.2,-8.9 66.2,2.2 27.3,12.6 62.4,41.7 97.5,80.8 8.5,9.5 14.8,16.8 33,38.3 12.5,14.9 57.5,73.8 77.9,102.1 19.5,27.1 50,70 79,111 20.3,28.8 39.1,55 47.5,66.5 3.7,4.9 12.9,17.5 20.5,28 7.7,10.4 15.1,20.6 16.7,22.5 1.5,1.9 8.2,10.7 15,19.5 21.5,28.2 42.4,53.9 68.3,83.6 15,17.4 58,59.6 72.3,71 23.2,18.6 43.8,31.4 62.6,38.9 4.3,1.7 15.5,5.1 25,7.6 9.4,2.4 23.2,6.2 30.6,8.4 30.3,9.1 72.5,18.9 99,23 3,0.4 10.8,1.8 17.2,2.9 6.4,1.2 13.5,2.1 15.9,2.1 2.3,-0 5.8,0.4 7.8,0.9 4.6,1.2 20.3,3.1 30.1,3.7 4.1,0.2 10.4,0.9 14,1.4 10.8,1.6 35.6,2.4 74.5,2.4 44.8,-0 80.5,-2.1 102.5,-5.9 5.2,-0.9 13.1,-2 17.5,-2.5 10.6,-1.1 47.2,-8.9 65.8,-14 61.4,-16.9 112.1,-41.3 154.6,-74.4 5.8,-4.4 17.2,-14.6 25.4,-22.6 29.4,-28.5 48.8,-55.1 65.2,-89.4 7,-14.6 8.2,-17.6 14.6,-35.1 9.1,-24.8 16,-57 18.9,-87.5 0.6,-5.8 1.3,-11.3 1.6,-12.2 0.3,-1 0.5,-11.8 0.5,-24 0.1,-19.6 -0.2,-24.2 -2.6,-38.3 -11.5,-68.9 -44.6,-143.2 -111.9,-251 -36.5,-58.5 -104.1,-152.2 -169.1,-234.5 -14.9,-18.8 -37.4,-47.2 -41.3,-52 -21.4,-26.4 -74,-92.1 -83.1,-103.9 -30.4,-39.1 -46.3,-69.8 -52.2,-101.1 -1.8,-9.3 -1.5,-31.8 0.5,-41.1 4.6,-21.6 17.5,-42.7 38.8,-64.1 22.9,-22.8 52,-43.9 115.3,-83.2 56.4,-35.2 79.9,-50.6 112.4,-73.8 10.8,-7.8 34.5,-26.2 43.1,-33.6 4.1,-3.6 10.7,-9.2 14.5,-12.5 11.3,-9.7 44.2,-43.3 54.6,-55.7 48.7,-58.2 79.3,-119.2 95.8,-190.5 8.7,-37.7 12.2,-67.4 13.6,-115.5 0.2,-8 1,-20.1 1.7,-27 2.4,-23.1 1.6,-91.6 -1.2,-110.5 -0.5,-3.3 -1.6,-11.2 -2.5,-17.5 -8.8,-61 -27,-118.1 -56,-175.5 -27.9,-55.2 -60.6,-101 -102.7,-143.7 -21.8,-22.2 -33.2,-32.7 -48.7,-45.2 -42.3,-34 -87.6,-61.4 -130.6,-79.1 -7.7,-3.1 -18.9,-8 -25,-10.7 -28.3,-12.8 -68,-23.3 -111.5,-29.4 -19.6,-2.7 -25.5,-3.4 -37,-4.4 -6.3,-0.6 -12,-1.2 -12.7,-1.5 -0.7,-0.2 -7,-0.7 -14,-1 -7,-0.4 -16.1,-1.1 -20.1,-1.6 -4,-0.5 -12.3,-0.9 -18.4,-0.9 -6,-0 -17.4,-0.5 -25.2,-1 -17.3,-1.3 -82.2,-1.7 -132.6,-0.9z"
}

/** Whether the safe startup is over, so that the theme can be read: nothing reads the settings before it. */
internal object IosSplashGate {
    var startupFinished by mutableStateOf(false)
    var startupFailed by mutableStateOf(false)
}

private class SplashColors(val background: Color, val logo: Color)

private suspend fun loadThemeColors(systemDark: Boolean): SplashColors {
    val prefs = IosAppGraph.preferences
    val dark = when (prefs.themeMode.first()) { 1 -> false; 2 -> true; else -> systemDark }
    val scheme = com.emanuel5014.trainable.ui.theme.AppColorSchemes.scheme(prefs.themeSettings.first(), dark)
    return SplashColors(scheme.surface, scheme.primary)
}

/**
 * The launch animation of Android's splash screen. The system Launch Screen before it cannot animate, so it shows only
 * the same background: the logo plays, takes the theme's colours once the app is ready, and the whole overlay fades out
 * over it. Android runs its logo on a thread of its own; here everything shares the main thread, so the app is built only
 * when the logo has finished moving, or building it would make the logo stutter.
 */
@Composable
internal fun IosSplash(content: @Composable () -> Unit) {
    var visible by remember { mutableStateOf(true) }
    var appStarted by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxSize()) {
        if (appStarted) Box(with(IosGpuPrimer) { Modifier.fillMaxSize().recordedForGpuPrimer() }) { content() }
        if (visible) IosSplashOverlay(onLogoPlayed = { appStarted = true }, onFinished = { visible = false })
    }
}

@Composable
private fun IosSplashOverlay(onLogoPlayed: () -> Unit, onFinished: () -> Unit) {
    val systemDark = isSystemInDarkTheme()
    val startBackground = if (systemDark) splashDarkBackground else splashLightBackground
    var logoMillis by remember { mutableLongStateOf(0L) }
    var colorMillis by remember { mutableLongStateOf(0L) }
    var fadeMillis by remember { mutableLongStateOf(0L) }
    var colors by remember { mutableStateOf<SplashColors?>(null) }
    var priming by remember { mutableStateOf(false) }

    // A slow frame (the app is starting underneath) slows the animation a little instead of skipping part of it
    suspend fun animate(duration: Long, onProgress: (Long) -> Unit) {
        var previous = withFrameMillis { it }
        var elapsed = 0L
        while (elapsed < duration) {
            val now = withFrameMillis { it }
            elapsed += splashFrameStep(now - previous)
            previous = now
            onProgress(elapsed)
        }
    }

    LaunchedEffect(Unit) {
        animate(SPLASH_LOGO_MILLIS) { logoMillis = it }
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
        if (!IosSplashGate.startupFailed) colors = runCatching { loadThemeColors(systemDark) }.getOrNull()
        if (colors != null) animate(SPLASH_COLOR_MILLIS) { colorMillis = it }
        animate(SPLASH_FADE_MILLIS) { fadeMillis = it }
        onFinished()
    }

    val fraction = colorFraction(colorMillis)
    val fade = splashFadeOut(fadeMillis)
    val background = colors?.let { lerp(startBackground, it.background, fraction) } ?: startBackground
    val logo = colors?.let { lerp(splashLogoColor, it.logo, fraction) } ?: splashLogoColor
    Box(
        Modifier.fillMaxSize()
            .graphicsLayer { alpha = fade.alpha; scaleX = fade.scale; scaleY = fade.scale }
            // In two pieces: one rectangle as large as the screen is taken as "clear everything", and what the app
            // drew underneath would be thrown away before reaching the GPU, which is the work to get done here
            .drawBehind {
                if (IosFrameProbe.legacyDrawing) return@drawBehind drawRect(background)
                val middle = (size.height / 2f).roundToInt().toFloat()
                drawRect(background, size = Size(size.width, middle + 2f))
                drawRect(background, topLeft = Offset(0f, middle), size = Size(size.width, size.height - middle))
            }
            // The app underneath is not to be touched while the logo plays
            .pointerInput(Unit) { awaitPointerEventScope { while (true) awaitPointerEvent().changes.forEach { it.consume() } } },
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.size(288.dp)) {
            drawPiece(SplashLogo.partA, splashPartA(logoMillis), logo)
            drawPiece(SplashLogo.partB, splashPartB(logoMillis), logo)
        }
    }
    if (priming) SplashLayerPrime(startBackground)
}

/**
 * Sheets, dialogs and menus are drawn on a surface of their own, made at the first one with its own GPU programs: here it
 * is made behind the launch screen, with a little of what they are made of. Its strip is painted over in the launch
 * screen's own colour, at the bottom, away from the logo, so nothing of it is seen.
 */
@Composable
private fun SplashLayerPrime(cover: Color) {
    Popup(alignment = Alignment.BottomCenter, properties = PopupProperties(focusable = false)) {
        Row(
            Modifier.fillMaxWidth().height(96.dp).clearAndSetSemantics { }
                .drawWithContent { drawContent(); drawRect(cover) },
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(shape = RoundedCornerShape(28.dp), shadowElevation = 6.dp, border = BorderStroke(1.dp, splashLogoColor)) {
                Column(Modifier.padding(8.dp)) {
                    Text("Aa 0123", fontWeight = FontWeight.Bold, fontSize = 22.sp)
                    Text("Aa 0123", fontWeight = FontWeight.Medium, fontSize = 14.sp, color = splashLogoColor)
                }
            }
            Box(Modifier.size(48.dp).clip(CircleShape).background(Brush.verticalGradient(listOf(splashLogoColor, cover))))
            Box(Modifier.size(48.dp).background(Color.Black.copy(alpha = 0.32f), RoundedCornerShape(12.dp)))
            Box(Modifier.size(48.dp).graphicsLayer { alpha = 0.5f }.background(splashLogoColor, RoundedCornerShape(12.dp)))
            Canvas(Modifier.size(48.dp)) { drawPiece(SplashLogo.partA, SplashPart(1f, 0f, 1f), splashLogoColor) }
        }
    }
}

private fun DrawScope.drawPiece(path: Path, part: SplashPart, color: Color) {
    val unit = size.width / ICON_VIEWPORT
    withTransform({
        scale(part.scale, part.scale, center)
        rotate(part.rotation, center)
        scale(unit, unit, Offset.Zero)
        translate(LOGO_OFFSET, LOGO_OFFSET)
    }) {
        drawPath(path, color, alpha = part.alpha)
    }
}
