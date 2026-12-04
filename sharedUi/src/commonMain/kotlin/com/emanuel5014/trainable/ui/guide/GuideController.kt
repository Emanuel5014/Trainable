package com.emanuel5014.trainable.ui.guide

import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.geometry.Rect
import com.emanuel5014.trainable.data.repository.UserPreferencesRepository
import com.emanuel5014.trainable.domain.guide.FirstStep
import com.emanuel5014.trainable.domain.guide.FirstSteps
import com.emanuel5014.trainable.domain.guide.GuideFacts
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Where a first step sends the user; each platform's navigation carries it out. */
enum class GuideDestination { Routines, History, Settings }

/**
 * The newcomer's guide: which tips are still to read and where their elements are on screen, and how far the
 * "first steps" card has come. One for the whole app, handed down by [LocalGuide].
 */
class GuideController(
    private val preferences: UserPreferencesRepository,
    facts: Flow<GuideFacts>,
    private val scope: CoroutineScope
) {
    val tipsEnabled: StateFlow<Boolean> = preferences.guideTipsEnabled.stateIn(scope, SharingStarted.Eagerly, false)
    val firstStepsEnabled: StateFlow<Boolean> =
        preferences.guideFirstStepsEnabled.stateIn(scope, SharingStarted.Eagerly, false)
    val seenTips: StateFlow<Set<String>> = preferences.guideSeenTips.stateIn(scope, SharingStarted.Eagerly, emptySet())

    /** The steps done so far; null until the data is read, so the card never shows a count it then corrects. */
    val stepsDone: StateFlow<Set<FirstStep>?> = combine(
        facts, preferences.guideDoneSteps, preferences.autoBackupEnabled, preferences.nextcloudAutoBackupEnabled
    ) { known, marked, localBackup, cloudBackup ->
        FirstSteps.done(known, marked, backupOn = localBackup || cloudBackup)
    }.stateIn(scope, SharingStarted.Eagerly, null)

    /** Set by the platform's navigation: the tabs and the Settings screen are its to open. */
    var navigate: (GuideDestination) -> Unit = {}

    /** Elements with a tip still to read that are on screen now, with their bounds in the window. */
    internal val anchors = mutableStateMapOf<GuideTip, Rect>()

    /** What lies over the screens (the navigation bar): an element under it is not really in sight. */
    internal val covers = mutableStateMapOf<String, Rect>()

    /** Elements that are part of a cover themselves, like the button next to the navigation bar. */
    private val onCover = mutableSetOf<GuideTip>()

    /** Tips read on each screen since it came on screen: after [TIPS_PER_VISIT] the rest wait for the next visit. */
    private val told = mutableStateMapOf<GuideScreen, Int>()

    internal fun place(tip: GuideTip, bounds: Rect, onCover: Boolean = false) {
        if (onCover) this.onCover.add(tip) else this.onCover.remove(tip)
        if (anchors[tip] != bounds) anchors[tip] = bounds
    }

    internal fun remove(tip: GuideTip) {
        anchors.remove(tip)
    }

    private fun isCovered(tip: GuideTip): Boolean {
        if (tip in onCover) return false
        val spot = anchors[tip] ?: return false
        return covers.values.any { cover ->
            val shared = cover.intersect(spot)
            shared.width > 0f && shared.height > 0f && shared.width * shared.height > spot.width * spot.height * COVERED_SHARE
        }
    }

    /** The tip to show: the first unread one, in the order of [GuideTip], whose element is on screen. */
    internal fun candidate(seen: Set<String>): GuideTip? =
        GuideTip.entries.firstOrNull {
            it.id !in seen && it in anchors && (told[it.screen] ?: 0) < TIPS_PER_VISIT && !isCovered(it)
        }

    /** Screens with no element on screen any more start a new visit the next time. */
    internal fun forgetAbsent(present: Set<GuideScreen>) {
        told.keys.filter { it !in present }.forEach { told.remove(it) }
    }

    /** The tip on screen now, kept by the host. */
    internal var showing: GuideTip? = null

    /** The element of a tip was touched: if its tip is the one on screen it has done its job. */
    internal fun used(tip: GuideTip) {
        if (showing == tip) gotIt(tip)
    }

    fun gotIt(tip: GuideTip) {
        told[tip.screen] = (told[tip.screen] ?: 0) + 1
        anchors.remove(tip)
        scope.launch { preferences.markGuideTipSeen(tip.id) }
    }

    fun setTipsEnabled(enabled: Boolean) {
        scope.launch { preferences.setGuideTipsEnabled(enabled) }
    }

    fun setFirstStepsEnabled(enabled: Boolean) {
        scope.launch { preferences.setGuideFirstStepsEnabled(enabled) }
    }

    /** A step that leaves no trace in the data (History looked at, a backup made by hand). */
    fun markStep(step: FirstStep) {
        if (!firstStepsEnabled.value || stepsDone.value?.contains(step) == true) return
        scope.launch { preferences.markGuideStepDone(step.id) }
    }

    fun restart() {
        told.clear()
        scope.launch { preferences.restartGuide() }
    }

    companion object {
        const val TIPS_PER_VISIT = 3

        /** How much of an element a cover may hide before its tip waits. */
        private const val COVERED_SHARE = 0.1f
    }
}

/** The app's guide; null where none is provided (previews, the setup), and then nothing of it is drawn. */
val LocalGuide = compositionLocalOf<GuideController?> { null }
