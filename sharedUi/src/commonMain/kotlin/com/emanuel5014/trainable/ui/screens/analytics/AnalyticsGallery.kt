package com.emanuel5014.trainable.ui.screens.analytics

/** The charts the "New chart" sheet offers, in its order. */
enum class GalleryWidget { Calendar, BodyWeight, CategoryVolume, Volume, ProgressCards, ExerciseChart, PeriodComparison }

/** [presentKey] = list key of the widget already on screen (single-instance types only); null = addable. */
data class GalleryEntry(val type: GalleryWidget, val presentKey: String?)

const val KEY_HEADER = "header"
const val KEY_STRENGTH = "strength"
const val KEY_MUSCLES = "muscles"
const val KEY_TRENDS = "trends"
const val KEY_ONE_REP_MAXES = "one_rep_maxes"
const val KEY_STATS = "stats"
const val KEY_CHARTS = "charts"
const val KEY_PROGRESS_CARDS = "progress_cards"

/** The parts of the page that are there only when they have something to say. */
data class AnalyticsParts(
    val muscles: Boolean = false,
    val trends: Boolean = false,
    val oneRepMaxes: Boolean = false,
    val stats: Boolean = false,
    val progressCards: Boolean = false
)

/** Always one entry per [GalleryWidget], in enum order. Volume and ExerciseChart can be added many times. */
fun galleryEntries(widgets: List<AnalyticsWidget>, showProgressCards: Boolean): List<GalleryEntry> {
    fun idOf(predicate: (AnalyticsWidget) -> Boolean) = widgets.firstOrNull(predicate)?.id
    return GalleryWidget.entries.map { type ->
        val presentKey = when (type) {
            GalleryWidget.Calendar -> idOf { it is AnalyticsWidget.Calendar }
            GalleryWidget.BodyWeight -> idOf { it is AnalyticsWidget.BodyWeight }
            GalleryWidget.CategoryVolume -> idOf { it is AnalyticsWidget.CategoryVolume }
            GalleryWidget.PeriodComparison -> idOf { it is AnalyticsWidget.TimePeriodComparison }
            GalleryWidget.ProgressCards -> KEY_PROGRESS_CARDS.takeIf { showProgressCards }
            GalleryWidget.Volume, GalleryWidget.ExerciseChart -> null
        }
        GalleryEntry(type, presentKey)
    }
}

/**
 * Keys of the page's list, in order: what the app puts there, then the title of the user's own charts and the charts.
 * AnalyticsContent emits its items in this same order; the index of a key here is its list index.
 */
fun analyticsListKeys(parts: AnalyticsParts, widgetIds: List<String>): List<String> = buildList {
    add(KEY_HEADER)
    add(KEY_STRENGTH)
    if (parts.muscles) add(KEY_MUSCLES)
    if (parts.trends) add(KEY_TRENDS)
    if (parts.oneRepMaxes) add(KEY_ONE_REP_MAXES)
    if (parts.stats) add(KEY_STATS)
    add(KEY_CHARTS)
    if (parts.progressCards) add(KEY_PROGRESS_CARDS)
    addAll(widgetIds)
}

/**
 * After an add, scroll to the newest widget only when the list really grew from [sizeAtAdd]
 * (an add can be refused, e.g. a merged exercise: then nothing must jump later on a removal).
 */
fun shouldScrollToNewWidget(sizeAtAdd: Int?, currentSize: Int): Boolean =
    sizeAtAdd != null && currentSize > sizeAtAdd
