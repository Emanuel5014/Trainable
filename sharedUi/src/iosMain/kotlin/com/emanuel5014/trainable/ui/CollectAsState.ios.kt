package com.emanuel5014.trainable.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

@Composable
actual fun <T> StateFlow<T>.collectAsState(): State<T> = read(this, value)

@Composable
actual fun <T : R, R> Flow<T>.collectAsState(initial: R): State<R> = read(this, initial)

/**
 * As Compose's own: the value kept across a change of flow, the reading started with the composable and stopped with
 * it. Only the coroutine is [QuietMain]'s instead of the composition's, whose stopped coroutines are all ended in the
 * frame that removes the screen.
 */
@Composable
private fun <T : R, R> read(flow: Flow<T>, initial: R): State<R> {
    val state = remember { mutableStateOf(initial) }
    DisposableEffect(flow) {
        val reading = QuietMain.readings.launch(start = CoroutineStart.UNDISPATCHED) { flow.collect { state.value = it } }
        onDispose { reading.cancel() }
    }
    return state
}
