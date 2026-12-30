package com.emanuel5014.trainable.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import com.emanuel5014.trainable.ui.redesign.CardGridMath
import com.emanuel5014.trainable.ui.redesign.GridColumn
import com.emanuel5014.trainable.ui.redesign.GridDrag
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CardGridTest {
    @Test
    fun twoColumnsOfOneWidthShareWhatIsThere() {
        assertEquals(listOf(GridColumn(0, 171), GridColumn(183, 171)), CardGridMath.even(354, 2, 12))
        assertEquals(listOf(GridColumn(0, 354)), CardGridMath.even(354, 1, 12))
    }

    @Test
    fun cardsOfOneHeightStandInRows() {
        assertEquals(listOf(0, 0, 168, 168, 336), CardGridMath.tops(listOf(156, 156, 156, 156, 156), columns = 2, gap = 12))
    }

    @Test
    fun eachCardIsRightUnderTheOneBeforeItInItsColumn() {
        // Left: 300 and then 100; right: 200, and what follows does not wait for the taller one beside it
        assertEquals(listOf(0, 0, 316, 216), CardGridMath.tops(listOf(300, 200, 100, 100), columns = 2, gap = 16))
    }

    @Test
    fun aCardHeldNearAnEndScrollsThePage() {
        assertEquals(0f, CardGridMath.scrollStep(at = 300f, top = 100f, bottom = 600f, most = 12f))
        assertEquals(-10f, CardGridMath.scrollStep(at = 40f, top = 100f, bottom = 600f, most = 12f))
        assertEquals(12f, CardGridMath.scrollStep(at = 900f, top = 100f, bottom = 600f, most = 12f))
    }

    @Test
    fun aCardTakesThePlaceItIsHeldOver() {
        val drag = GridDrag<String>()
        val cards = listOf("a", "b", "c")
        fun lay(order: List<String>) = drag.lay(order, List(3) { Rect(Offset((it % 2) * 110f, (it / 2) * 110f), Size(100f, 100f)) })
        lay(cards)
        drag.lift("a", cards, at = Offset(50f, 50f))
        assertFalse(drag.moved)
        assertFalse(drag.follow(Offset(30f, 0f)))
        assertTrue(drag.follow(Offset(50f, 0f)))
        lay(drag.order)
        assertEquals(listOf("b", "a", "c"), drag.order.toList())
        // Drawn under the finger, 30 short of its new place
        assertEquals(Offset(-30f, 0f), drag.offset("a"))
        assertEquals(listOf("b", "a", "c"), drag.drop())
    }
}
