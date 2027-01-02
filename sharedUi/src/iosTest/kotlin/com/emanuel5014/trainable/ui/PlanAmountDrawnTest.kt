@file:OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
package com.emanuel5014.trainable.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.BasicText
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.ui.redesign.ShrinkToFit
import com.emanuel5014.trainable.ui.screens.workout.PlanAmount
import org.jetbrains.skia.Bitmap
import kotlin.test.Test
import kotlin.test.assertTrue

/** The plan of an exercise ("5 × 4") is drawn whatever the room it is left: on iOS it used to vanish when it was tight. */
class PlanAmountDrawnTest {
    @Test
    fun planIsDrawnAtEveryWidth() {
        val style = TextStyle(fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.6).sp, lineHeight = 1.15.em, color = Color.White)
        val blank = mutableListOf<String>()
        for (text in listOf("5 × 4", "3 × 12", "5 × 8-6-4-6-8")) for (width in 36..110 step 2) {
            val ink = ink(text, width, style)
            if (ink < 50) blank += "$text@$width=$ink"
        }
        assertTrue(blank.isEmpty(), "not drawn: $blank")
    }

    /** The less room, the smaller the text, until the smallest size; before, it kept the largest one and was cut. */
    @Test
    fun longTitleShrinksBeforeItIsCut() {
        val sizes = mutableListOf<Float>()
        for (width in listOf(400, 250, 120)) inkOf {
            BasicText(
                "Lat Machine Presa Neutra al Petto", Modifier.widthIn(max = width.dp),
                TextStyle(color = Color.White), onTextLayout = { sizes += it.layoutInput.style.fontSize.value },
                autoSize = ShrinkToFit(24.sp, 36.sp), maxLines = 2, overflow = TextOverflow.Ellipsis
            )
        }
        val last = sizes.distinct()
        assertTrue(last.first() > 30f && last.last() == 24f, "sizes: $sizes")
    }

    private fun ink(text: String, width: Int, style: TextStyle): Int = inkOf { PlanAmount(text, style, Modifier.widthIn(max = width.dp)) }

    private fun inkOf(content: @androidx.compose.runtime.Composable () -> Unit): Int {
        val scene = ImageComposeScene(1300, 400, Density(3f)) { Box { content() } }
        try {
            val bitmap = Bitmap.makeFromImage(scene.render())
            var ink = 0
            for (y in 0 until 400) for (x in 0 until 1300) if ((bitmap.getColor(x, y) and 0xFF) > 128) ink++
            return ink
        } finally { scene.close() }
    }
}
