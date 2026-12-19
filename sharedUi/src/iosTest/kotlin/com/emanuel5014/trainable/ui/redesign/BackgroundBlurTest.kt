package com.emanuel5014.trainable.ui.redesign

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame
import kotlin.test.assertTrue

class BackgroundBlurTest {
    private fun gray(v: Int) = (0xFF shl 24) or (v shl 16) or (v shl 8) or v
    private fun red(point: Int) = (point ushr 16) and 0xFF

    @Test fun aPlainPictureStaysAsItIs() {
        val pixels = IntArray(20 * 30) { gray(137) }
        blurPixels(pixels, 20, 30, 6f)
        assertTrue(pixels.all { it == gray(137) })
    }

    @Test fun anEdgeBecomesAGaussianSlope() {
        val width = 81
        val pixels = IntArray(width * 3) { gray(if (it % width < 40) 0 else if (it % width == 40) 128 else 255) }
        blurPixels(pixels, width, 3, 5f)
        val row = (0 until width).map { red(pixels[width + it]) }
        assertTrue(row.zipWithNext().all { (a, b) -> b >= a })
        assertTrue(abs(row[40] - 128) <= 2)
        // One sigma away a gaussian leaves 16% and 84%
        assertTrue(abs(row[35] - 0.159f * 255) < 8, "${row[35]}")
        assertTrue(abs(row[45] - 0.841f * 255) < 8, "${row[45]}")
        assertEquals(0, row[0])
        assertEquals(255, row[80])
    }

    @Test fun theSamePictureIsNotBlurredTwice() {
        var drawn = 0
        fun picture(blur: Float) = BackgroundBlur.of("test", Size(1170f, 2532f), blur) { drawn++; drawRect(Color(0xFF204060)) }
        val first = picture(0.5f)
        assertSame(first, picture(0.5f))
        assertEquals(1, drawn)
        picture(0.2f)
        assertEquals(2, drawn)
        val pixels = IntArray(first.width * first.height)
        first.readPixels(pixels)
        // Colours come back in their own order
        assertTrue(pixels.all { it == 0xFF204060.toInt() }, pixels[0].toUInt().toString(16))
    }
}
