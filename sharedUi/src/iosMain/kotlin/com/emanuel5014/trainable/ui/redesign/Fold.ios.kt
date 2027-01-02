package com.emanuel5014.trainable.ui.redesign

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.uikit.LocalUIViewController
import kotlin.math.abs
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.useContents

/** What the hinge of an iPhone Duo does, as the app tells: Swift follows it, the Kotlin compiler's UIKit does not know it yet. */
object IosHinge {
    internal var halfOpen by mutableStateOf(false)
        private set

    fun changed(halfOpen: Boolean) {
        this.halfOpen = halfOpen
    }
}

/** iOS does not say where the fold is: it halves the longer side of the screen, and with it of a window as large as that. */
@OptIn(ExperimentalForeignApi::class)
@Composable
internal actual fun rememberFold(): Fold? {
    if (!IosHinge.halfOpen) return null
    val view = LocalUIViewController.current.view
    val window = LocalWindowInfo.current.containerSize
    return remember(window, view) {
        fun near(a: Double, b: Double) = abs(a - b) < 2
        val whole = view.window?.let { shown ->
            val screen = shown.screen.bounds.useContents { size.width to size.height }
            shown.bounds.useContents { near(size.width, screen.first) && near(size.height, screen.second) }
        } ?: true
        if (!whole || window.width == window.height) null
        else maxOf(window.width, window.height).let { Fold(across = window.height > window.width, it / 2f, it / 2f) }
    }
}
