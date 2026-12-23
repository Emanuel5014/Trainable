package com.emanuel5014.trainable.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState as composeCollectAsState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

@Composable
actual fun <T> StateFlow<T>.collectAsState(): State<T> = composeCollectAsState()

@Composable
actual fun <T : R, R> Flow<T>.collectAsState(initial: R): State<R> = composeCollectAsState(initial)
