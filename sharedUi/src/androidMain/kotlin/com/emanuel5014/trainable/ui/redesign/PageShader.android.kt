package com.emanuel5014.trainable.ui.redesign

import android.annotation.SuppressLint
import android.graphics.BitmapShader
import android.graphics.RuntimeShader
import android.os.Build
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shader
import androidx.compose.ui.graphics.asAndroidBitmap

internal actual val canShade: Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

@SuppressLint("NewApi") // Made only where canShade
internal actual class PageShader actual constructor(code: String) {
    private val program = RuntimeShader(code)
    private var last: ImageBitmap? = null
    private var lastShader: BitmapShader? = null

    actual fun set(name: String, vararg values: Float) = program.setFloatUniform(name, values)

    actual fun read(name: String, picture: ImageBitmap) {
        val shader = lastShader?.takeIf { last === picture } ?: BitmapShader(
            picture.asAndroidBitmap(), android.graphics.Shader.TileMode.CLAMP, android.graphics.Shader.TileMode.CLAMP
        ).also {
            it.filterMode = BitmapShader.FILTER_MODE_LINEAR
            last = picture
            lastShader = it
        }
        program.setInputShader(name, shader)
    }

    // The canvas takes what is set now: what is set later is for the next drawing
    actual fun shader(): Shader = program
}
