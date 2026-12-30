package com.emanuel5014.trainable.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.drop

/** Long enough for the screen's change of size to end and for the windows' surface to be shown once at the new one. */
private const val SETTLE_MILLIS = 600L

/**
 * Sheets, dialogs and menus share a surface that keeps the size it was last shown at. In Compose 1.12.2 the first one
 * opened after the screen changed size (an iPhone Duo opened or closed, a rotation) is taken for one being resized and
 * never gets a size of its own: its content is measured without limits, and anything that scrolls crashes the app
 * (ComposeSceneMediator.prepareAndGetSizeTransitionAnimation). An empty window takes that first turn here.
 */
@Composable
internal fun IosWindowSizeKeeper() {
    val window = LocalWindowInfo.current
    var changed by remember { mutableStateOf(false) }
    LaunchedEffect(window) {
        snapshotFlow { window.containerSize }.drop(1).collectLatest {
            changed = true
            delay(SETTLE_MILLIS)
            changed = false
        }
    }
    if (changed) Popup(properties = PopupProperties(focusable = false)) { Box(Modifier.size(1.dp)) }
}
