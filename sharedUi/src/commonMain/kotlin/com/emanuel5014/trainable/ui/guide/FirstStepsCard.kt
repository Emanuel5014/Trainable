package com.emanuel5014.trainable.ui.guide

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.emanuel5014.trainable.ui.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.domain.guide.FirstStep
import com.emanuel5014.trainable.domain.guide.FirstSteps
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.close
import com.emanuel5014.trainable.sharedui.resources.guide_first_steps_all
import com.emanuel5014.trainable.sharedui.resources.guide_first_steps_all_done
import com.emanuel5014.trainable.sharedui.resources.guide_first_steps_all_done_hint
import com.emanuel5014.trainable.sharedui.resources.guide_first_steps_close
import com.emanuel5014.trainable.sharedui.resources.guide_first_steps_count
import com.emanuel5014.trainable.sharedui.resources.guide_first_steps_done
import com.emanuel5014.trainable.sharedui.resources.guide_first_steps_go
import com.emanuel5014.trainable.sharedui.resources.guide_first_steps_hidden
import com.emanuel5014.trainable.sharedui.resources.guide_first_steps_hide
import com.emanuel5014.trainable.sharedui.resources.guide_first_steps_title
import com.emanuel5014.trainable.sharedui.resources.guide_step_backup
import com.emanuel5014.trainable.sharedui.resources.guide_step_backup_hint
import com.emanuel5014.trainable.sharedui.resources.guide_step_history
import com.emanuel5014.trainable.sharedui.resources.guide_step_history_hint
import com.emanuel5014.trainable.sharedui.resources.guide_step_routine
import com.emanuel5014.trainable.sharedui.resources.guide_step_routine_hint
import com.emanuel5014.trainable.sharedui.resources.guide_step_set
import com.emanuel5014.trainable.sharedui.resources.guide_step_set_hint
import com.emanuel5014.trainable.sharedui.resources.guide_step_setup
import com.emanuel5014.trainable.sharedui.resources.guide_step_setup_hint
import com.emanuel5014.trainable.sharedui.resources.guide_step_workout
import com.emanuel5014.trainable.sharedui.resources.guide_step_workout_hint
import com.emanuel5014.trainable.ui.components.LocalShowMessage
import com.emanuel5014.trainable.ui.redesign.PageEyebrow
import com.emanuel5014.trainable.ui.redesign.Redesign
import com.emanuel5014.trainable.ui.redesign.RedesignCard
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.redesign.RedesignSheet
import com.emanuel5014.trainable.ui.redesign.SheetButton
import com.emanuel5014.trainable.ui.redesign.SheetRoundButton
import com.emanuel5014.trainable.ui.redesign.SheetRowSeparator
import com.emanuel5014.trainable.ui.redesign.SheetRows
import com.emanuel5014.trainable.ui.redesign.SheetTitle
import com.emanuel5014.trainable.ui.redesign.SmallBadge
import com.emanuel5014.trainable.ui.redesign.TimerRing
import com.emanuel5014.trainable.ui.redesign.redesignPress
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

private val FirstStep.title: StringResource
    get() = when (this) {
        FirstStep.Setup -> Res.string.guide_step_setup
        FirstStep.Routine -> Res.string.guide_step_routine
        FirstStep.Workout -> Res.string.guide_step_workout
        FirstStep.Set -> Res.string.guide_step_set
        FirstStep.History -> Res.string.guide_step_history
        FirstStep.Backup -> Res.string.guide_step_backup
    }

private val FirstStep.hint: StringResource
    get() = when (this) {
        FirstStep.Setup -> Res.string.guide_step_setup_hint
        FirstStep.Routine -> Res.string.guide_step_routine_hint
        FirstStep.Workout -> Res.string.guide_step_workout_hint
        FirstStep.Set -> Res.string.guide_step_set_hint
        FirstStep.History -> Res.string.guide_step_history_hint
        FirstStep.Backup -> Res.string.guide_step_backup_hint
    }

/**
 * The "first steps" card of the Dashboard: how many of the six are done, the next one and a button that goes there.
 * Shown only to who asked for the guide, until the steps are done and the card is closed, or until it is hidden.
 * [onStep] opens the place of a step; the Dashboard knows the workout to resume, the rest is plain navigation.
 */
@Composable
fun FirstStepsCard(colors: RedesignColors, onStep: (FirstStep) -> Unit, modifier: Modifier = Modifier) {
    val guide = LocalGuide.current ?: return
    val enabled by guide.firstStepsEnabled.collectAsState()
    val done by guide.stepsDone.collectAsState()
    val steps = done
    var showAll by remember { mutableStateOf(false) }
    val showMessage = LocalShowMessage.current
    val hiddenMessage = stringResource(Res.string.guide_first_steps_hidden)
    val hide = {
        guide.setFirstStepsEnabled(false)
        showMessage(hiddenMessage)
    }

    AnimatedVisibility(visible = enabled && steps != null, modifier = modifier, enter = fadeIn() + expandVertically(), exit = fadeOut() + shrinkVertically()) {
        val current = steps ?: return@AnimatedVisibility
        val next = FirstSteps.next(current)
        RedesignCard(body = colors.cardMid, modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    StepsRing(done = current.size, total = FirstStep.entries.size, colors = colors)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        PageEyebrow(stringResource(Res.string.guide_first_steps_title), colors)
                        Text(
                            stringResource(next?.title ?: Res.string.guide_first_steps_all_done), fontSize = 20.sp, lineHeight = 25.sp,
                            fontWeight = FontWeight.SemiBold, color = colors.on
                        )
                    }
                    SheetRoundButton(
                        Icons.Rounded.Close, stringResource(Res.string.guide_first_steps_hide), colors, Modifier.align(Alignment.Top),
                        size = Redesign.TopControl, onClick = hide
                    )
                }
                Text(
                    stringResource(next?.hint ?: Res.string.guide_first_steps_all_done_hint), fontSize = 14.sp, lineHeight = 19.sp,
                    fontWeight = FontWeight.Medium, color = colors.onVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (next != null) {
                        SheetButton(stringResource(Res.string.guide_first_steps_all), colors, Modifier.weight(1f), height = 48.dp) { showAll = true }
                        SheetButton(stringResource(Res.string.guide_first_steps_go), colors, Modifier.weight(1f), main = true, height = 48.dp) { onStep(next) }
                    } else {
                        SheetButton(stringResource(Res.string.guide_first_steps_close), colors, Modifier.weight(1f), main = true, height = 48.dp) {
                            guide.setFirstStepsEnabled(false)
                        }
                    }
                }
            }
        }
    }

    if (showAll && steps != null) {
        FirstStepsSheet(
            done = steps,
            onStep = { step ->
                showAll = false
                onStep(step)
            },
            onHide = {
                showAll = false
                hide()
            },
            onDismiss = { showAll = false }
        )
    }
}

/** "2/6" inside a ring that fills as the steps are done. */
@Composable
private fun StepsRing(done: Int, total: Int, colors: RedesignColors) {
    val label = stringResource(Res.string.guide_first_steps_count, done, total)
    TimerRing(done / total.toFloat(), 60.dp, 6.dp, colors, Modifier.clearAndSetSemantics { contentDescription = label }, color = colors.done, moving = false) {
        Text("$done/$total", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = colors.on)
    }
}

@Composable
private fun FirstStepsSheet(done: Set<FirstStep>, onStep: (FirstStep) -> Unit, onHide: () -> Unit, onDismiss: () -> Unit) {
    val colors = rememberRedesignColors()
    val next = FirstSteps.next(done)
    val steps = FirstStep.entries
    RedesignSheet(
        colors, onDismiss,
        header = { close ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.weight(1f)) {
                    SheetTitle(stringResource(Res.string.guide_first_steps_count, done.size, steps.size), stringResource(Res.string.guide_first_steps_title), colors)
                }
                SheetRoundButton(Icons.Rounded.Close, stringResource(Res.string.close), colors, size = Redesign.TopControl, onClick = close)
            }
        }
    ) {
        // One segment a step: done, the one to do now, the ones after
        Row(Modifier.fillMaxWidth().clearAndSetSemantics { }, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            steps.forEach { step ->
                val color = when {
                    step in done -> colors.done
                    step == next -> colors.accent.copy(alpha = 0.5f)
                    else -> colors.track
                }
                Box(Modifier.weight(1f).height(6.dp).background(color, CircleShape))
            }
        }
        SheetRows(colors) {
            steps.forEachIndexed { index, step ->
                if (index > 0) SheetRowSeparator(colors, inset = 64.dp)
                StepRow(index + 1, step, isDone = step in done, isNext = step == next, colors) { onStep(step) }
            }
        }
        SheetButton(stringResource(Res.string.guide_first_steps_hide), colors, Modifier.fillMaxWidth(), height = 48.dp, onClick = onHide)
    }
}

@Composable
private fun StepRow(number: Int, step: FirstStep, isDone: Boolean, isNext: Boolean, colors: RedesignColors, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .background(if (isNext) colors.track else Color.Transparent)
            .then(if (isDone) Modifier else Modifier.redesignPress(role = Role.Button, onClick = onClick))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        val body = if (isDone) colors.done else if (isNext) colors.action else colors.track
        val ink = if (isDone) colors.onDone else if (isNext) colors.onAction else colors.onVariant
        Box(Modifier.size(36.dp).background(body, CircleShape), contentAlignment = Alignment.Center) {
            if (isDone) Icon(Icons.Rounded.Check, contentDescription = null, tint = ink, modifier = Modifier.size(20.dp))
            else Text(number.toString(), fontSize = 15.sp, fontWeight = FontWeight.Bold, color = ink)
        }
        Column(Modifier.weight(1f)) {
            Text(
                stringResource(step.title), fontSize = 16.sp, lineHeight = 21.sp, fontWeight = FontWeight.SemiBold,
                color = if (isDone) colors.onVariant else colors.on
            )
            if (!isDone) Text(stringResource(step.hint), fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.Medium, color = colors.onVariant)
        }
        if (isDone) SmallBadge(stringResource(Res.string.guide_first_steps_done), colors)
    }
}
