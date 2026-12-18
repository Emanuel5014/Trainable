package com.emanuel5014.trainable.ui.components

import androidx.compose.runtime.Composable

/** True while the on-screen keyboard is showing; lets a sheet drop secondary content to make room. */
val isKeyboardVisible: Boolean
    @Composable get() = imeVisible()

@Composable
internal expect fun imeVisible(): Boolean
