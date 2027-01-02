package com.emanuel5014.trainable.ui.redesign

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * A drawing blurred once into a small picture, instead of on every frame: the background never moves, the glass over it
 * copies it many times, and Android before 12 cannot blur at all.
 */
internal object BackgroundBlur {
    /** The strongest blur, on a screen 390 wide. */
    private const val MAX_RADIUS = 56f
    private const val FRAME = 390f

    /** The blur of [of] that has a gaussian of [sigma] points on a screen [width] wide. */
    fun ofSigma(sigma: Float, width: Float): Float = (2f * sigma * FRAME / width / MAX_RADIUS).coerceAtLeast(0.01f)

    /** What was blurred last: going from page to page does not do it again (main thread only). */
    private class Entry(val key: Any, val width: Int, val height: Int, val blur: Float, val picture: ImageBitmap)
    private val kept = ArrayDeque<Entry>()

    /**
     * [drawing], which has to cover all of [size], blurred by [blur] (over 0, up to 1). The same [key], size and blur
     * give back the same picture. Draw it stretched over the whole size: it is as small as its blur allows. [change]
     * touches its points before they are blurred, and has to be told by the [key] too.
     */
    fun of(key: Any, size: Size, blur: Float, change: ((IntArray) -> Unit)? = null, drawing: DrawScope.() -> Unit): ImageBitmap {
        // A soft picture needs few points: its gaussian is never wider than four of them
        val radius = MAX_RADIUS * blur
        val width = minOf(FRAME * minOf(1f, 8f / radius), size.width).coerceAtLeast(48f).roundToInt()
        val height = (width * size.height / size.width).roundToInt().coerceIn(1, 4 * width)
        kept.firstOrNull { it.key == key && it.width == width && it.height == height && it.blur == blur }?.let { return it.picture }
        val small = ImageBitmap(width, height)
        val area = Size(width.toFloat(), height.toFloat())
        CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(small), area, drawing)
        val pixels = IntArray(width * height)
        small.readPixels(pixels)
        change?.invoke(pixels)
        blurPixels(pixels, width, height, sigma = radius / 2f * width / FRAME)
        val picture = imageBitmapOf(pixels, width, height)
        kept.addFirst(Entry(key, width, height, blur, picture))
        while (kept.size > 6) kept.removeLast()
        return picture
    }
}

/** An opaque picture from its points, as [ImageBitmap.readPixels] gives them. */
internal expect fun imageBitmapOf(pixels: IntArray, width: Int, height: Int): ImageBitmap

/** Blurs an opaque picture in place, its edges going on past the border: three boxes in a row come out as a gaussian of [sigma] points. */
internal fun blurPixels(pixels: IntArray, width: Int, height: Int, sigma: Float) {
    if (sigma <= 0.05f) return
    // A box as wide as the three need to be; the part of a point that is left counts for the two at its ends
    val half = (sqrt(4f * sigma * sigma + 1f) - 1f) / 2f
    val line = FloatArray(maxOf(width, height))
    val out = FloatArray(line.size)
    val channels = Array(3) { c -> FloatArray(pixels.size) { ((pixels[it] ushr (16 - 8 * c)) and 0xFF).toFloat() } }
    channels.forEach { channel ->
        repeat(3) {
            for (y in 0 until height) boxLine(channel, y * width, 1, width, half, line, out)
            for (x in 0 until width) boxLine(channel, x, width, height, half, line, out)
        }
    }
    for (i in pixels.indices) {
        val r = channels[0][i].roundToInt().coerceIn(0, 255)
        val g = channels[1][i].roundToInt().coerceIn(0, 255)
        val b = channels[2][i].roundToInt().coerceIn(0, 255)
        pixels[i] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
    }
}

private fun boxLine(channel: FloatArray, from: Int, step: Int, count: Int, half: Float, line: FloatArray, out: FloatArray) {
    for (i in 0 until count) line[i] = channel[from + i * step]
    val whole = half.toInt()
    val rest = half - whole
    val last = count - 1
    fun at(i: Int) = line[if (i < 0) 0 else if (i > last) last else i]
    var sum = 0f
    for (i in -whole..whole) sum += at(i)
    for (i in 0 until count) {
        out[i] = (sum + rest * (at(i - whole - 1) + at(i + whole + 1))) / (2 * half + 1f)
        sum += at(i + whole + 1) - at(i - whole)
    }
    for (i in 0 until count) channel[from + i * step] = out[i]
}
