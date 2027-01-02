@file:OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
package com.emanuel5014.trainable.ui.music

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.emanuel5014.trainable.ui.redesign.DotTile
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import kotlin.test.Test
import kotlin.test.assertTrue
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.jetbrains.skia.Bitmap

/** The dots and the lights of the music's window are drawn on iOS too, around it and in it, and move. */
class MusicAuraDrawnTest {
    private object Shown : LifecycleOwner {
        override val lifecycle = LifecycleRegistry.createUnsafe(this).apply { currentState = Lifecycle.State.RESUMED }
    }

    @Test
    fun drawnAsOneSurfaceThatMoves() = check(shaded = true)

    /** What Android under 13 has. */
    @Test
    fun drawnWithoutShadersToo() = check(shaded = false)

    private fun check(shaded: Boolean) = runBlocking {
        val scene = ImageComposeScene(900, 900, Density(2f)) {
            CompositionLocalProvider(LocalLifecycleOwner provides Shown) {
                val aura = rememberMusicAura(listOf(CoverTint(0xFFE05080.toInt(), 1f, 0.5f)), playing = true, rememberRedesignColors(), shaded)
                Box(Modifier.fillMaxSize().background(Color.Green), contentAlignment = Alignment.Center) {
                    Box(Modifier.size(260.dp).drawBehind { with(aura) { surface(72f, Offset(190f, 190f), 1f, 1f) } })
                }
            }
        }
        try {
            fun at(ms: Long) = Bitmap.makeFromImage(scene.render(ms * 1_000_000))
            fun Bitmap.green(x: Int, y: Int) = (getColor(x, y) shr 8) and 0xFF
            fun Bitmap.red(x: Int, y: Int) = (getColor(x, y) shr 16) and 0xFF
            at(0)
            delay(300)
            val first = at(1000)
            // The page far from it is as it was; the middle is covered; the bottom edge is a passage from one to the other
            assertTrue(first.red(20, 20) < 10 && first.green(20, 20) > 250)
            val edge = (650..760).map { first.getColor(450, it) }.distinct()
            assertTrue(edge.size > 12, "steps of the edge: ${edge.size}")
            // Lit in the colour of the cover at the bottom, not at the top
            assertTrue(first.red(450, 690) - first.green(450, 690) > first.red(450, 260) - first.green(450, 260) + 15)
            val later = at(2500)
            val changed = (190 until 710 step 3).sumOf { y -> (190 until 710 step 3).count { x -> first.getColor(x, y) != later.getColor(x, y) } }
            assertTrue(changed > 500, "changed: $changed")
        } finally { scene.close() }
    }

    @Test
    fun noTwoDotsAreNearerThanTheirSpacing() {
        val tile = DotTile(6f)
        assertTrue(tile.count > 1500, "${tile.count}")
        for (a in 0 until tile.count) for (b in a + 1 until tile.count) assertTrue(tile.apart(a, b) > 5.99f)
    }
}
