package com.emanuel5014.trainable.ui.redesign

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shader
import androidx.compose.ui.graphics.asComposeShader
import androidx.compose.ui.graphics.asSkiaBitmap
import org.jetbrains.skia.FilterMipmap
import org.jetbrains.skia.FilterMode
import org.jetbrains.skia.FilterTileMode
import org.jetbrains.skia.Image
import org.jetbrains.skia.MipmapMode
import org.jetbrains.skia.RuntimeEffect
import org.jetbrains.skia.RuntimeShaderBuilder

internal actual val canShade: Boolean = true

internal actual class PageShader actual constructor(code: String) {
    private val program = RuntimeShaderBuilder(RuntimeEffect.makeForShader(code))
    private var last: ImageBitmap? = null
    private var lastShader: org.jetbrains.skia.Shader? = null

    actual fun set(name: String, vararg values: Float) = when (values.size) {
        1 -> program.uniform(name, values[0])
        2 -> program.uniform(name, values[0], values[1])
        3 -> program.uniform(name, values[0], values[1], values[2])
        4 -> program.uniform(name, values[0], values[1], values[2], values[3])
        else -> program.uniform(name, values)
    }

    actual fun read(name: String, picture: ImageBitmap) {
        val shader = lastShader?.takeIf { last === picture }
            ?: Image.makeFromBitmap(picture.asSkiaBitmap())
                .makeShader(FilterTileMode.CLAMP, FilterTileMode.CLAMP, FilterMipmap(FilterMode.LINEAR, MipmapMode.NONE))
                .also {
                    last = picture
                    lastShader = it
                }
        program.child(name, shader)
    }

    actual fun shader(): Shader = program.makeShader().asComposeShader()
}
