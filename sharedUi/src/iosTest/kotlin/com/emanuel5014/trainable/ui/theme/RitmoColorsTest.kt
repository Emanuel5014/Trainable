package com.emanuel5014.trainable.ui.theme

import com.emanuel5014.trainable.data.model.AppStyle
import com.emanuel5014.trainable.data.model.ColorSource
import com.emanuel5014.trainable.data.model.RitmoCustom
import com.emanuel5014.trainable.data.model.RitmoPalette
import com.emanuel5014.trainable.data.model.ThemeSettings
import com.emanuel5014.trainable.ui.redesign.ritmoRedesignColors
import kotlin.test.Test
import kotlin.test.assertTrue

/** Whatever colour is picked, what is written on the buttons and on the pages of Ritmo can be read. */
class RitmoColorsTest {
    private val looks = RitmoPalette.entries.map { ThemeSettings(appStyle = AppStyle.Ritmo, ritmoPalette = it) } +
        listOf(0xFFFFFF00, 0xFF000000, 0xFFFFFFFF, 0xFF00FF00, 0xFF0000FF, 0xFF808080).map {
            ThemeSettings(
                appStyle = AppStyle.Ritmo, ritmoPalette = RitmoPalette.Custom,
                ritmoCustom = RitmoCustom(it.toInt(), it.toInt(), it.toInt())
            )
        }

    @Test
    fun textReadsOnEveryPalette() {
        looks.forEach { look ->
            listOf(true, false).forEach { dark ->
                val colors = ritmoRedesignColors(look.colorSource(true) as ColorSource.Ritmo, dark)
                val name = "${look.ritmoPalette} ${look.ritmoCustom} dark=$dark"
                assertTrue(contrastRatio(colors.onAction, colors.action) >= 2.8f, "action $name")
                assertTrue(contrastRatio(colors.onTile, colors.tile) >= 2.8f, "tile $name")
                assertTrue(contrastRatio(colors.onDone, colors.done) >= 3f, "done $name")
                if (!dark) assertTrue(contrastRatio(colors.accent, colors.page) >= 4.4f, "accent text $name")
            }
        }
    }
}
