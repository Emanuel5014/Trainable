package com.emanuel5014.trainable.ui

import com.emanuel5014.trainable.ui.redesign.ColumnSides
import com.emanuel5014.trainable.ui.redesign.Sides
import com.emanuel5014.trainable.ui.screens.workout.HeaderCollapseState
import com.emanuel5014.trainable.ui.screens.workout.WorkoutLayout
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class WorkoutLayoutTest {
    private fun columns(window: Float, left: Float = 0f, right: Float = 0f) =
        ColumnSides.of(window, left, right, narrowest = 840f, widest = 1080f, gap = 24f, margin = 24f)

    @Test
    fun phonesAndTheDuoHeldUprightHaveOneColumn() {
        assertNull(columns(402f))
        assertNull(columns(466f, right = 84f))
        assertNull(columns(669f))
        // Wide enough only with what the system takes
        assertNull(columns(900f, right = 84f))
    }

    @Test
    fun theColumnsMeetOnTheFoldOfTheOpenDuo() {
        val sides = columns(951f, right = 84f)!!
        // With its margin of 24 each ends 12 from the fold, at 475.5
        assertEquals(463.5f, 951f - sides.left.right - 24f)
        assertEquals(487.5f, sides.right.left + 24f)
        assertEquals(0f, sides.left.left)
        assertEquals(84f, sides.right.right)
    }

    @Test
    fun anAndroidFoldableHasTwoEqualColumns() {
        val sides = columns(852f)!!
        assertEquals(sides.left.right, sides.right.left)
        assertEquals(0f, sides.left.left)
    }

    @Test
    fun aVeryWideWindowKeepsThemInTheMiddle() {
        val sides = columns(1366f)!!
        assertEquals(143f, sides.left.left)
        assertEquals(143f, sides.right.right)
    }

    @Test
    fun onlyAWindowLowForItsWidthIsTight() {
        assertTrue(WorkoutLayout.isTight(466f, 678f))
        assertFalse(WorkoutLayout.isTight(375f, 667f))
        assertFalse(WorkoutLayout.isTight(360f, 640f))
        assertFalse(WorkoutLayout.isTight(402f, 874f))
        assertFalse(WorkoutLayout.isTight(669f, 951f))
        assertFalse(WorkoutLayout.isTight(0f, 0f))
        assertTrue(WorkoutLayout.isLow(411f))
        assertFalse(WorkoutLayout.isLow(669f))
    }

    @Test
    fun aHeaderThatStartsCollapsedOpensByWhatItMeasures() {
        val header = HeaderCollapseState(startsCollapsed = true)
        assertEquals(1f, header.fraction)
        header.updateTravel(200f)
        assertEquals(1f, header.fraction)
        header.offsetPx = 0f
        header.updateTravel(300f)
        assertEquals(0f, header.fraction)
        assertEquals(0f, HeaderCollapseState().apply { updateTravel(200f) }.fraction)
    }
}
