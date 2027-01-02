package com.emanuel5014.trainable.ui.screens.onboarding

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.sharedui.resources.*
import com.emanuel5014.trainable.ui.redesign.RedesignConfirm
import com.emanuel5014.trainable.ui.redesign.RedesignMotion
import com.emanuel5014.trainable.ui.redesign.pressShrink
import com.emanuel5014.trainable.ui.redesign.redesignSurface
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import com.emanuel5014.trainable.ui.redesign.rememberRedesignPress
import com.emanuel5014.trainable.ui.screens.settings.ChoiceDot
import com.emanuel5014.trainable.ui.screens.settings.RowIcon
import com.emanuel5014.trainable.ui.screens.settings.settingsColors
import com.kyant.shapes.RoundedRectangle
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** The name of a style, as shown on its card and in the Tweaks subtitle. */
fun OnboardingStyle.nameRes(): StringResource = when (this) {
    OnboardingStyle.Simple -> Res.string.onboarding_style_simple
    OnboardingStyle.Hypertrophy -> Res.string.onboarding_style_hypertrophy
    OnboardingStyle.Strength -> Res.string.onboarding_style_strength
}

private fun OnboardingStyle.descRes(): StringResource = when (this) {
    OnboardingStyle.Simple -> Res.string.onboarding_style_simple_desc
    OnboardingStyle.Hypertrophy -> Res.string.onboarding_style_hypertrophy_desc
    OnboardingStyle.Strength -> Res.string.onboarding_style_strength_desc
}

private fun OnboardingStyle.icon(): ImageVector = when (this) {
    OnboardingStyle.Simple -> Icons.Rounded.FitnessCenter
    OnboardingStyle.Hypertrophy -> Icons.Rounded.BarChart
    OnboardingStyle.Strength -> Icons.Rounded.EmojiEvents
}

/** "Come ti alleni?": three style cards; picking one applies its features, after a warning if Tweaks were edited. */
@Composable
internal fun StyleStep(choices: OnboardingChoices, hero: @Composable () -> Unit) = OnboardingPage(
    stringResource(Res.string.onboarding_ready_style), stringResource(Res.string.onboarding_style_title), hero, stringResource(Res.string.onboarding_style_desc)
) {
    val current by choices.style
    var pending by remember { mutableStateOf<OnboardingStyle?>(null) }

    Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OnboardingStyle.entries.forEach { style ->
            StyleCard(style, selected = style == current) {
                when {
                    style == current -> Unit
                    current.isTweaked(choices) -> pending = style
                    else -> style.applyTo(choices)
                }
            }
        }
    }
    pending?.let { target ->
        RedesignConfirm(
            stringResource(Res.string.onboarding_style_change_title), stringResource(Res.string.onboarding_style_change_desc),
            stringResource(Res.string.onboarding_style_change_confirm), rememberRedesignColors(), onDismiss = { pending = null }
        ) {
            target.applyTo(choices)
            pending = null
        }
    }
}

@Composable
private fun StyleCard(style: OnboardingStyle, selected: Boolean, onClick: () -> Unit) {
    val colors = settingsColors()
    val press = rememberRedesignPress()
    val line by animateDpAsState(if (selected) 2.dp else 0.dp, tween(RedesignMotion.OPEN), label = "styleLine")
    val cut = RoundedCornerShape(28.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .pressShrink(press)
            .redesignSurface(RoundedRectangle(28.dp), colors.cardHigh)
            .border(line, if (line > 0.dp) colors.accent else Color.Transparent, cut)
            .clip(cut)
            .selectable(selected, press.interaction, null, role = Role.RadioButton, onClick = onClick)
            .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        RowIcon(rememberVectorPainter(style.icon()))
        Column(Modifier.weight(1f).padding(top = 4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(stringResource(style.nameRes()), fontSize = 18.sp, lineHeight = 24.sp, fontWeight = FontWeight.Bold, color = colors.on)
            Text(stringResource(style.descRes()), fontSize = 14.sp, lineHeight = 19.sp, fontWeight = FontWeight.Medium, color = colors.onVariant)
        }
        ChoiceDot(selected, colors)
    }
}
