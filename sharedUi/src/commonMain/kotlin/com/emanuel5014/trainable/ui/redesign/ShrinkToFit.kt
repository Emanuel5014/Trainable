package com.emanuel5014.trainable.ui.redesign

import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.text.modifiers.TextAutoSizeLayoutScope
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp

/**
 * The largest size from [max] down to [min] the whole text fits at; at [min] what does not fit ends with the text's
 * own overflow. For a text with an ellipsis: there [TextAutoSize.StepBased] never shrinks on iOS, which does not tell
 * it that the text was cut, and one too narrow for its first letters and the dots is not drawn at all.
 */
data class ShrinkToFit(val min: TextUnit, val max: TextUnit, val step: TextUnit = 2.sp) : TextAutoSize {
    override fun TextAutoSizeLayoutScope.getFontSize(constraints: Constraints, text: AnnotatedString): TextUnit {
        var size = max.value
        while (size > min.value) {
            val layout = performLayout(constraints, text, size.sp)
            val cut = layout.hasVisualOverflow || (layout.lineCount > 0 && layout.isLineEllipsized(layout.lineCount - 1))
            if (!cut) return size.sp
            size -= step.value
        }
        return min
    }
}
