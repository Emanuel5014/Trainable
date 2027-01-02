package com.emanuel5014.trainable.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

/**
 * The app's way to read a flow from the interface, in place of Compose's functions of the same name. Android goes
 * straight to those; iOS reads on a dispatcher of its own, where a screen that closes does not stop all of its
 * readings in the same frame (see QuietMain in iosMain).
 */
@Composable
expect fun <T> StateFlow<T>.collectAsState(): State<T>

@Composable
expect fun <T : R, R> Flow<T>.collectAsState(initial: R): State<R>
