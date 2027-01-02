package com.emanuel5014.trainable.data.model

/** How strong the theme's colours glow behind a workout, as a part of the most they can. */
object WorkoutGlow {
    /** Under this there is nothing to be seen: without a glow it is switched off instead. */
    const val MIN_INTENSITY = 0.1f
    const val DEFAULT_INTENSITY = 0.6f

    fun intensity(stored: Float?): Float = (stored ?: DEFAULT_INTENSITY).coerceIn(MIN_INTENSITY, 1f)
}
