package com.emanuel5014.trainable.ui.music

import com.materialkolor.hct.Hct
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sqrt

/** A colour of a cover: how much of it is of that colour (0..1), and where that is, from its left (0) to its right (1). */
internal class CoverTint(val argb: Int, val share: Float, val x: Float)

/**
 * The colours one would name looking at a cover. The theme colours of a photo are another thing: those are picked to be
 * vivid and far from each other, and may be of a detail nobody sees. Here a colour counts for the room it takes, a
 * little more when it is vivid, and none is made up: a cover in one colour gives one, a black and white one a grey.
 */
internal object CoverPalette {
    /** The colours of the picture in [pixels], rows of [width], best first. Never empty unless the picture is. */
    fun of(pixels: IntArray, width: Int): List<CoverTint> {
        if (pixels.isEmpty() || width <= 0) return emptyList()
        // Pixels of nearly the same colour at once: how many, their sum and where they are
        val bins = HashMap<Int, Bin>()
        for (i in pixels.indices) bins.getOrPut((pixels[i] shr 4) and 0x0F0F0F) { Bin() }.add(pixels[i], (i % width + 0.5f) / width)
        val groups = grouped(bins.values.sortedByDescending { it.count })
        val tints = groups.filter { it.count > 0 }.map { CoverTint(it.lab.argb(), it.count.toFloat() / pixels.size, (it.across / it.count).toFloat()) }
        val coloured = tints.filter { it.share >= SEEN && isColour(it.argb) }
        // Colours that are hardly there do not speak for a cover of greys
        if (coloured.sumOf { it.share.toDouble() } < ENOUGH) return listOf(tints.maxBy { it.share * greyWeight(it.argb) })
        val sorted = coloured.sortedByDescending { weight(it) }
        return sorted.filter { weight(it) >= weight(sorted.first()) * BESIDE }.take(MOST)
    }

    /** How much a colour is noticed: the room it takes, and up to twice as much when it is vivid and neither black nor white. */
    fun weight(tint: CoverTint): Float {
        val hct = Hct.fromInt(tint.argb)
        val vivid = min(hct.chroma / 60.0, 1.0).toFloat()
        val clear = min(min((hct.tone - 5.0) / 25.0, (100.0 - hct.tone) / 12.0), 1.0).coerceAtLeast(0.1).toFloat()
        return tint.share * (0.35f + 0.65f * vivid) * clear
    }

    /** Whether it is seen as a colour: the darker or the lighter it is, the more of it that takes. */
    private fun isColour(argb: Int): Boolean {
        val hct = Hct.fromInt(argb)
        return hct.tone in 8.0..97.0 && hct.chroma >= if (hct.tone < 20.0 || hct.tone > 92.0) 14.0 else 9.0
    }

    /** Of a cover of greys, rather the one in the middle than the black around it. */
    private fun greyWeight(argb: Int) = if (Hct.fromInt(argb).tone in 15.0..95.0) 1f else 0.35f

    /** The shades of one colour together: a sky is one blue, not five. */
    private fun grouped(bins: List<Bin>): List<Group> {
        val groups = ArrayList<Group>()
        bins.forEach { bin -> if (groups.none { it.lab.away(bin.lab) < ALIKE }) groups += Group(bin.lab) }
        // Each goes to the nearest, and the groups to the middle of what they got, until they settle
        repeat(ROUNDS) {
            groups.forEach { it.clear() }
            bins.forEach { bin -> groups.minBy { it.lab.away(bin.lab) }.take(bin) }
            groups.forEach { it.settle() }
        }
        return groups
    }

    private class Bin {
        private var red = 0
        private var green = 0
        private var blue = 0
        var count = 0
            private set
        var across = 0.0
            private set
        val lab by lazy { Lab.of((red / count shl 16) or (green / count shl 8) or (blue / count)) }

        fun add(argb: Int, x: Float) {
            red += (argb shr 16) and 0xFF
            green += (argb shr 8) and 0xFF
            blue += argb and 0xFF
            across += x
            count++
        }
    }

    private class Group(var lab: Lab) {
        var count = 0
            private set
        var across = 0.0
            private set
        private var l = 0.0
        private var a = 0.0
        private var b = 0.0

        fun clear() {
            count = 0
            across = 0.0
            l = 0.0
            a = 0.0
            b = 0.0
        }

        fun take(bin: Bin) {
            count += bin.count
            across += bin.across
            l += bin.lab.l * bin.count
            a += bin.lab.a * bin.count
            b += bin.lab.b * bin.count
        }

        fun settle() {
            if (count > 0) lab = Lab((l / count).toFloat(), (a / count).toFloat(), (b / count).toFloat())
        }
    }

    private const val ROUNDS = 4
    private const val MOST = 4

    /** Nearer than this two shades are one colour. */
    private const val ALIKE = 17f

    /** The least room for a colour to be seen at all, and for all of them to make a cover a coloured one. */
    private const val SEEN = 0.02f
    private const val ENOUGH = 0.05

    /** Next to the first colour, one that is noticed less than this much of it is left out. */
    private const val BESIDE = 0.1f
}

/** A colour where distances are as the eye sees them (Oklab, a hundred from black to white). */
private class Lab(val l: Float, val a: Float, val b: Float) {
    /** Light and dark of one hue are nearer than two hues are. */
    fun away(other: Lab): Float {
        val dl = (l - other.l) * 0.42f
        val da = (a - other.a) * 2.2f
        val db = (b - other.b) * 2.2f
        return sqrt(dl * dl + da * da + db * db)
    }

    fun argb(): Int {
        val l1 = (l + 0.3963377774f * a + 0.2158037573f * b) / 100f
        val m1 = (l - 0.1055613458f * a - 0.0638541728f * b) / 100f
        val s1 = (l - 0.0894841775f * a - 1.2914855480f * b) / 100f
        val l3 = l1 * l1 * l1
        val m3 = m1 * m1 * m1
        val s3 = s1 * s1 * s1
        fun channel(linear: Float): Int {
            val c = linear.coerceIn(0f, 1f)
            return ((if (c <= 0.0031308f) c * 12.92f else 1.055f * c.pow(1 / 2.4f) - 0.055f) * 255f + 0.5f).toInt().coerceIn(0, 255)
        }
        val red = channel(4.0767416621f * l3 - 3.3077115913f * m3 + 0.2309699292f * s3)
        val green = channel(-1.2684380046f * l3 + 2.6097574011f * m3 - 0.3413193965f * s3)
        val blue = channel(-0.0041960863f * l3 - 0.7034186147f * m3 + 1.7076147010f * s3)
        return (0xFF shl 24) or (red shl 16) or (green shl 8) or blue
    }

    companion object {
        private val linear = FloatArray(256) { i -> (i / 255f).let { if (it <= 0.04045f) it / 12.92f else ((it + 0.055f) / 1.055f).pow(2.4f) } }

        fun of(argb: Int): Lab {
            val r = linear[(argb shr 16) and 0xFF]
            val g = linear[(argb shr 8) and 0xFF]
            val b = linear[argb and 0xFF]
            val l = root(0.4122214708f * r + 0.5363325363f * g + 0.0514459929f * b)
            val m = root(0.2119034982f * r + 0.6806995451f * g + 0.1073969566f * b)
            val s = root(0.0883024619f * r + 0.2817188376f * g + 0.6299787005f * b)
            return Lab(
                100f * (0.2104542553f * l + 0.7936177850f * m - 0.0040720468f * s),
                100f * (1.9779984951f * l - 2.4285922050f * m + 0.4505937099f * s),
                100f * (0.0259040371f * l + 0.7827717662f * m - 0.8086757660f * s)
            )
        }

        private fun root(value: Float) = max(value, 0f).pow(1f / 3f)
    }
}

/**
 * Which of the [tints] each of [count] lights in a row takes: the more room a colour has in the cover the more lights it
 * gets, and they stand in the order the colours have in it, left to right.
 */
internal fun lightsOf(tints: List<CoverTint>, count: Int): List<CoverTint> {
    if (tints.isEmpty()) return emptyList()
    val kept = tints.take(count)
    val given = IntArray(kept.size) { 1 }
    // The next light goes to whoever has the most room for each it already has
    repeat(count - kept.size) {
        val next = kept.indices.maxBy { CoverPalette.weight(kept[it]) / (given[it] + 0.5f) }
        given[next]++
    }
    return kept.indices.sortedBy { kept[it].x }.flatMap { i -> List(given[i]) { kept[i] } }
}
