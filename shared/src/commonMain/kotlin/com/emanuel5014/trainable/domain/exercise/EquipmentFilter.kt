package com.emanuel5014.trainable.domain.exercise

/**
 * Which sets of an exercise a record, a chart or a history is made of, by the specific cable or machine they were done
 * on (see the exercise_equipment table).
 */
sealed interface EquipmentFilter {
    /** Every set, on whatever equipment. */
    data object All : EquipmentFilter

    /** The sets done on no specific equipment (also those of a deleted one). */
    data object None : EquipmentFilter

    /** The sets done on one piece of equipment. */
    data class Item(val id: Int) : EquipmentFilter

    /** The filter as a short word kept in a saved setting ("all", "none", "eq12"). */
    val token: String
        get() = when (this) {
            All -> TOKEN_ALL
            None -> TOKEN_NONE
            is Item -> "$TOKEN_ITEM$id"
        }

    /** As the SQL of the analytics reads it: 0 all, 1 none, 2 one piece of equipment ([sqlEquipmentId]). */
    val sqlMode: Int
        get() = when (this) {
            All -> 0
            None -> 1
            is Item -> 2
        }

    val sqlEquipmentId: Int get() = (this as? Item)?.id ?: -1

    companion object {
        private const val TOKEN_ALL = "all"
        private const val TOKEN_NONE = "none"
        private const val TOKEN_ITEM = "eq"

        /** Reads [token]; anything else (an old setting without one) is [All]. */
        fun fromToken(token: String?): EquipmentFilter = when {
            token == TOKEN_NONE -> None
            token != null && token.startsWith(TOKEN_ITEM) -> token.removePrefix(TOKEN_ITEM).toIntOrNull()?.let { Item(it) } ?: All
            else -> All
        }
    }
}
