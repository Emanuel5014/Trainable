package com.emanuel5014.trainable.ui.redesign

import androidx.compose.foundation.LocalOverscrollFactory
import androidx.compose.foundation.OverscrollEffect
import androidx.compose.foundation.OverscrollFactory
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.Velocity

/**
 * What scrolls in a bottom sheet springs back at its ends, and its fling never moves or closes the sheet: that takes a finger
 * that pulls it down. Material's sheet wants the rest of every fling for itself. [content] gets the modifier for what holds
 * the lists.
 */
@Composable
fun SheetEdge(content: @Composable (Modifier) -> Unit) {
    val edge = remember { SheetEdgeConnection() }
    val factory = LocalOverscrollFactory.current
    val own = remember(factory, edge) { factory?.let { SheetEdgeFactory(it, edge) } }
    CompositionLocalProvider(LocalOverscrollFactory provides own) { content(Modifier.nestedScroll(edge)) }
}

/** Keeps the rest of a fling from a sheet that is in its place. One the finger is pulling down gets it: it closes or comes back. */
internal class SheetEdgeConnection : NestedScrollConnection {
    private var pulled = false
    private var kept = 0f

    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        // The sheet takes its way back up before anything else: what comes past it finds it in its place
        if (source == NestedScrollSource.UserInput && available.y < 0f) pulled = false
        return Offset.Zero
    }

    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
        if (source == NestedScrollSource.UserInput && available.y > 0f) pulled = true
        return Offset.Zero
    }

    override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
        val toSheet = pulled
        pulled = false
        if (toSheet) return Velocity.Zero
        kept = available.y
        return Velocity(0f, available.y)
    }

    /** What was kept from the sheet since the last time: the list bounces with it. */
    fun take(): Float = kept.also { kept = 0f }
}

private data class SheetEdgeFactory(val own: OverscrollFactory, val edge: SheetEdgeConnection) : OverscrollFactory {
    override fun createOverscrollEffect(): OverscrollEffect = SheetEdgeEffect(own.createOverscrollEffect(), edge)
}

private class SheetEdgeEffect(private val own: OverscrollEffect, private val edge: SheetEdgeConnection) : OverscrollEffect by own {
    override suspend fun applyToFling(velocity: Velocity, performFling: suspend (Velocity) -> Velocity) =
        own.applyToFling(velocity) { left ->
            edge.take()
            val used = performFling(left)
            Velocity(used.x, used.y - edge.take())
        }
}
