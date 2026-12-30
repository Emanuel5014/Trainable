package com.emanuel5014.trainable.ui

import com.emanuel5014.trainable.ui.redesign.ColumnSides
import com.emanuel5014.trainable.ui.redesign.Sides
import kotlin.test.Test
import kotlin.test.assertEquals

class PageSidesTest {
    @Test
    fun aPhoneHeldUprightKeepsItsPagesAsTheyWere() {
        assertEquals(Sides(0f, 0f), Sides.ofPage(window = 402f, left = 0f, right = 0f, widest = 640f))
        assertEquals(Sides(0f, 0f), Sides.ofSheet(window = 402f, left = 0f, right = 0f, widest = 640f))
    }

    @Test
    fun aStripOnOneSideIsLeftFreeOnThatSideOnly() {
        assertEquals(Sides(0f, 84f), Sides.ofPage(window = 466f, left = 0f, right = 84f, widest = 640f))
    }

    @Test
    fun aWideWindowKeepsThePageInTheMiddleOfWhatIsFree() {
        assertEquals(Sides(106f, 106f), Sides.ofPage(window = 852f, left = 0f, right = 0f, widest = 640f))
        val sides = Sides.ofPage(window = 951f, left = 0f, right = 84f, widest = 640f)
        assertEquals(Sides(113.5f, 197.5f), sides)
        assertEquals(640f, 951f - sides.left - sides.right)
    }

    @Test
    fun aSheetOnlyMakesRoomForWhatReachesIt() {
        assertEquals(Sides(0f, 84f), Sides.ofSheet(window = 466f, left = 0f, right = 84f, widest = 640f))
        // 155.5 free on each side of a sheet of 640: the strip is outside of it
        assertEquals(Sides(0f, 0f), Sides.ofSheet(window = 951f, left = 0f, right = 84f, widest = 640f))
        assertEquals(Sides(0f, 70f), Sides.ofSheet(window = 668f, left = 0f, right = 84f, widest = 640f))
    }

    @Test
    fun theTwoColumnsMeetInTheMiddle() {
        val columns = ColumnSides.of(window = 951f, left = 0f, right = 84f, narrowest = 840f, widest = 1080f, gap = 24f, margin = 20f)!!
        assertEquals(columns.left.right, columns.right.left)
        assertEquals(467.5f, columns.left.right)
    }

    @Test
    fun theTwoPagesOfABookMeetAtItsFold() {
        // A hinge of 40 which is not in the middle
        val columns = ColumnSides.of(window = 700f, left = 0f, right = 0f, narrowest = 640f, widest = 1080f, gap = 24f + 40f, margin = 20f, middle = 330f)!!
        // The content of each, its margin of 20 included, ends 12 before the hinge and starts 12 after it
        assertEquals(310f - 12f, 700f - columns.left.right - 20f)
        assertEquals(350f + 12f, columns.right.left + 20f)
    }

    @Test
    fun aNarrowBookKeepsOnePage() {
        assertEquals(null, ColumnSides.of(window = 600f, left = 0f, right = 0f, narrowest = 640f, widest = 1080f, gap = 24f, margin = 20f))
    }
}
