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

/** The disc under the cover beats, lit at the bottom, while the music plays; silent there is a still thin line. In both skins. */
class MusicDiscDrawnTest {
    private object Shown : LifecycleOwner {
        override val lifecycle = LifecycleRegistry.createUnsafe(this).apply { currentState = Lifecycle.State.RESUMED }
    }

    @Test
    fun beatsOnlyWhileItPlays() = check(shaded = true)

    /** What Android under 13 has. */
    @Test
    fun withoutShadersToo() = check(shaded = false)

    private fun check(shaded: Boolean) {
        for (material in listOf(false, true)) {
            val about = "material $material, shaded $shaded"
            val silent = overABar(playing = false, material, shaded)
            assertEquals(1, silent.map { it.points() }.distinct().size, "it moves in silence, $about")
            // The cover is all there, up to its line
            assertEquals(0xFF0000FF.toInt(), silent.last().getColor(MIDDLE, MIDDLE + 43), about)

            val playing = overABar(playing = true, material, shaded).drop(8)
            assertTrue(playing.map { it.points() }.distinct().size > 12, "it does not move, $about")
            for (picture in playing) {
                val top = picture.getColor(MIDDLE, MIDDLE - 39)
                val bottom = picture.getColor(MIDDLE, MIDDLE + 39)
                assertTrue(bottom.redness() > top.redness() + 40, "not lit at the bottom, $about: ${top.toUInt().toString(16)}, ${bottom.toUInt().toString(16)}")
                val edge = (MIDDLE + 36..MIDDLE + 72).map { picture.getColor(MIDDLE, it) }
                assertTrue(edge.distinct().size > 9, "a hard edge, $about: ${edge.distinct().size}")
                assertEquals(PAGE, picture.getColor(MIDDLE, 2), about)
            }
        }
    }

    private fun Int.redness() = ((this shr 16) and 0xFF) - ((this shr 8) and 0xFF)

    private fun Bitmap.points() = (0 until SIDE * SIDE step 7).map { getColor(it % SIDE, it / SIDE) }

    /** The bubble every 100 ms of a bar. */
    private fun overABar(playing: Boolean, material: Boolean, shaded: Boolean): List<Bitmap> {
        val scene = ImageComposeScene(SIDE, SIDE, Density(3f)) {
            CompositionLocalProvider(LocalLifecycleOwner provides Shown) {
                val base = rememberRedesignColors()
                val colors = remember(base) { base.copy(material = material) }
                Box(Modifier.fillMaxSize().background(Color(PAGE)), contentAlignment = Alignment.Center) {
                    MusicDisc(playing, 32.dp, listOf(CoverTint(0xFFE05080.toInt(), 1f, 0.5f)), colors, Color.White, shaded) {
                        Box(Modifier.size(32.dp).background(Color.Blue, CircleShape))
                    }
                }
            }
        }
        try {
            scene.render(0)
            return (1..24).map { step -> Bitmap.makeFromImage(scene.render(step * 100_000_000L)) }
        } finally { scene.close() }
    }

    private companion object {
        const val SIDE = 150
        const val MIDDLE = SIDE / 2
        const val PAGE = 0xFF00A000.toInt()
    }
}
