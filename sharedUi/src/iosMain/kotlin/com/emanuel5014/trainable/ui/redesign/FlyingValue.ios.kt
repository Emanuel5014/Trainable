package com.emanuel5014.trainable.ui.redesign

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.runtime.Composable
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.window.DialogProperties

@OptIn(ExperimentalComposeUiApi::class)
internal actual fun flyingWindowProperties(): DialogProperties = DialogProperties(
    dismissOnBackPress = true, dismissOnClickOutside = false, usePlatformDefaultWidth = false, usePlatformInsets = false,
    useSoftwareKeyboardInset = false, scrimColor = Color.Transparent, animateTransition = false
)

@Composable
internal actual fun BareWindow() {}

@Composable
internal actual fun keyboardRoom(): Int = WindowInsets.ime.getBottom(LocalDensity.current)
