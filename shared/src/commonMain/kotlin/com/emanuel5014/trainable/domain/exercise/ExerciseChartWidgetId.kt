package com.emanuel5014.trainable.domain.exercise

/**
 * The id of an exercise chart of the analytics tab, saved in the order of the widgets: `exercise_<id>_<range>_<suffix>`,
 * then `_<equipment>` ([EquipmentFilter.token]) when the chart shows the sets of some equipment only. Ids saved before
 * the equipment existed have no last part and show every set.
 */
object ExerciseChartWidgetId {
    private const val PREFIX = "exercise_"

    fun equipmentOf(widgetId: String): EquipmentFilter =
        if (!widgetId.startsWith(PREFIX)) EquipmentFilter.All
        else EquipmentFilter.fromToken(widgetId.split("_").getOrNull(4))

    /** [widgetId] showing [equipment]; every set ([EquipmentFilter.All]) drops the last part. */
    fun withEquipment(widgetId: String, equipment: EquipmentFilter, newSuffix: () -> String): String {
        val parts = widgetId.split("_")
        if (parts.size < 3 || parts[0] != "exercise") return widgetId
        val base = listOf(parts[0], parts[1], parts[2], parts.getOrNull(3) ?: newSuffix())
        return (if (equipment == EquipmentFilter.All) base else base + equipment.token).joinToString("_")
    }

    /** [widgetId] over [rangeName], keeping its suffix and its equipment. */
    fun withRange(widgetId: String, rangeName: String, newSuffix: () -> String): String {
        val parts = widgetId.split("_")
        val base = listOf("exercise", parts[1], rangeName, parts.getOrNull(3) ?: newSuffix())
        return (base + listOfNotNull(parts.getOrNull(4))).joinToString("_")
    }
}
