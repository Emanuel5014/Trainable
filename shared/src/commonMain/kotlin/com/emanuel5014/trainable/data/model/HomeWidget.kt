package com.emanuel5014.trainable.data.model

/**
 * The small statistics widgets. Each one sits in a single place: on the Dashboard when the user put it there,
 * otherwise in Statistics. [key] is what the preference and the backups store.
 */
enum class HomeWidget(val key: String) {
    /** Kilograms lifted per week, the last 7 weeks. */
    Volume("volume"),

    /** The best weight of the most trained exercise, workout by workout. */
    Record("record"),

    /** How long the last 7 workouts lasted. */
    Duration("duration"),

    /** Workouts per week, the last 7 weeks. */
    Frequency("frequency");

    companion object {
        /** On the Dashboard until the user changes it, as in the design. */
        val DefaultHome: List<HomeWidget> = listOf(Volume, Record)

        /** The widgets of a stored list, in its order; unknown keys are skipped, null means never chosen. */
        fun decode(stored: String?): List<HomeWidget> {
            if (stored == null) return DefaultHome
            return stored.split(',').mapNotNull { key -> entries.firstOrNull { it.key == key.trim() } }.distinct()
        }

        fun encode(widgets: List<HomeWidget>): String = widgets.distinct().joinToString(",") { it.key }
    }
}
