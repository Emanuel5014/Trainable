package com.emanuel5014.trainable.ui.components.shared

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

/** The geometry of the photo editor: a frame that stays still in the middle, and the photo zoomed, moved and turned under it. */
object CropMath {
    /** Between the frame and the edges of the editor. */
    private const val MARGIN = 32f

    /** The photo's size at zoom 1: as large as fits in the editor. */
    fun fit(width: Int, height: Int, container: Size): Size {
        val aspect = width.toFloat() / height
        return if (aspect > container.width / container.height) Size(container.width, container.width / aspect)
        else Size(container.height * aspect, container.height)
    }

    /** The frame of [ratio] (width over height), as large as fits; without one it takes all the room. */
    fun frame(ratio: Float?, container: Size): Rect {
        val maxW = (container.width - 2 * MARGIN).coerceAtLeast(1f)
        val maxH = (container.height - 2 * MARGIN).coerceAtLeast(1f)
        val shape = ratio ?: (maxW / maxH)
        val wide = maxW / shape <= maxH
        val w = if (wide) maxW else maxH * shape
        val h = if (wide) maxW / shape else maxH
        val left = (container.width - w) / 2f
        val top = (container.height - h) / 2f
        return Rect(left, top, left + w, top + h)
    }

    /**
     * The nearest zoom and place to [scale] and [offset] at which a photo of [base] turned by [degrees] covers the whole
     * [crop]: zoomed no less than what covers it, moved no further than its edges.
     */
    fun filled(base: Size, crop: Rect, container: Size, scale: Float, offset: Offset, degrees: Float): Pair<Float, Offset> {
        val angle = degrees * PI.toFloat() / 180f
        val cosA = cos(angle)
        val sinA = sin(angle)
        // The crop seen from the photo (turned back by the angle) and the box around it
        val boxW = crop.width * abs(cosA) + crop.height * abs(sinA)
        val boxH = crop.width * abs(sinA) + crop.height * abs(cosA)
        val zoom = max(scale, max(boxW / base.width, boxH / base.height))
        // Zoomed just as much as it needs, rounding can leave a hair less than nothing: no room to move, not a range upside down
        val slackX = ((base.width * zoom - boxW) / 2f).coerceAtLeast(0f)
        val slackY = ((base.height * zoom - boxH) / 2f).coerceAtLeast(0f)
        // Where the crop's centre is from the photo's centre, on screen and then along the photo's own axes
        val middle = crop.center - Offset(container.width / 2f, container.height / 2f)
        val onScreen = middle - offset
        val alongX = (onScreen.x * cosA + onScreen.y * sinA).coerceIn(-slackX, slackX)
        val alongY = (-onScreen.x * sinA + onScreen.y * cosA).coerceIn(-slackY, slackY)
        return zoom to middle - Offset(alongX * cosA - alongY * sinA, alongX * sinA + alongY * cosA)
    }
}
