package com.emanuel5014.trainable.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.domain.rpe.RpeScale
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.rpe_scale_advanced
import com.emanuel5014.trainable.sharedui.resources.rpe_scale_advanced_desc
import com.emanuel5014.trainable.sharedui.resources.rpe_scale_advanced_example
import com.emanuel5014.trainable.sharedui.resources.rpe_scale_basic
import com.emanuel5014.trainable.sharedui.resources.rpe_scale_basic_desc
import com.emanuel5014.trainable.sharedui.resources.rpe_scale_basic_example
import com.emanuel5014.trainable.sharedui.resources.rpe_scale_standard
import com.emanuel5014.trainable.sharedui.resources.rpe_scale_standard_desc
import com.emanuel5014.trainable.sharedui.resources.rpe_scale_standard_example
import com.emanuel5014.trainable.ui.redesign.pressShrink
import com.emanuel5014.trainable.ui.redesign.rememberRedesignPress
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** The three ways RPE can be asked, as cards to pick from: icon, name, what it is and the values it offers. */
@Composable
fun RpeScaleOptions(selected: RpeScale, onSelect: (RpeScale) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        RpeScale.entries.forEach { scale ->
            val (icon, title, description, example) = when (scale) {
                RpeScale.BASIC -> RpeScaleTexts(
                    Icons.Rounded.Spa, Res.string.rpe_scale_basic, Res.string.rpe_scale_basic_desc, Res.string.rpe_scale_basic_example
                )
                RpeScale.STANDARD -> RpeScaleTexts(
                    Icons.Rounded.Speed, Res.string.rpe_scale_standard, Res.string.rpe_scale_standard_desc, Res.string.rpe_scale_standard_example
                )
                RpeScale.ADVANCED -> RpeScaleTexts(
                    Icons.Rounded.Tune, Res.string.rpe_scale_advanced, Res.string.rpe_scale_advanced_desc, Res.string.rpe_scale_advanced_example
                )
            }
            RpeScaleCard(icon, stringResource(title), stringResource(description), stringResource(example), scale == selected) { onSelect(scale) }
        }
    }
}

private data class RpeScaleTexts(val icon: ImageVector, val title: StringResource, val description: StringResource, val example: StringResource)

@Composable
private fun RpeScaleCard(icon: ImageVector, title: String, description: String, example: String, selected: Boolean, onClick: () -> Unit) {
    val colors = settingsColors()
    val shape = RoundedCornerShape(24.dp)
    val press = rememberRedesignPress()
    Row(
        modifier = Modifier
            .pressShrink(press)
            .fillMaxWidth()
            .clip(shape)
            .background(colors.track)
            .then(if (selected) Modifier.border(1.5.dp, colors.accent, shape) else Modifier)
            .selectable(selected, press.interaction, null, role = Role.RadioButton, onClick = onClick)
            .padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        RowIcon(rememberVectorPainter(icon))
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 16.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold, color = colors.on)
            Text(description, fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.Medium, color = colors.onVariant)
            Text(example, fontSize = 14.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold, color = colors.on, modifier = Modifier.padding(top = 4.dp))
        }
        Box(Modifier.size(24.dp)) { if (selected) ChoiceDot(true, colors) }
    }
}
