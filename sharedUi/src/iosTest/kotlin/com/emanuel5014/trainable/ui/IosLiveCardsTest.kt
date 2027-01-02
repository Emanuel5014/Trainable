package com.emanuel5014.trainable.ui

import com.emanuel5014.trainable.data.model.AppStyle
import com.emanuel5014.trainable.data.model.RitmoCustom
import com.emanuel5014.trainable.data.model.RitmoPalette
import com.emanuel5014.trainable.data.model.ThemeSettings
import com.emanuel5014.trainable.util.notification.LiveSegment
import com.emanuel5014.trainable.util.notification.WorkoutLiveCard
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import kotlin.test.*

private class RecordingLiveActivities : IosWorkoutLiveActivities {
    val cards = mutableMapOf<String, IosLiveTimer>()
    override fun isAvailable() = true
    override fun update(timer: IosLiveTimer) { cards[timer.kind] = timer }
    override fun cancel(kind: String) { cards.remove(kind) }
    override fun cancelAll() { cards.clear() }
    override fun cancelSession(sessionId: Int) { cards.values.removeAll { it.sessionId == sessionId } }
}

class IosLiveCardsTest {
    private val words = IosLiveCardWords(setOf = "Serie %1\$d di %2\$d", exerciseOf = "Esercizio %1\$d di %2\$d",
        lastTime = "l'ultima volta %1\$d", setOne = "%d serie", setMany = "%d serie", exerciseOne = "%d esercizio",
        exerciseMany = "%d esercizi", setDone = "Serie fatta", rest = "Recupero", restFinished = "Recupero terminato",
        go = "Vai", done = "Fatto", inProgress = "In corso", lastSet = "Ultima serie",
        changeExercise = "Cambio esercizio", end = "Fine", workoutDone = "Allenamento finito")
    private val card = WorkoutLiveCard(sessionId = 7, workoutName = "Push A", startedAtMillis = 1_000_000L,
        exerciseName = "Panca", exerciseNumber = 2, exerciseCount = 6, setNumber = 3, setsInExercise = 4,
        value = "80 kg × 8", nextExerciseName = "Croci", setDoneToken = "1001:3:80.0:8",
        segments = listOf(LiveSegment.DONE, LiveSegment.DONE, LiveSegment.CURRENT, LiveSegment.TODO))
    private fun rest(endsAt: Long = 1_090_000L) = IosLiveTimer(REST_NOTICE, "rest-1", "Rest", "Next: Panca", endsAt, 90,
        sessionId = 7, sessionStartedAtMillis = 1_000_000L, finishedText = "REST OVER")
    private fun composer(target: RecordingLiveActivities) = IosLiveCardComposer(target, { words }, { 1_010_000L })

    @Test fun withoutALiveCardTimerCardsPassStraightThrough() {
        val target = RecordingLiveActivities(); val c = composer(target)
        c.update(rest())
        assertEquals(setOf(REST_NOTICE), target.cards.keys)
        c.cancel(REST_NOTICE)
        assertTrue(target.cards.isEmpty())
    }

    @Test fun aThemeReadOrChangedLaterPaintsTheCardsAlreadyUp() {
        val target = RecordingLiveActivities(); val c = composer(target)
        val before = IosWorkoutLiveActivityBridge.service
        IosWorkoutLiveActivityBridge.service = c
        try {
            val custom = ThemeSettings(appStyle = AppStyle.Ritmo, ritmoPalette = RitmoPalette.Custom,
                ritmoCustom = RitmoCustom(0xFF112233.toInt(), 0xFF445566.toInt(), 0xFFFF2020.toInt()))
            c.showBase(card)
            assertEquals(0L, target.cards.getValue(LIVE_NOTICE).accentArgb)
            runBlocking { IosLiveActivityStyle.follow(flowOf(custom)) }
            assertEquals(0xFFFF2020L, target.cards.getValue(LIVE_NOTICE).accentArgb)
            // A rest takes its colour from the timer: that one changes too
            c.update(rest())
            runBlocking { IosLiveActivityStyle.follow(flowOf(custom.copy(ritmoPalette = RitmoPalette.Lime))) }
            assertEquals(LiveModes.REST, target.cards.getValue(LIVE_NOTICE).liveMode)
            assertEquals(0xFF11AC4DL, target.cards.getValue(LIVE_NOTICE).accentArgb)
            // Without the live card the timer's own is painted, and no other comes up
            c.endBase(7)
            runBlocking { IosLiveActivityStyle.follow(flowOf(custom)) }
            assertEquals(setOf(REST_NOTICE), target.cards.keys)
            assertEquals(0xFFFF2020L, target.cards.getValue(REST_NOTICE).accentArgb)
        } finally {
            IosLiveActivityStyle.accentArgb = 0
            IosWorkoutLiveActivityBridge.service = before
        }
    }

    @Test fun inASetTheCardShowsTheValueAndSetDone() {
        val target = RecordingLiveActivities(); val c = composer(target)
        c.showBase(card)
        val live = target.cards.getValue(LIVE_NOTICE)
        assertEquals(LiveModes.SET, live.liveMode)
        assertEquals("80 kg × 8", live.liveValue)
        // The name and the set are two lines: a long name is not cut by the set's number
        assertEquals("Panca", live.liveTitle)
        assertEquals("Serie 3 di 4", live.liveDetail)
        assertEquals("In corso", live.liveLabel)
        assertEquals("", live.liveNext)
        assertEquals("Esercizio 2 di 6", live.liveSide)
        assertEquals("Push A", live.workoutName)
        assertEquals(listOf(2, 2, 1, 0), live.segments)
        assertEquals(listOf(LIVE_NEXT_ACTION), live.actionKeys); assertEquals(listOf("Serie fatta"), live.actionLabels)
        assertEquals("1001:3:80.0:8", live.nextSetToken)
        assertEquals("3/4", live.compactText)
        assertEquals(1_000_000L, live.workoutStartedAtMillis)
        assertTrue(live.liveUntilMillis > live.workoutStartedAtMillis)
    }

    @Test fun theLiveCardTakesThePlaceOfTheRestCardAndKeepsItsButtons() {
        val target = RecordingLiveActivities(); val c = composer(target)
        c.update(rest())
        c.showBase(card)
        assertFalse(REST_NOTICE in target.cards)
        val live = target.cards.getValue(LIVE_NOTICE)
        assertEquals(LiveModes.REST, live.liveMode)
        assertEquals(REST_NOTICE, live.timerKind); assertEquals("rest-1", live.timerInstanceId)
        assertEquals(1_090_000L, live.endsAtMillis); assertEquals(90, live.totalSeconds)
        assertEquals("REST OVER", live.finishedText)
        assertEquals("Recupero", live.liveLabel); assertEquals("Recupero terminato", live.liveDoneLabel)
        assertEquals("Vai", live.liveGo)
        assertEquals("Panca", live.liveTitle); assertEquals("Serie 3 di 4 · 80 kg × 8", live.liveDetail)
        assertEquals("3/4", live.compactText)
        assertTrue(live.actionKeys.isEmpty())
        // The set travels with the timer: if iOS closes the app, a skipped rest still has a set to go back to
        assertEquals("80 kg × 8", live.setValue); assertEquals("Panca", live.setTitle)
        assertEquals("Serie 3 di 4", live.setDetail); assertEquals("3/4", live.setCompact)
        assertEquals("In corso", live.setLabel)
        // A rest that ends goes back to the set
        c.cancel(REST_NOTICE)
        assertEquals(LiveModes.SET, target.cards.getValue(LIVE_NOTICE).liveMode)
        assertFalse(REST_NOTICE in target.cards)
    }

    @Test fun theFirstSetOfAnExerciseIsAnnouncedAsANewExercise() {
        val target = RecordingLiveActivities(); val c = composer(target)
        c.showBase(card.copy(startsExercise = true, exerciseName = "Croci", exerciseNumber = 3, setNumber = 1,
            setsInExercise = 3, value = "14 kg × 12", nextExerciseName = "Dip",
            segments = listOf(LiveSegment.CURRENT, LiveSegment.TODO, LiveSegment.TODO)))
        c.update(rest())
        val live = target.cards.getValue(LIVE_NOTICE)
        assertEquals("Cambio esercizio", live.liveLabel)
        assertEquals("Croci", live.liveTitle); assertEquals("Serie 1 di 3 · 14 kg × 12", live.liveDetail)
        assertEquals("Esercizio 3 di 6", live.liveSide)
        assertEquals("", live.liveNext)
    }

    @Test fun theVeryFirstRestOfTheWorkoutIsAPlainRest() {
        val target = RecordingLiveActivities(); val c = composer(target)
        c.showBase(card.copy(startsExercise = true, exerciseNumber = 1, setNumber = 1))
        c.update(rest())
        assertEquals("Recupero", target.cards.getValue(LIVE_NOTICE).liveLabel)
    }

    @Test fun theLastSetOfAnExerciseSaysWhatComesNext() {
        val target = RecordingLiveActivities(); val c = composer(target)
        val last = card.copy(setNumber = 4, previousReps = 7,
            segments = listOf(LiveSegment.DONE, LiveSegment.DONE, LiveSegment.DONE, LiveSegment.CURRENT))
        c.showBase(last)
        var live = target.cards.getValue(LIVE_NOTICE)
        assertEquals("Ultima serie", live.liveLabel)
        assertEquals("Croci", live.liveNext); assertFalse(live.liveNextEnd)
        assertEquals("Serie 4 di 4 · l'ultima volta 7", live.liveDetail)
        // The rest before that set already shows it, and the set it goes back to keeps its word
        c.update(rest())
        live = target.cards.getValue(LIVE_NOTICE)
        assertEquals("Recupero", live.liveLabel); assertEquals("Croci", live.liveNext)
        assertEquals("Ultima serie", live.setLabel)
        // With no exercise after it, the bar ends on the end of the workout
        c.cancel(REST_NOTICE)
        c.showBase(last.copy(exerciseNumber = 6, nextExerciseName = null))
        live = target.cards.getValue(LIVE_NOTICE)
        assertEquals("Fine", live.liveNext); assertTrue(live.liveNextEnd)
    }

    @Test fun endingTheLiveCardBringsTheTimerCardsBack() {
        val target = RecordingLiveActivities(); val c = composer(target)
        c.showBase(card)
        c.update(rest())
        c.endBase(7)
        assertFalse(LIVE_NOTICE in target.cards)
        assertEquals("rest-1", target.cards.getValue(REST_NOTICE).instanceId)
        c.endBase(7)
        assertFalse(c.isLive)
    }

    @Test fun anotherWorkoutsEndLeavesTheCard() {
        val target = RecordingLiveActivities(); val c = composer(target)
        c.showBase(card)
        c.endBase(8)
        assertTrue(LIVE_NOTICE in target.cards)
    }

    @Test fun aPressWithoutTheWorkoutHidesSetDoneUntilTheWorkoutSpeaks() {
        val target = RecordingLiveActivities(); val c = composer(target)
        c.showBase(card)
        c.needingApp()
        val live = target.cards.getValue(LIVE_NOTICE)
        assertTrue(live.needsApp); assertTrue(live.actionKeys.isEmpty())
        c.showBase(card)
        assertFalse(target.cards.getValue(LIVE_NOTICE).needsApp)
    }

    @Test fun onceAllIsDoneTheCardSaysSo() {
        val target = RecordingLiveActivities(); val c = composer(target)
        c.showBase(card.copy(allDone = true, doneSets = 22, doneExercises = 6, volume = "8420 kg",
            segments = List(6) { LiveSegment.DONE }))
        c.update(rest())
        val live = target.cards.getValue(LIVE_NOTICE)
        assertEquals(LiveModes.DONE, live.liveMode)
        assertEquals("Allenamento finito", live.liveLabel); assertEquals("Fatto", live.liveValue)
        assertEquals("22 serie · 6 esercizi", live.liveTitle)
        assertTrue(live.liveDetail.contains("8420 kg"))
        assertEquals("", live.liveNext)
    }

    @Test fun deletingTheWorkoutClearsItsLiveCard() {
        val target = RecordingLiveActivities(); val c = composer(target)
        c.showBase(card)
        c.cancelSession(7)
        assertFalse(c.isLive)
        assertTrue(target.cards.isEmpty())
    }

    @Test fun wordsFillNumberedAndPlainPlaceholders() {
        assertEquals("Serie 3 di 4", words.fill(words.setOf, 3, 4))
        assertEquals("1 serie", words.sets(1)); assertEquals("2 esercizi", words.exercises(2))
    }
}
