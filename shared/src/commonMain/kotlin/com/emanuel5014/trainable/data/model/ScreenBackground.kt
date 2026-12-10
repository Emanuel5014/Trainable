package com.emanuel5014.trainable.data.model

import androidx.compose.runtime.Immutable

/**
 * What is drawn behind the redesigned screens, in the theme's own colours: the big logo, a pattern of sport
 * icons, soft bands of colour, or nothing. The glass cards frost it.
 */
enum class ScreenBackgroundStyle(val id: Int) {
    Logo(0),
    Pattern(1),
    Aurora(2),
    None(3);

    companion object {
        val Default = Logo
        fun fromId(id: Int?): ScreenBackgroundStyle = entries.firstOrNull { it.id == id } ?: Default
    }
}

/** The background of the redesigned screens and how strong its colours are (0 barely there, 1 full). */
@Immutable
data class ScreenBackground(
    val style: ScreenBackgroundStyle = ScreenBackgroundStyle.Default,
    val intensity: Float = DEFAULT_INTENSITY
) {
    companion object {
        const val DEFAULT_INTENSITY = 0.6f
    }
}
