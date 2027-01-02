package com.emanuel5014.trainable.ui.redesign

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import org.jetbrains.skia.ColorAlphaType
import org.jetbrains.skia.ColorSpace
import org.jetbrains.skia.ColorType
import org.jetbrains.skia.Image
import org.jetbrains.skia.ImageInfo

internal actual fun imageBitmapOf(pixels: IntArray, width: Int, height: Int): ImageBitmap {
    val bytes = ByteArray(pixels.size * 4)
    pixels.forEachIndexed { i, point ->
        bytes[i * 4] = point.toByte()
        bytes[i * 4 + 1] = (point ushr 8).toByte()
        bytes[i * 4 + 2] = (point ushr 16).toByte()
        bytes[i * 4 + 3] = (point ushr 24).toByte()
    }
    return Image.makeRaster(ImageInfo(width, height, ColorType.BGRA_8888, ColorAlphaType.OPAQUE, ColorSpace.sRGB), bytes, width * 4).toComposeImageBitmap()
}
