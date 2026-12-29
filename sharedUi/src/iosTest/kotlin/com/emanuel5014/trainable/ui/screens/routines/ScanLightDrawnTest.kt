@file:OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
package com.emanuel5014.trainable.ui.screens.routines

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.emanuel5014.trainable.data.ai.ScanPhase
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import com.emanuel5014.trainable.ui.redesign.ritmoRedesignColors
import com.emanuel5014.trainable.data.model.ColorSource
import org.jetbrains.skia.Bitmap
import kotlin.math.PI
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The light of the scan: a shape that turns and is another one at each step, wider as the model writes and at each piece
 * of text; behind the window a cloth of dots, lit more the further the scan is. With shaders and without.
 */
class ScanLightDrawnTest {
    private object Shown : LifecycleOwner {
        override val lifecycle = LifecycleRegistry.createUnsafe(this).apply { currentState = Lifecycle.State.RESUMED }
    }

    /** What is shown, changed between two pictures. */
    private class Scan {
        var phase by mutableStateOf(ScanPhase.LOADING_MODEL)
        var written by mutableIntStateOf(0)
    }

    @Test
    fun theShapeFollowsTheScan() = shape(shaded = true)

    /** What Android under 13 has. */
    @Test
    fun theShapeWithoutShadersToo() = shape(shaded = false)

    @Test
    fun theClothIsLitByTheScan() = cloth(shaded = true)

    @Test
    fun theVeilWithoutShadersToo() = cloth(shaded = false)

    /** A theme with no colour gets none from the scan. */
    @Test
    fun greysStayGreys() {
        for (dark in listOf(true, false)) {
            val lights = scanLights(ritmoRedesignColors(ColorSource.Ritmo(accent = null, start = 0, end = 0), dark))
            for (light in lights) assertTrue(maxOf(light.red, light.green, light.blue) - minOf(light.red, light.green, light.blue) < 0.06f, "$light, dark $dark")
            assertTrue(if (dark) lights.first().red > 0.9f else lights.first().red < 0.2f, "${lights.first()}, dark $dark")
        }
    }

    private fun shape(shaded: Boolean) = listOf(true, false).forEach { dark ->
        val about = "shaded $shaded, dark $dark"
        val sizes = ScanPhase.entries.map { phase ->
            val pictures = pictures(SIDE, SIDE, shaded, dark, back = false) { it.phase = phase }
            for (picture in pictures) {
                assertTrue(picture.covered(MIDDLE, MIDDLE), "nothing in the middle, $phase, $about")
                for (x in listOf(2, SIDE - 3)) for (y in listOf(2, SIDE - 3)) assertEquals(PAGE, picture.getColor(x, y), "out of its place, $phase, $about")
            }
            assertTrue(pictures.map { it.points() }.distinct().size > 12, "it does not move, $phase, $about")
            // Not only turned: it is another shape, rounder or with deeper lobes, as time goes by
            val lobed = pictures.map { it.lobed() }
            // Little in the first step, which is calm
            assertTrue(lobed.max() - lobed.min() > 0.025f, "always the same shape, $phase, $about: ${lobed.min()}..${lobed.max()}")
            pictures.map { it.size() }.average().toInt()
        }
        assertTrue(sizes[3] > sizes[0] * 1.15f, "no wider at the end, $about: $sizes")

        // Only the text tells how far the model is
        val written = pictures(SIDE, SIDE, shaded, dark, back = false) {
            it.phase = ScanPhase.PARSING
            it.written = 4000
        }.map { it.size() }.average().toInt()
        assertTrue(written > sizes[3] * 1.04f, "no wider with the text, $about: $written, ${sizes[3]}")

        // And each piece of it is a beat
        val scan = Scan().apply { phase = ScanPhase.READING_SHEET }
        val scene = scene(SIDE, SIDE, shaded, dark, back = false, scan)
        try {
            scene.render(0)
            val before = (1..10).maxOf { Bitmap.makeFromImage(scene.render(it * 100_000_000L)).size() }
            scan.written = 40
            val beat = (1..8).maxOf { Bitmap.makeFromImage(scene.render(1_000_000_000L + it * 30_000_000L)).size() }
            assertTrue(beat > before * 1.04f, "no beat, $about: $beat, $before")
            val after = Bitmap.makeFromImage(scene.render(2_500_000_000L)).size()
            assertTrue(after < beat * 0.97f, "the beat stays, $about: $after, $beat")
        } finally { scene.close() }
    }

    private fun cloth(shaded: Boolean) = listOf(true, false).forEach { dark ->
        val about = "shaded $shaded, dark $dark"
        val start = pictures(WIDE, TALL, shaded, dark, back = true) { it.phase = ScanPhase.LOADING_MODEL }
        val end = pictures(WIDE, TALL, shaded, dark, back = true) {
            it.phase = ScanPhase.PARSING
            it.written = 4000
        }
        assertTrue(end.last().light() > start.last().light() * 1.5f, "no more light at the end, $about: ${end.last().light()}, ${start.last().light()}")
        assertTrue(end.map { it.points() }.distinct().size > 5, "it does not move, $about")
        // The page under it is nearly gone, black in a dark theme and the theme's own page in a light one
        val unlit = start.last().getColor(WIDE - 2, TALL - 2)
        val channels = listOf(unlit shr 16 and 0xFF, unlit shr 8 and 0xFF, unlit and 0xFF)
        assertTrue(if (dark) channels.max() < 40 else channels.min() > 190, "the page shows, $about: ${unlit.toUInt().toString(16)}")
        // Dots, where there are shaders: without, only the lights
        val rough = end.last().roughness()
        if (shaded) assertTrue(rough > 2f, "no dots, $about: $rough") else assertTrue(rough < 1f, "not smooth, $about: $rough")
    }

    private fun Int.lit() = (this shr 16 and 0xFF) + (this and 0xFF)

    private fun Bitmap.covered(x: Int, y: Int) = getColor(x, y).lit() > 120

    /** How far the shape is from a disc, however it is turned: 1 for a disc, more the deeper its lobes. */
    private fun Bitmap.lobed(): Float {
        var far = 0
        var count = 0
        // The shape alone, without the light around it
        for (y in 0 until height) for (x in 0 until width) if (getColor(x, y).lit() > 220) {
            count++
            far = maxOf(far, (x - MIDDLE) * (x - MIDDLE) + (y - MIDDLE) * (y - MIDDLE))
        }
        return PI.toFloat() * far / count
    }

    /** How much of the picture the shape takes. */
    private fun Bitmap.size(): Int = (0 until width * height).count { covered(it % width, it / width) }

    /** How much colour there is: the veil has none, black or white as it is. */
    private fun Bitmap.light(): Float = (0 until width * height step 3).sumOf {
        val color = getColor(it % width, it / width)
        val channels = listOf(color shr 16 and 0xFF, color shr 8 and 0xFF, color and 0xFF)
        channels.max() - channels.min()
    }.toFloat()

    /** How much a point differs from the one beside it, on average. */
    private fun Bitmap.roughness(): Float {
        var sum = 0L
        for (y in 0 until height step 2) for (x in 1 until width) sum += abs(getColor(x, y).lit() - getColor(x - 1, y).lit())
        return sum.toFloat() / (width * height / 2)
    }

    private fun Bitmap.points() = (0 until width * height step 7).map { getColor(it % width, it / width) }

    private fun scene(width: Int, height: Int, shaded: Boolean, dark: Boolean, back: Boolean, scan: Scan) = ImageComposeScene(width, height, Density(2f)) {
        CompositionLocalProvider(LocalLifecycleOwner provides Shown) {
            val base = rememberRedesignColors()
            val colors = remember(base) { base.copy(dark = dark, page = if (dark) Color.Black else Color.White, gradientStart = Color(0xFF3D6BFF), gradientEnd = Color(0xFF9A5CFF)) }
            val light = rememberScanLight(scan.phase, scan.written, colors, shaded)
            val page = remember { Color(PAGE) }
            // A page with no colour of its own: all there is comes from the lights
            if (back) Box(Modifier.fillMaxSize().background(Color.Gray).drawBehind { with(light) { backdrop() } })
            else Box(Modifier.fillMaxSize().background(page), contentAlignment = Alignment.Center) {
                Canvas(Modifier.size(136.dp)) { with(light) { shape() } }
            }
        }
    }

    /** What is drawn every 100 ms for five seconds, once it has settled. */
    private fun pictures(width: Int, height: Int, shaded: Boolean, dark: Boolean, back: Boolean, set: (Scan) -> Unit): List<Bitmap> {
        val scene = scene(width, height, shaded, dark, back, Scan().also(set))
        try {
            scene.render(0)
            return (1..60).map { step -> Bitmap.makeFromImage(scene.render(step * 100_000_000L)) }.drop(10)
        } finally { scene.close() }
    }

    private companion object {
        const val SIDE = 280
        const val MIDDLE = SIDE / 2
        const val WIDE = 240
        const val TALL = 480
        const val PAGE = 0xFF00A000.toInt()
    }
}
