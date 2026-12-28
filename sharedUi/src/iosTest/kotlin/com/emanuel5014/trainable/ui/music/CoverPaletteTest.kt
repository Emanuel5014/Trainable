package com.emanuel5014.trainable.ui.music

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.materialkolor.hct.Hct
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The colours of the music's window are those of the cover, and none that is hardly in it. */
class CoverPaletteTest {
    private class Patch(val color: Long, val x: IntRange, val y: IntRange)

    /** A cover of 100 by 100 in one colour, with patches on it. */
    private fun cover(ground: Long, vararg patches: Patch) = IntArray(100 * 100) { i ->
        (patches.lastOrNull { i % 100 in it.x && i / 100 in it.y }?.color ?: ground).toInt()
    }

    private fun tints(ground: Long, vararg patches: Patch) = CoverPalette.of(cover(ground, *patches), 100)
    private fun Int.hue() = Hct.fromInt(this).hue
    private fun near(a: Double, b: Double) = abs((a - b + 540) % 360 - 180) < 15

    @Test
    fun twoPlainColoursAreFoundAsTheyAre() {
        val found = tints(0xFF0E1834, Patch(0xFFD4AA46, 60..89, 40..69))
        assertEquals(listOf(0xFF0E1834.toInt(), 0xFFD4AA46.toInt()), found.map { it.argb })
        assertEquals(0.09f, found[1].share, 0.001f)
        // The gold is on the right, and so is its light
        val lights = auraLights(found, Color.Magenta, dark = true).map { it.toArgb().hue() }
        assertTrue(near(lights.first(), 0xFF0E1834.toInt().hue()) && near(lights.last(), 0xFFD4AA46.toInt().hue()), "$lights")
    }

    @Test
    fun aDetailDoesNotSpeakForTheCover() {
        val found = tints(0xFF60483A, Patch(0xFF00DCFF, 0..9, 0..9))
        assertEquals(1, found.size)
        val brown = 0xFF60483A.toInt()
        for (dark in listOf(true, false)) {
            val colors = auraLights(found, Color.Magenta, dark) + controlColors(found, dark)!!.toList()
            colors.forEach {
                val hct = Hct.fromInt(it.toArgb())
                assertTrue(near(hct.hue, brown.hue()), "hue ${hct.hue}")
                // Brown, not orange
                assertTrue(hct.chroma < 35, "chroma ${hct.chroma}")
            }
        }
    }

    @Test
    fun aCoverOfGreysStaysGrey() {
        for (found in listOf(tints(0xFF000000), tints(0xFFFAFAFA, Patch(0xFF0F0F0F, 40..59, 10..89)), tints(0xFF141414, Patch(0xFFC8C8C8, 20..79, 20..79), Patch(0xFFDC1E1E, 45..54, 45..54)))) {
            val colors = auraLights(found, Color.Magenta, dark = true) + controlColors(found, dark = true)!!.toList()
            assertTrue(colors.all { Hct.fromInt(it.toArgb()).chroma < 8 })
        }
    }

    @Test
    fun aRedLogoOnBlackAndWhiteIsSeen() {
        val found = tints(0xFF141414, Patch(0xFFC8C8C8, 20..79, 20..79), Patch(0xFFDC1E1E, 35..64, 35..64))
        assertEquals(listOf(0xFFDC1E1E.toInt()), found.map { it.argb })
    }

    @Test
    fun nothingToLookAt() {
        assertTrue(CoverPalette.of(IntArray(0), 0).isEmpty())
        assertEquals(4, auraLights(emptyList(), Color.Blue, dark = true).size)
        assertEquals(null, controlColors(emptyList(), dark = true))
    }
}
