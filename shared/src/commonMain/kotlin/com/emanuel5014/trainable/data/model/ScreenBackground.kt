package com.emanuel5014.trainable.data.model

import androidx.compose.runtime.Immutable

/**
 * What is drawn behind the redesigned screens: the big logo in the theme's colours, a photo of the user's, or
 * nothing. The glass cards frost it. Ids 1 and 2 were the sport-icons pattern and the aurora, now gone: a stored
 * one reads as the default.
 */
enum class ScreenBackgroundStyle(val id: Int) {
    Logo(0),
    None(3),
    Photo(4);

    companion object {
        val Default = Logo
        fun fromId(id: Int?): ScreenBackgroundStyle = entries.firstOrNull { it.id == id } ?: Default
    }
}

/**
 * The background of the redesigned screens and how strong it is (0 barely there, 1 full). [photo] changes each
 * time the user picks a new photo (0 = none yet); the photo itself is a file the app keeps.
 */
@Immutable
data class ScreenBackground(
    val style: ScreenBackgroundStyle = ScreenBackgroundStyle.Default,
    val intensity: Float = DEFAULT_INTENSITY,
    val photo: Long = 0L
) {
    companion object {
        const val DEFAULT_INTENSITY = 0.6f
    }
}
