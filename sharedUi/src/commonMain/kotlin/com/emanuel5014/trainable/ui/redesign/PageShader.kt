package com.emanuel5014.trainable.ui.redesign

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shader

/** Whether the system draws with shaders of our own: Android only from 13, always on iOS (Skia). */
internal expect val canShade: Boolean

/**
 * A small program in Skia's language that gives each point its colour. One of them serves every surface: [set] what it
 * needs, then draw with [shader] at once. Main thread only, and only where [canShade].
 */
internal expect class PageShader(code: String) {
    fun set(name: String, vararg values: Float)

    /** The [picture] read by the program, smooth between its points and going on past its edges. */
    fun read(name: String, picture: ImageBitmap)

    fun shader(): Shader
}
