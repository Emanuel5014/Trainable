package com.emanuel5014.trainable.ui.redesign

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import android.view.WindowManager
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.imeAnimationTarget
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat

internal actual fun flyingWindowProperties(): DialogProperties = DialogProperties(
    dismissOnBackPress = true, dismissOnClickOutside = false, usePlatformDefaultWidth = false, decorFitsSystemWindows = false
)

internal actual fun veiledDialogProperties(platformWidth: Boolean): DialogProperties = DialogProperties(usePlatformDefaultWidth = platformWidth)

@Composable
internal actual fun BareWindow(still: Boolean) {
    val view = LocalView.current
    // While it is composed the window is not on the screen yet: changed later, its entrance would already be playing
    remember(view) {
        val window = (view.parent as? DialogWindowProvider)?.window ?: return@remember
        window.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
        if (still) window.setWindowAnimations(0)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) window.isNavigationBarContrastEnforced = false
        // The icons of the bars stay as the app has them
        val bars = WindowCompat.getInsetsController(window, view)
        view.context.activity()?.window?.let { WindowCompat.getInsetsController(it, it.decorView) }?.let {
            bars.isAppearanceLightStatusBars = it.isAppearanceLightStatusBars
            bars.isAppearanceLightNavigationBars = it.isAppearanceLightNavigationBars
        }
    }
}

private tailrec fun Context.activity(): Activity? = this as? Activity ?: (this as? ContextWrapper)?.baseContext?.activity()

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal actual fun keyboardRoom(): Int = WindowInsets.imeAnimationTarget.getBottom(LocalDensity.current)
