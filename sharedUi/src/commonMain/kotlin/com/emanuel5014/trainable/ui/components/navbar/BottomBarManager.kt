package com.emanuel5014.trainable.ui.components

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

object BottomBarManager {
    var isVisibleOverride by mutableStateOf(true)

    /** A native view (a web page) is on screen: the bar waits for it to leave, its glass would redraw the view off-screen and crash. */
    var nativeViewShown by mutableStateOf(false)
    var swipeLocked by mutableStateOf(false)
}
