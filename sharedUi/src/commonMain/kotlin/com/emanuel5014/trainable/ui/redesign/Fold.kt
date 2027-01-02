package com.emanuel5014.trainable.ui.redesign

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import kotlinx.coroutines.delay

/**
 * The fold of a phone held half open, as px of its window: [across] it, with one half standing over the other (the phone
 * on a bench), or down its middle, as in a book. It goes from [from] to [to], the same where nothing is lost in it.
 */
@Immutable
data class Fold(val across: Boolean, val from: Float, val to: Float) {
    val middle: Float get() = (from + to) / 2
    val thickness: Float get() = to - from
}

/** The fold of the window, null while there is none to keep clear of: a phone that does not fold, or one closed or open flat. */
val LocalFold = compositionLocalOf<Fold?> { null }

/** What the phone says of its fold right now. */
@Composable
internal expect fun rememberFold(): Fold?

/** A phone being opened or closed is half open on its way: only one that stays so changes the page. */
private const val HELD_MILLIS = 350L

/** Tells the app of the fold: around everything. */
@Composable
fun WithFold(content: @Composable () -> Unit) {
    val now = rememberFold()
    var held by remember { mutableStateOf<Fold?>(null) }
    LaunchedEffect(now) {
        if (now != null && held == null) delay(HELD_MILLIS)
        held = now
    }
    CompositionLocalProvider(LocalFold provides held, content = content)
}

/** The fold of a phone held as a book. */
internal val bookFold: Fold? @Composable get() = LocalFold.current?.takeIf { !it.across }

/** The fold of a phone standing on a bench. */
val benchFold: Fold? @Composable get() = LocalFold.current?.takeIf { it.across }

/**
 * What a window that opens over the page keeps free of the screen to be all on one side of the fold: on the right of a
 * book, whose pages stay on the left, and on the lower half of a phone on a bench, where the hands are. With the
 * keyboard there the lower half is taken. Null without a fold.
 */
@Composable
internal fun offTheFold(): PaddingValues? {
    val fold = LocalFold.current ?: return null
    val density = LocalDensity.current
    val ime = WindowInsets.ime
    val typing by remember(ime, density) { derivedStateOf { ime.getBottom(density) > 0 } }
    val window = LocalWindowInfo.current.containerSize
    return with(density) {
        when {
            !fold.across -> PaddingValues.Absolute(left = fold.to.toDp())
            typing -> PaddingValues.Absolute(bottom = (window.height - fold.from).coerceAtLeast(0f).toDp())
            else -> PaddingValues.Absolute(top = fold.to.toDp())
        }
    }
}
