@file:OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
package com.emanuel5014.trainable.ui.music

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import org.jetbrains.skia.Bitmap
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The ring around the cover beats while the music plays and is a still thin line when it does not, in both skins. */
class MusicRingDrawnTest {
    private object Shown : LifecycleOwner {
        override val lifecycle = LifecycleRegistry.createUnsafe(this).apply { currentState = Lifecycle.State.RESUMED }
    }

    @Test
    fun beatsOnlyWhileItPlays() {
        for (material in listOf(false, true)) {
            val silent = inkOverABar(playing = false, material)
            val playing = inkOverABar(playing = true, material)
            assertEquals(1, silent.distinct().size, "silent, material $material: $silent")
            assertTrue(playing.distinct().size > 8, "playing, material $material: $playing")
            assertTrue(playing.min() > silent.max(), "ring no thicker than the line, material $material: $playing, $silent")
        }
    }

    /** How many pixels the line covers, every 100 ms of a bar. */
    private fun inkOverABar(playing: Boolean, material: Boolean): List<Int> {
        val scene = ImageComposeScene(150, 150, Density(3f)) {
            CompositionLocalProvider(LocalLifecycleOwner provides Shown) {
                val base = rememberRedesignColors()
                val colors = remember(base) { base.copy(material = material) }
                Box(Modifier.fillMaxSize().background(Color.Black), contentAlignment = Alignment.Center) {
                    MusicRing(playing, 32.dp, colors, Color.Blue) { Box(Modifier.size(32.dp).background(Color.Red, CircleShape)) }
                }
            }
        }
        try {
            scene.render(0)
            return (1..24).map { step ->
                val bitmap = Bitmap.makeFromImage(scene.render(step * 100_000_000L))
                var ink = 0
                for (y in 0 until 150) for (x in 0 until 150) if ((bitmap.getColor(x, y) and 0xFF) > 128) ink++
                ink
            }
        } finally { scene.close() }
    }
}
