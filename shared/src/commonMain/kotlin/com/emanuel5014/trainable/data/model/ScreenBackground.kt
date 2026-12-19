package com.emanuel5014.trainable.data.model

import androidx.compose.runtime.Immutable

/**
 * What is drawn behind the redesigned screens: nothing, as the app was designed, the big logo in the theme's colours
 * or a photo of the user's. The cards frost it. Ids 1 and 2 were the sport-icons pattern and the aurora, now gone: whoever
 * has one stored wanted a drawing, and gets the logo.
 */
enum class ScreenBackgroundStyle(val id: Int) {
    Logo(0),
    None(3),
    Photo(4);

    companion object {
        val Default = None
        fun fromId(id: Int?): ScreenBackgroundStyle = if (id == null) Default else entries.firstOrNull { it.id == id } ?: Logo
    }
}

/**
 * The background of the redesigned screens: how strong it is (0 barely there, 1 full) and how much [blur] it has (0
 * sharp). [photo] changes each time the user picks a new photo (0 = none yet); the photo itself is a file the app keeps.
 */
@Immutable
data class ScreenBackground(
    val style: ScreenBackgroundStyle = ScreenBackgroundStyle.Default,
    val intensity: Float = DEFAULT_INTENSITY,
    val photo: Long = 0L,
    val blur: Float = DEFAULT_BLUR
) {
    companion object {
        const val DEFAULT_INTENSITY = 0.6f
        const val DEFAULT_BLUR = 0f
    }
}
