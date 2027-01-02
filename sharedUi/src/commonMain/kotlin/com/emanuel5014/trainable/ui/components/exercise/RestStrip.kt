package com.emanuel5014.trainable.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.emanuel5014.trainable.domain.exercise.DurationDigits
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.rest_seconds
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.redesign.StripTitle
import com.emanuel5014.trainable.ui.redesign.ValueStrip
import com.emanuel5014.trainable.util.RestSeconds
import org.jetbrains.compose.resources.stringResource

/** The rest to pick among the [steps] ("1:30"), by sliding; a dash for none. */
@Composable
fun RestStrip(value: Int, onValueChange: (Int) -> Unit, colors: RedesignColors, label: String = stringResource(Res.string.rest_seconds), steps: List<Int> = RestSeconds.EXERCISE_STEPS) = Column {
    // A value kept from before the steps stays where it belongs among them
    val values = remember(steps, value) { if (value in steps) steps else (steps + value).sorted() }
    StripTitle(label, colors)
    ValueStrip(values, value, onValueChange, label, colors, Modifier.padding(bottom = 6.dp), wide = true) { if (it == 0) "–" else DurationDigits.format(it) }
}
