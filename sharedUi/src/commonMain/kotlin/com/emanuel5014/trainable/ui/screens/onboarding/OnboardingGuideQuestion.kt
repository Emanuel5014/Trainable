package com.emanuel5014.trainable.ui.screens.onboarding

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Notes
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.sharedui.resources.*
import com.emanuel5014.trainable.ui.components.GymButton
import com.emanuel5014.trainable.ui.components.GymButtonText
import com.emanuel5014.trainable.ui.theme.OnSurface
import com.emanuel5014.trainable.ui.theme.OnSurfaceVariant
import com.emanuel5014.trainable.ui.theme.Primary
import com.emanuel5014.trainable.ui.theme.Surface
import com.emanuel5014.trainable.ui.util.uppercaseUi
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * Asked once, after the last step of the setup and before the app opens: whether the newcomer wants the guide
 * (the "first steps" card and the tips on each screen). Whoever restores a backup never gets here.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun GuideQuestion(enabled: Boolean, onYes: () -> Unit, onNo: () -> Unit) {
    val reduceMotion = rememberReduceMotion()
    val turn = if (reduceMotion) 0f else rememberInfiniteTransition().animateFloat(
        0f, 360f, infiniteRepeatable(tween(28_000, easing = LinearEasing), RepeatMode.Restart)
    ).value

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Surface)
            .background(Brush.verticalGradient(listOf(Primary.copy(alpha = 0.2f), Surface, Surface)))
    ) {
        Column(modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                OnboardingPage(verticalArrangement = Arrangement.spacedBy(24.dp)) {
                    Box(modifier = Modifier.size(120.dp), contentAlignment = Alignment.Center) {
                        Box(Modifier.fillMaxSize().rotate(turn).clip(MaterialShapes.Cookie9Sided.toShape()).background(Primary))
                        Icon(
                            Icons.Rounded.Explore, contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(52.dp)
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            stringResource(Res.string.guide_question_eyebrow).uppercaseUi(),
                            style = MaterialTheme.typography.labelMedium, color = Primary,
                            fontWeight = FontWeight.Black, letterSpacing = 1.sp
                        )
                        OnboardingTitle(stringResource(Res.string.guide_question_title).uppercaseUi())
                        Text(
                            stringResource(Res.string.guide_question_body),
                            style = MaterialTheme.typography.bodyLarge, color = OnSurfaceVariant
                        )
                    }
                    JoinedColumn(
                        listOf(
                            topic(Icons.AutoMirrored.Rounded.Notes, Res.string.guide_question_topic_routine, Res.string.guide_question_topic_routine_hint),
                            topic(Icons.Rounded.Check, Res.string.guide_question_topic_workout, Res.string.guide_question_topic_workout_hint),
                            topic(Icons.Rounded.Insights, Res.string.guide_question_topic_progress, Res.string.guide_question_topic_progress_hint)
                        )
                    )
                }
            }
            Column(
                modifier = Modifier
                    .widthIn(max = OnboardingMetrics.maxContentWidth)
                    .navigationBarsPadding()
                    .padding(horizontal = OnboardingMetrics.horizontalPadding)
                    .padding(top = 8.dp, bottom = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                GymButton(onClick = onYes, enabled = enabled, pressMorph = true, modifier = Modifier.fillMaxWidth()) {
                    GymButtonText(stringResource(Res.string.guide_question_yes).uppercaseUi(), FontWeight.Black)
                }
                TextButton(onClick = onNo, enabled = enabled, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                    Text(
                        stringResource(Res.string.guide_question_no).uppercaseUi(),
                        color = OnSurface, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.6.sp
                    )
                }
                Text(
                    stringResource(Res.string.guide_question_footnote),
                    style = MaterialTheme.typography.bodySmall, color = OnSurfaceVariant, textAlign = TextAlign.Center
                )
            }
        }
    }
}

private fun topic(icon: ImageVector, title: StringResource, hint: StringResource): @Composable (JoinedPosition) -> Unit = { position ->
    JoinedRowSurface(position) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Box(
                modifier = Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surfaceContainerHighest),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = Primary, modifier = Modifier.size(22.dp))
            }
            Column {
                Text(stringResource(title), style = MaterialTheme.typography.titleMedium, color = OnSurface, fontWeight = FontWeight.Bold)
                Text(stringResource(hint), style = MaterialTheme.typography.bodySmall, color = OnSurfaceVariant)
            }
        }
    }
}
