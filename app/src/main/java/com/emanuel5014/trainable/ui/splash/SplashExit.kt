package com.emanuel5014.trainable.ui.splash

import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.content.Context
import android.graphics.drawable.ColorDrawable
import android.os.SystemClock
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import androidx.activity.ComponentActivity
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.AndroidUiDispatcher
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.core.splashscreen.SplashScreen
import androidx.core.splashscreen.SplashScreenViewProvider
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * How the launch screen leaves: when its icon has finished, a logo of ours takes its place (the system's is on a surface
 * that cannot be moved or recoloured), in the colours of the app ([start], null if the settings could not be read), and flies
 * to the top bar of the page ([SplashLanding]). With no logo to land on, it fades out where it is.
 */
class SplashExit(private val activity: ComponentActivity, private val start: () -> SplashStart?) : SplashScreen.OnExitAnimationListener {

    override fun onSplashScreenExit(splashScreenViewProvider: SplashScreenViewProvider) {
        activity.lifecycleScope.launch(AndroidUiDispatcher.Main) {
            SplashLanding.covering = true
            var there = true
            fun leave() {
                if (there) splashScreenViewProvider.remove()
                there = false
                SplashLanding.covering = false
            }
            try {
                leaving(splashScreenViewProvider, ::leave)
            } finally {
                leave()
            }
        }
    }

    private suspend fun leaving(splash: SplashScreenViewProvider, leave: () -> Unit) {
        delay((splash.iconAnimationDurationMillis - (SystemClock.uptimeMillis() - splash.iconAnimationStartMillis)).coerceIn(0L, SplashTrail.DURATION))
        val view = splash.view as ViewGroup
        val icon = splash.iconView
        val start = start()
        val now = start?.look
        val still = if (now != null && icon.width > 0) startBox(view, icon) else null
        if (start == null || now == null || still == null) return fade(view)

        val from = (view.background as? ColorDrawable)?.color?.let(::Color) ?: now.page
        val logo = LogoView(activity, now, still).apply { alpha = 0f }
        view.addView(logo, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        frames(CROSS, skipping = true) { fraction ->
            logo.alpha = fraction
            view.setBackgroundColor(lerp(from, now.page, fraction).toArgb())
        }
        icon.alpha = 0f

        val origin = IntArray(2).also(view::getLocationInWindow)
        val place = if (start.landing && ValueAnimator.areAnimatorsEnabled()) SplashLanding.awaitPlace(PLACE) else null
        if (place == null) return fade(view)
        val to = place.translate(-origin[0].toFloat(), -origin[1].toFloat())
        SplashLanding.play { time ->
            if (time >= SplashLanding.OVER) return@play leave()
            logo.box = SplashLanding.flight(still, to, time)
            view.setBackgroundColor(now.page.copy(alpha = SplashLanding.cover(time)).toArgb())
        }
    }

    /** The square of the logo inside the icon, in [view]. Android 12+ shows 192 of the icon's 288 dp, before it is all there. */
    private fun startBox(view: View, icon: View): Rect {
        val at = IntArray(2).also(icon::getLocationInWindow)
        val origin = IntArray(2).also(view::getLocationInWindow)
        val whole = if (icon is ImageView) icon.width.toFloat() else icon.width * 1.5f
        val center = Offset(at[0] - origin[0] + icon.width / 2f, at[1] - origin[1] + icon.height / 2f)
        return SplashLanding.boxAround(center, whole * SplashLanding.BOX / SplashLanding.ICON)
    }

    private suspend fun fade(view: View) = frames(FADE) { fraction ->
        val eased = fraction * fraction
        view.alpha = 1f - eased
        view.scaleX = 1f + 0.08f * eased
        view.scaleY = view.scaleX
    }

    /** [skipping] what stands still can lose frames: it takes its time and no longer, however busy the app is starting. */
    private suspend fun frames(millis: Long, skipping: Boolean = false, onFraction: (Float) -> Unit) {
        var previous = withFrameMillis { it }
        var elapsed = 0L
        while (elapsed < millis) {
            val frame = withFrameMillis { it }
            elapsed += if (skipping) frame - previous else SplashLanding.step(frame - previous)
            previous = frame
            onFraction((elapsed / millis.toFloat()).coerceAtMost(1f))
        }
    }

    private companion object {
        /** From the system's logo to ours: the same picture, unless the colours are the user's own. */
        const val CROSS = 120L
        const val FADE = 280L
        /** How long the logo waits for the page it lands on, which may still have to be built. */
        const val PLACE = 700L
    }
}

/** The logo of the launch screen, whole, wherever its [box] is. */
@SuppressLint("ViewConstructor")
private class LogoView(context: Context, private val look: SplashLook, box: Rect) : View(context) {
    private val scope = CanvasDrawScope()
    private val density = Density(context)
    var box: Rect = box
        set(value) {
            field = value
            invalidate()
        }

    override fun onDraw(canvas: android.graphics.Canvas) =
        scope.draw(density, LayoutDirection.Ltr, Canvas(canvas), Size(width.toFloat(), height.toFloat())) {
            drawSplashLogo(look, SplashTrail.DURATION.toFloat(), box.topLeft, box.width)
        }
}
