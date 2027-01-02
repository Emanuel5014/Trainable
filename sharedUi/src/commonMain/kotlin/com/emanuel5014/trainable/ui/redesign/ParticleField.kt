package com.emanuel5014.trainable.ui.redesign

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/*
 * The "Neural Expressive" particles of Island by sameerasw (https://github.com/sameerasw/Island), brought to common code.
 *
 * MIT License
 *
 * Copyright (c) 2025 Sameera Sandakelum
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy of this software and associated
 * documentation files (the "Software"), to deal in the Software without restriction, including without limitation the
 * rights to use, copy, modify, merge, publish, distribute, sublicense, and/or sell copies of the Software, and to permit
 * persons to whom the Software is furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all copies or substantial portions of the
 * Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED, INCLUDING BUT NOT LIMITED TO THE
 * WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR
 * COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR
 * OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE SOFTWARE.
 */

/**
 * Dust in a rounded window, thick by its edge and gone [INNER] dp into it, carried around by a slow current. None of it
 * goes out: it thins away before the edge, sooner at the bottom where the edge is softer. The dots belong to the screen:
 * a window that grows uncovers them. Everything is in pixels, [density] of them for a dp.
 */
class ParticleField(private val density: Float) {
    private val tile = DotTile(SPACING * density)
    private val current = Current()

    /** What was found at the last [move]: x, y, radius and opacity of each dot. */
    private val dots = Dots()

    val count: Int get() = dots.count

    /** Where the dots are at [seconds], around a window of this [size] and [corner] whose top left is [at] on the screen. */
    fun move(seconds: Float, size: Size, corner: Float, at: Offset) {
        dots.clear()
        if (size.width <= 0f || size.height <= 0f) return
        val radius = corner.coerceIn(0f, min(size.width, size.height) / 2f)
        val inner = INNER * density
        val push = PUSH * density
        val biggest = DOT * density
        val middleX = size.width / 2
        val middleY = size.height / 2
        val straightX = middleX - radius
        val straightY = middleY - radius
        /** From the edge of the window: under 0 in it. */
        fun distance(x: Float, y: Float): Float {
            val qx = abs(x - middleX) - straightX
            val qy = abs(y - middleY) - straightY
            return hypot(max(qx, 0f), max(qy, 0f)) + min(max(qx, qy), 0f) - radius
        }
        current.move(seconds, at.x / density, at.y / density, size.width / density, size.height / density)
        tile.visit(at.x, at.y, at.x + size.width, at.y + size.height) { dotX, dotY ->
            val rest = distance(dotX - at.x, dotY - at.y)
            if (rest < -inner - push || rest > 0f) return@visit
            current.at(dotX / density, dotY / density)
            val x = dotX - at.x + current.x * push
            val y = dotY - at.y + current.y * push
            val far = distance(x, y)
            val near = 1f + far / inner
            if (far >= 0f || near <= 0f) return@visit
            val down = (y / size.height).coerceIn(0f, 1f)
            val clear = (-far / (density * (EDGE + EDGE * down * down))).coerceAtMost(1f)
            val envelope = near * near * (3f - 2f * near) * clear
            // In drifts, with bare edge between them, and thicker towards the bottom where the window is lit
            val drift = ((current.thick + 0.12f) * 2.6f).coerceIn(0f, 1f)
            val opacity = envelope * envelope * drift * (0.5f + 0.5f * down)
            if (opacity > 0.015f) dots.add(x, y, biggest * (0.55f + 0.45f * envelope * drift), opacity)
        }
    }

    /** The dots, each in the [color] of its x, with [strength] of their opacity. */
    inline fun draw(canvas: Canvas, paint: Paint, strength: Float, color: (x: Float) -> Color) {
        for (i in 0 until count) {
            paint.color = color(x(i))
            paint.alpha = (opacity(i) * strength).coerceIn(0f, 1f)
            canvas.drawCircle(Offset(x(i), y(i)), radius(i), paint)
        }
    }

    fun x(dot: Int) = dots.of(dot, 0)
    fun y(dot: Int) = dots.of(dot, 1)
    fun radius(dot: Int) = dots.of(dot, 2)
    fun opacity(dot: Int) = dots.of(dot, 3)

    private class Dots {
        private var values = FloatArray(4096)
        var count = 0
            private set

        fun clear() {
            count = 0
        }

        fun add(x: Float, y: Float, radius: Float, opacity: Float) {
            val from = count++ * 4
            if (from + 4 > values.size) values = values.copyOf(values.size * 2)
            values[from] = x
            values[from + 1] = y
            values[from + 2] = radius
            values[from + 3] = opacity
        }

        fun of(dot: Int, what: Int) = values[dot * 4 + what]
    }

    companion object {
        const val INNER = 44f

        /** From the edge to the first full dots, and as much again at the bottom. */
        private const val EDGE = 7f
        private const val SPACING = 5f
        private const val PUSH = 10f
        private const val DOT = 1.1f
    }
}

/** Dots scattered no nearer than [spacing] to each other, in a tile that repeats with no seam. */
internal class DotTile(private val spacing: Float) {
    private val width = spacing * 80
    private val height = spacing * 40
    private val dots: FloatArray = scatter()

    val count: Int get() = dots.size / 2

    fun x(dot: Int) = dots[dot * 2]
    fun y(dot: Int) = dots[dot * 2 + 1]

    /** How far two of them are, over the edges of the tile too. */
    fun apart(a: Int, b: Int): Float {
        val dx = abs(x(a) - x(b)).let { min(it, width - it) }
        val dy = abs(y(a) - y(b)).let { min(it, height - it) }
        return hypot(dx, dy)
    }

    inline fun visit(left: Float, top: Float, right: Float, bottom: Float, dot: (Float, Float) -> Unit) {
        for (row in floor(top / height).toInt()..floor(bottom / height).toInt()) for (column in floor(left / width).toInt()..floor(right / width).toInt()) {
            var i = 0
            while (i < dots.size) {
                val x = dots[i] + column * width
                val y = dots[i + 1] + row * height
                i += 2
                if (x in left..right && y in top..bottom) dot(x, y)
            }
        }
    }

    /** Each new dot by one that is there, until there is no room by any of them (Bridson's Poisson disk). */
    private fun scatter(): FloatArray {
        val cell = spacing / sqrt(2f)
        val columns = ceil(width / cell).toInt()
        val rows = ceil(height / cell).toInt()
        val cellWidth = width / columns
        val cellHeight = height / rows
        val grid = IntArray(columns * rows) { -1 }
        val found = ArrayList<Float>()
        val open = ArrayList<Int>()
        val random = Random(SEED)
        fun column(x: Float) = (x / cellWidth).toInt().coerceAtMost(columns - 1)
        fun row(y: Float) = (y / cellHeight).toInt().coerceAtMost(rows - 1)
        fun add(x: Float, y: Float) {
            grid[row(y) * columns + column(x)] = found.size / 2
            open += found.size / 2
            found += x
            found += y
        }
        fun free(x: Float, y: Float): Boolean {
            for (dy in -2..2) for (dx in -2..2) {
                val other = grid[(row(y) + dy).mod(rows) * columns + (column(x) + dx).mod(columns)]
                if (other < 0) continue
                val awayX = abs(found[other * 2] - x).let { min(it, width - it) }
                val awayY = abs(found[other * 2 + 1] - y).let { min(it, height - it) }
                if (awayX * awayX + awayY * awayY < spacing * spacing) return false
            }
            return true
        }
        add(random.nextFloat() * width, random.nextFloat() * height)
        while (open.isNotEmpty()) {
            val slot = random.nextInt(open.size)
            val from = open[slot]
            var placed = false
            for (attempt in 0 until 24) {
                val angle = random.nextFloat() * 2f * PI.toFloat()
                val away = spacing * sqrt(1f + 3f * random.nextFloat())
                val x = (found[from * 2] + cos(angle) * away).mod(width)
                val y = (found[from * 2 + 1] + sin(angle) * away).mod(height)
                if (free(x, y)) {
                    add(x, y)
                    placed = true
                    break
                }
            }
            if (!placed) {
                open[slot] = open.last()
                open.removeAt(open.lastIndex)
            }
        }
        return found.toFloatArray()
    }

    private companion object {
        const val SEED = 0x49534C41
    }
}

private val permutation = IntArray(512).also { table ->
    var state = 0x6d2b79f5
    for (i in 0 until 256) {
        state = 1664525 * state + 1013904223
        table[i] = state ushr 24
        table[i + 256] = table[i]
    }
}

private fun slope(hash: Int, x: Float, y: Float): Float {
    val h = hash and 7
    val u = if (h < 4) x else y
    val v = if (h < 4) y else x
    return (if (h and 1 != 0) -u else u) + (if (h and 2 != 0) -2f * v else 2f * v)
}

private fun ease(t: Float) = t * t * t * (t * (t * 6f - 15f) + 10f)

/** Perlin's noise. */
private fun noise(x: Float, y: Float): Float {
    val cellX = floor(x).toInt()
    val cellY = floor(y).toInt()
    val ix = cellX and 255
    val iy = cellY and 255
    val inX = x - cellX
    val inY = y - cellY
    val left = permutation[ix]
    val right = permutation[ix + 1]
    val u = ease(inX)
    val a = slope(permutation[left + iy], inX, inY)
    val b = slope(permutation[right + iy], inX - 1f, inY)
    val c = slope(permutation[left + iy + 1], inX, inY - 1f)
    val d = slope(permutation[right + iy + 1], inX - 1f, inY - 1f)
    val top = a + u * (b - a)
    val bottom = c + u * (d - c)
    return top + ease(inY) * (bottom - top)
}

private fun layered(x: Float, y: Float) = noise(x, y) * 0.7f + noise(x * 2.02f + 1.2f, y * 2.02f + 1.2f) * 0.3f

/**
 * Which way the dots are pushed: a current that turns around itself, so that they never pile up. It is worked out on a
 * grid, [STEPS] to a unit of the noise, and read between its knots: the noise changes too slowly to tell, and working it
 * out for each dot took most of a frame.
 */
private class Current {
    var x = 0f
        private set
    var y = 0f
        private set

    /** Where the current gathers what it carries: over 0 thick, under it bare. */
    var thick = 0f
        private set

    private var columns = 0
    private var rows = 0
    private var firstColumn = 0
    private var firstRow = 0
    private var height = FloatArray(0)
    private var pushX = FloatArray(0)
    private var pushY = FloatArray(0)
    private var drifts = FloatArray(0)

    /** The current at [seconds] over a place of the screen, in dp. */
    fun move(seconds: Float, left: Float, top: Float, wide: Float, tall: Float) {
        firstColumn = floor(left * KNOTS).toInt()
        firstRow = floor(top * KNOTS).toInt()
        columns = ceil(wide * KNOTS).toInt() + 3
        rows = ceil(tall * KNOTS).toInt() + 3
        // A unit more on each side, for the slope at the edges
        val around = columns + STEPS * 2
        val high = rows + STEPS * 2
        if (height.size < around * high) height = FloatArray(around * high)
        if (pushX.size < columns * rows) {
            pushX = FloatArray(columns * rows)
            pushY = FloatArray(columns * rows)
            drifts = FloatArray(columns * rows)
        }
        for (row in 0 until high) for (column in 0 until around) {
            height[row * around + column] = layered((firstColumn + column - STEPS).toFloat() / STEPS, (firstRow + row - STEPS).toFloat() / STEPS + seconds * 0.4f)
        }
        for (row in 0 until rows) for (column in 0 until columns) {
            val here = (row + STEPS) * around + column + STEPS
            val dx = (height[here + STEPS] - height[here - STEPS]) * 0.5f
            val dy = (height[here + STEPS * around] - height[here - STEPS * around]) * 0.5f
            val knot = row * columns + column
            pushX[knot] = dy * 2.2f + height[here] * 0.6f
            pushY[knot] = -dx * 2.2f + noise((firstColumn + column).toFloat() / STEPS + 13.5f, (firstRow + row).toFloat() / STEPS - seconds * 0.3f) * 0.6f
            drifts[knot] = noise((firstColumn + column).toFloat() / STEPS * 1.7f + 40f + seconds * 0.12f, (firstRow + row).toFloat() / STEPS * 1.7f + 7f)
        }
    }

    /** Puts in [x] and [y] the push at a place in dp, inside of what was given to [move]. */
    fun at(left: Float, top: Float) {
        val across = left * KNOTS - firstColumn
        val down = top * KNOTS - firstRow
        val column = across.toInt().coerceIn(0, columns - 2)
        val row = down.toInt().coerceIn(0, rows - 2)
        val u = across - column
        val v = down - row
        val knot = row * columns + column
        x = between(pushX, knot, u, v)
        y = between(pushY, knot, u, v)
        thick = between(drifts, knot, u, v)
    }

    private fun between(values: FloatArray, knot: Int, u: Float, v: Float): Float {
        val top = values[knot] + u * (values[knot + 1] - values[knot])
        val bottom = values[knot + columns] + u * (values[knot + columns + 1] - values[knot + columns])
        return top + v * (bottom - top)
    }

    private companion object {
        /** Units of the noise in a dp, as in the original. */
        const val SCALE = 0.012f
        const val STEPS = 5
        const val KNOTS = SCALE * STEPS
    }
}
