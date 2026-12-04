package com.emanuel5014.trainable.ui.guide

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.toShape
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.domain.guide.FirstStep
import com.emanuel5014.trainable.domain.guide.FirstSteps
import com.emanuel5014.trainable.sharedui.resources.*
import com.emanuel5014.trainable.ui.components.GymButton
import com.emanuel5014.trainable.ui.components.GymButtonText
import com.emanuel5014.trainable.ui.components.LocalShowMessage
import com.emanuel5014.trainable.ui.theme.OnSurface
import com.emanuel5014.trainable.ui.theme.OnSurfaceVariant
import com.emanuel5014.trainable.ui.theme.OnTertiary
import com.emanuel5014.trainable.ui.theme.Primary
import com.emanuel5014.trainable.ui.theme.ResponsiveSize
import com.emanuel5014.trainable.ui.theme.Shapes
import com.emanuel5014.trainable.ui.theme.Surface
import com.emanuel5014.trainable.ui.theme.SurfaceContainer
import com.emanuel5014.trainable.ui.theme.SurfaceContainerHighest
import com.emanuel5014.trainable.ui.theme.SurfaceContainerLow
import com.emanuel5014.trainable.ui.theme.Tertiary
import com.emanuel5014.trainable.ui.util.uppercaseUi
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
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun FirstStepsCard(onStep: (FirstStep) -> Unit, modifier: Modifier = Modifier) {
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

    AnimatedVisibility(
        visible = enabled && steps != null,
        modifier = modifier,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically()
    ) {
        val current = steps ?: return@AnimatedVisibility
        val next = FirstSteps.next(current)
        val total = FirstStep.entries.size
        val container = Primary.copy(alpha = 0.16f).compositeOver(SurfaceContainerLow)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(Shapes.extraLarge)
                .background(container)
                .padding(start = 20.dp, end = 12.dp, top = 12.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                StepsRing(done = current.size, total = total, modifier = Modifier.padding(top = 8.dp))
                Column(modifier = Modifier.weight(1f).padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        stringResource(Res.string.guide_first_steps_title).uppercaseUi(),
                        style = MaterialTheme.typography.labelMedium, color = Primary,
                        fontWeight = FontWeight.Black, letterSpacing = 1.sp
                    )
                    Text(
                        stringResource(next?.title ?: Res.string.guide_first_steps_all_done),
                        style = MaterialTheme.typography.titleLarge, color = OnSurface, fontWeight = FontWeight.Black
                    )
                }
                IconButton(onClick = hide, modifier = Modifier.align(Alignment.Top)) {
                    Icon(Icons.Rounded.Close, contentDescription = stringResource(Res.string.guide_first_steps_hide), tint = OnSurfaceVariant)
                }
            }
            Text(
                stringResource(next?.hint ?: Res.string.guide_first_steps_all_done_hint),
                style = MaterialTheme.typography.bodyMedium, color = OnSurfaceVariant,
                modifier = Modifier.padding(end = 8.dp)
            )
            Row(modifier = Modifier.padding(end = 8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (next != null) {
                    GymButton(onClick = { onStep(next) }, height = 48, modifier = Modifier.weight(1f)) {
                        GymButtonText(stringResource(Res.string.guide_first_steps_go).uppercaseUi(), FontWeight.Black)
                    }
                    GymButton(
                        onClick = { showAll = true }, height = 48, modifier = Modifier.weight(1f),
                        containerColor = Primary.copy(alpha = 0.22f).compositeOver(container), contentColor = OnSurface
                    ) {
                        GymButtonText(stringResource(Res.string.guide_first_steps_all).uppercaseUi(), FontWeight.Black)
                    }
                } else {
                    GymButton(onClick = { guide.setFirstStepsEnabled(false) }, height = 48, modifier = Modifier.weight(1f)) {
                        GymButtonText(stringResource(Res.string.guide_first_steps_close).uppercaseUi(), FontWeight.Black)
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

/** "2/6" inside a ring that fills as the steps are done; the done colour of the app, not the accent. */
@Composable
private fun StepsRing(done: Int, total: Int, modifier: Modifier = Modifier) {
    val share by animateFloatAsState(done / total.toFloat())
    val track = Primary.copy(alpha = 0.28f)
    val fill = Tertiary
    val label = stringResource(Res.string.guide_first_steps_count, done, total)
    Box(modifier = modifier.size(64.dp).clearAndSetSemantics { contentDescription = label }, contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(64.dp)) {
            val stroke = 7.dp.toPx()
            val inset = stroke / 2
            val arc = Size(size.width - stroke, size.height - stroke)
            drawArc(track, 0f, 360f, false, Offset(inset, inset), arc, style = Stroke(stroke))
            drawArc(fill, -90f, 360f * share, false, Offset(inset, inset), arc, style = Stroke(stroke, cap = StrokeCap.Round))
        }
        Text("$done/$total", style = MaterialTheme.typography.titleMedium, color = OnSurface, fontWeight = FontWeight.Black)
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun FirstStepsSheet(done: Set<FirstStep>, onStep: (FirstStep) -> Unit, onHide: () -> Unit, onDismiss: () -> Unit) {
    val next = FirstSteps.next(done)
    val steps = FirstStep.entries
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Surface,
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = ResponsiveSize.cardPadding)
                .padding(bottom = 12.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Box(
                    modifier = Modifier.size(52.dp).clip(MaterialShapes.Cookie9Sided.toShape()).background(Primary),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Explore, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(26.dp))
                }
                Column {
                    Text(
                        stringResource(Res.string.guide_first_steps_title).uppercaseUi(),
                        style = MaterialTheme.typography.headlineMedium, color = OnSurface, fontWeight = FontWeight.Black
                    )
                    Text(
                        stringResource(Res.string.guide_first_steps_count, done.size, steps.size),
                        style = MaterialTheme.typography.bodyMedium, color = OnSurfaceVariant
                    )
                }
            }

            // One segment a step: done, the one to do now, the ones after
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.clearAndSetSemantics { }) {
                steps.forEach { step ->
                    val color = when {
                        step in done -> Tertiary
                        step == next -> Primary
                        else -> SurfaceContainerHighest
                    }
                    Box(Modifier.weight(1f).height(6.dp).clip(CircleShape).background(color))
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                steps.forEachIndexed { index, step ->
                    StepRow(
                        number = index + 1,
                        step = step,
                        isDone = step in done,
                        isNext = step == next,
                        shape = when {
                            step == next -> RoundedCornerShape(50)
                            index == 0 -> RoundedCornerShape(20.dp, 20.dp, 4.dp, 4.dp)
                            index == steps.lastIndex -> RoundedCornerShape(4.dp, 4.dp, 20.dp, 20.dp)
                            else -> RoundedCornerShape(4.dp)
                        },
                        onClick = { onStep(step) }
                    )
                }
            }

            TextButton(onClick = onHide, modifier = Modifier.align(Alignment.CenterHorizontally).heightIn(min = 48.dp)) {
                Text(
                    stringResource(Res.string.guide_first_steps_hide).uppercaseUi(),
                    color = OnSurface, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.6.sp
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun StepRow(number: Int, step: FirstStep, isDone: Boolean, isNext: Boolean, shape: RoundedCornerShape, onClick: () -> Unit) {
    val container = if (isNext) Primary.copy(alpha = 0.16f).compositeOver(SurfaceContainer) else SurfaceContainer
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = if (isNext) 76.dp else 60.dp)
            .clip(shape)
            .background(container)
            .then(if (isNext) Modifier.border(2.dp, Primary.copy(alpha = 0.7f), shape) else Modifier)
            .clickable(enabled = !isDone, role = Role.Button, onClick = onClick)
            .padding(horizontal = if (isNext) 18.dp else 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        val badgeShape = when {
            isDone -> CircleShape
            isNext -> MaterialShapes.Cookie9Sided.toShape()
            else -> RoundedCornerShape(11.dp)
        }
        val badgeColor = when {
            isDone -> Tertiary
            isNext -> Primary
            else -> SurfaceContainerHighest
        }
        Box(Modifier.size(36.dp).clip(badgeShape).background(badgeColor), contentAlignment = Alignment.Center) {
            if (isDone) {
                Icon(Icons.Rounded.Check, contentDescription = null, tint = OnTertiary, modifier = Modifier.size(20.dp))
            } else {
                Text(
                    number.toString(), fontWeight = FontWeight.Black,
                    color = if (isNext) MaterialTheme.colorScheme.onPrimary else OnSurfaceVariant
                )
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                stringResource(step.title), style = MaterialTheme.typography.titleMedium,
                color = if (isDone) OnSurfaceVariant else OnSurface,
                fontWeight = if (isNext) FontWeight.ExtraBold else FontWeight.Bold
            )
            if (!isDone) {
                Text(stringResource(step.hint), style = MaterialTheme.typography.bodySmall, color = OnSurfaceVariant)
            }
        }
        if (isDone) {
            Text(
                stringResource(Res.string.guide_first_steps_done).uppercaseUi(),
                style = MaterialTheme.typography.labelMedium, color = Tertiary, fontWeight = FontWeight.ExtraBold
            )
        } else {
            Spacer(Modifier.size(0.dp))
        }
    }
}
