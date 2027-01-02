package com.emanuel5014.trainable.ui.screens.routines

import com.emanuel5014.trainable.ui.redesign.dayInk
import com.emanuel5014.trainable.ui.redesign.dayChip
import com.emanuel5014.trainable.ui.redesign.rememberRedesignPress
import com.emanuel5014.trainable.ui.redesign.redesignClick
import com.emanuel5014.trainable.ui.redesign.deform
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.data.ExerciseTranslations
import com.emanuel5014.trainable.data.local.relation.PlanWithDetails
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.created_on
import com.emanuel5014.trainable.sharedui.resources.expires
import com.emanuel5014.trainable.sharedui.resources.home_preview
import com.emanuel5014.trainable.sharedui.resources.move_down
import com.emanuel5014.trainable.sharedui.resources.move_up
import com.emanuel5014.trainable.sharedui.resources.routine_exercises_count
import com.emanuel5014.trainable.sharedui.resources.today
import com.emanuel5014.trainable.sharedui.resources.week_short
import com.emanuel5014.trainable.ui.components.LocalAdvancedProgramming
import com.emanuel5014.trainable.ui.components.LocalPlanImage
import com.emanuel5014.trainable.ui.components.QuickSwipeAction
import com.emanuel5014.trainable.ui.components.ShrinkSwipeBox
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.redesign.RedesignMotion
import com.emanuel5014.trainable.ui.redesign.inkOn
import com.emanuel5014.trainable.ui.redesign.pressShrink
import com.emanuel5014.trainable.ui.redesign.redesignPress
import com.emanuel5014.trainable.ui.util.DateFormatter
import com.emanuel5014.trainable.ui.util.narrowDayName
import com.emanuel5014.trainable.ui.util.shortDayName
import com.emanuel5014.trainable.ui.util.uppercaseUi
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.datetime.DayOfWeek
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs
import kotlin.time.Clock

/** Dark ink for the white "today" badge. */
private val TintInk = Color(0xFF1A1A1A)

/** Container colour and its content colour of a cover, by role (see [routineCoverRole] and [RoutineGroupColor]). */
@Composable
internal fun RedesignColors.cover(role: Int): Pair<Color, Color> = when (role) {
    0 -> tile to onTile
    1 -> done to onDone
    else -> if (material) MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
    else lerp(tile.copy(alpha = 1f), done, 0.5f).let { it to inkOn(it) }
}

/** The row's own shape for its place in the group (see [routineRowCorners]). */
internal fun RowCorners.toShape(): RoundedCornerShape =
    RoundedCornerShape(topStart = top.dp, topEnd = top.dp, bottomEnd = bottom.dp, bottomStart = bottom.dp)

/** From the edge of the card that holds the rows to the rows, and from a row's edge to its cover: all concentric. */
internal val RoutineRowInset = 6.dp
private val RowRadius = 26.dp

/** The corners of a routine row, for the page that opens out of it. */
internal val RoutineRowRadius: Dp get() = RowRadius
private val CoverRadius = 20.dp
private val CoverWidth = 80.dp

/**
 * One routine of the list, plain in the card that holds it: a cover on the left (its photo, or its colour, with its
 * number) and the name, the days and the muscles or the expiry on the right. [number] is its place in the list.
 * Swiped, a shape is born under it and draws back while its text stays where it is.
 */
@Composable
internal fun RoutineRow(
    planWithDetails: PlanWithDetails,
    number: Int,
    cover: Pair<Color, Color>,
    colors: RedesignColors,
    languageCode: String,
    isToday: Boolean,
    isArchived: Boolean,
    isSelectionMode: Boolean,
    isSelected: Boolean,
    isReordering: Boolean,
    startToEnd: QuickSwipeAction?,
    endToStart: QuickSwipeAction?,
    onSwiped: (SwipeToDismissBoxValue) -> Unit,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    /** While the order is being changed; null at the ends. */
    onMoveUp: (() -> Unit)?,
    onMoveDown: (() -> Unit)?,
    modifier: Modifier = Modifier,
    /** It is the one open beside the list. */
    isOpen: Boolean = false
) {
    val press = rememberRedesignPress()
    val shape = press.deform(RoundedCornerShape(RowRadius))
    val tint = colors.accent.copy(alpha = if (colors.material) 0.14f else 0.10f)
    val rim = colors.accent.copy(alpha = if (colors.material) 0.22f else 0.16f)
    ShrinkSwipeBox(
        startToEnd = startToEnd,
        endToStart = endToStart,
        onSwiped = onSwiped,
        radius = RowRadius,
        modifier = modifier.fillMaxWidth().pressShrink(press),
        surface = { swipe ->
            Box(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = if (isSelected || isOpen) 1f else (abs(swipe.offset) / 24.dp.toPx()).coerceAtMost(1f) }
                    .background(if (isOpen) colors.accent.copy(alpha = OpenTint) else tint, shape)
                    .border(1.dp, if (isSelected || isOpen) colors.accent else rim, shape)
            )
        }
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .clip(shape)
                .redesignClick(
                    press,
                    onLongClickLabel = if (isSelectionMode) null else stringResource(Res.string.home_preview),
                    onLongClick = onLongClick,
                    // The whole row is for dragging then
                    enabled = !isReordering,
                    onClick = onClick
                )
                .then(if (isSelectionMode || isOpen) Modifier.semantics { selected = isSelected || isOpen } else Modifier)
        ) {
            RoutineRowContent(planWithDetails, number, cover, colors, languageCode, isToday, isArchived, isSelected, showWeek = !isReordering) {
                if (isReordering && (onMoveUp != null || onMoveDown != null)) MoveArrows(colors, onMoveUp, onMoveDown)
            }
        }
    }
}

/** How much of the accent is on the row of a list that is open beside it. */
internal const val OpenTint = 0.17f

/** What a routine's row shows, on its own: the window a held row grows into starts with the same. */
@Composable
internal fun RoutineRowContent(
    planWithDetails: PlanWithDetails,
    number: Int,
    cover: Pair<Color, Color>,
    colors: RedesignColors,
    languageCode: String,
    isToday: Boolean,
    isArchived: Boolean,
    isSelected: Boolean = false,
    /** Off while the arrows need the room: the name matters more. */
    showWeek: Boolean = true,
    trailing: @Composable () -> Unit = {}
) {
    val plan = planWithDetails.plan
    val days = remember(plan.giorniSettimana) { scheduledDayIndexes(plan.giorniSettimana) }
    val muscles = remember(planWithDetails.exercises) {
        planWithDetails.exercises.map { it.exercise.categoria }.distinct().filter { it.isNotBlank() }
    }
    Box(Modifier.fillMaxWidth()) {
        // The cover takes the row's height (no intrinsic measuring: the photo loader would not allow it)
        Box(Modifier.matchParentSize()) {
            RoutineCover(planWithDetails, number, cover, colors, isToday = isToday, isSelected = isSelected)
        }
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 88.dp).padding(start = 98.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f).padding(end = 10.dp, top = 8.dp, bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = plan.nome, fontSize = 18.sp, lineHeight = 22.sp, fontWeight = FontWeight.Bold,
                        color = if (isSelected) colors.accent else colors.on, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (showWeek && LocalAdvancedProgramming.current && plan.weeksCount > 1) WeekPill(plan.currentWeek, plan.weeksCount, colors)
                }
                if (days.isNotEmpty()) RowDays(days, colors)
                RoutineLine(planWithDetails, muscles, isArchived, colors, languageCode)
            }
            trailing()
        }
    }
}

/** Colour, faint shape and number are always drawn: they show through when the photo is missing (a restored backup). */
@Composable
private fun RoutineCover(
    planWithDetails: PlanWithDetails,
    number: Int,
    cover: Pair<Color, Color>,
    colors: RedesignColors,
    isToday: Boolean,
    isSelected: Boolean
) {
    val planImage = LocalPlanImage.current
    val imageUri = (planWithDetails.images.firstOrNull()?.imageUri ?: planWithDetails.plan.imageUri).takeIf { planImage != null }
    val (body, ink) = cover
    Box(
        modifier = Modifier
            .padding(RoutineRowInset)
            .width(CoverWidth)
            .fillMaxHeight()
            .clip(RoundedCornerShape(CoverRadius))
            .background(if (isSelected) colors.pick else body),
        contentAlignment = Alignment.Center
    ) {
        if (isSelected) {
            Icon(Icons.Rounded.Check, contentDescription = null, tint = colors.onPick, modifier = Modifier.size(28.dp))
            return@Box
        }
        Box(
            Modifier
                .align(Alignment.TopEnd)
                .offset(x = 22.dp, y = (-22).dp)
                .size(72.dp)
                .rotate(20f)
                .background(ink.copy(alpha = 0.08f), RoundedCornerShape(26.dp))
        )
        // With a photo the number is in its badge, so a photo that is missing leaves one number and not two
        if (imageUri == null) Text(
            "$number", fontSize = 32.sp, lineHeight = 36.sp, fontWeight = FontWeight.ExtraBold, color = ink,
            modifier = Modifier.align(Alignment.BottomStart).padding(start = 12.dp, bottom = 4.dp)
        )
        if (imageUri != null && planImage != null) {
            planImage(imageUri, Modifier.fillMaxSize())
            Box(
                Modifier.align(Alignment.BottomEnd).padding(6.dp).size(28.dp).background(body, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text("$number", fontSize = 13.sp, lineHeight = 16.sp, fontWeight = FontWeight.Bold, color = ink, maxLines = 1)
            }
        }
        if (isToday) Text(
            text = stringResource(Res.string.today).uppercaseUi(),
            fontSize = 11.sp, lineHeight = 14.sp, fontWeight = FontWeight.ExtraBold, color = TintInk,
            maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(6.dp)
                .background(Color.White, CircleShape)
                .padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
private fun WeekPill(week: Int, weeks: Int, colors: RedesignColors) = Text(
    text = stringResource(Res.string.week_short, week) + "/" + weeks,
    fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Bold, color = colors.on, maxLines = 1, softWrap = false,
    modifier = Modifier.background(colors.track, CircleShape).padding(horizontal = 8.dp, vertical = 3.dp)
)

/** The seven days, the planned ones filled. They shrink on narrow rows instead of pushing the weekend out. */
@Composable
private fun RowDays(days: Set<Int>, colors: RedesignColors) {
    val names = days.sorted().map { shortDayName(DayOfWeek.entries[it]) }.joinToString()
    Row(Modifier.clearAndSetSemantics { contentDescription = names }, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        DayOfWeek.entries.forEachIndexed { index, day ->
            val on = index in days
            Box(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .widthIn(max = 20.dp)
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .then(if (on) Modifier.dayChip(true, colors) else Modifier.border(1.dp, colors.onVariant.copy(alpha = 0.4f), RoundedCornerShape(5.dp))),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    narrowDayName(day).uppercaseUi(), fontSize = 11.sp, lineHeight = 13.sp, fontWeight = FontWeight.Bold,
                    color = colors.dayInk(on), maxLines = 1, softWrap = false
                )
            }
        }
    }
}

/** What the routine trains and how many exercises; when it ends, if it does; when it was made, once archived. */
@Composable
private fun RoutineLine(
    planWithDetails: PlanWithDetails,
    muscles: List<String>,
    isArchived: Boolean,
    colors: RedesignColors,
    languageCode: String
) {
    val plan = planWithDetails.plan
    val expiry = plan.dataFine
    val count = planWithDetails.exercises.size
    val text = when {
        expiry != null -> stringResource(Res.string.expires) + " " + DateFormatter.format(expiry)
        isArchived -> stringResource(Res.string.created_on) + " " + DateFormatter.format(plan.dataInizio)
        else -> {
            val countText = pluralStringResource(Res.plurals.routine_exercises_count, count, count)
            val names = muscles.joinToString(" · ") { ExerciseTranslations.translateCategory(it, languageCode) }
            if (names.isBlank()) countText else "$names — $countText"
        }
    }
    Text(
        text = text, fontSize = 13.sp, lineHeight = 16.sp,
        fontWeight = if (expiry != null) FontWeight.Bold else FontWeight.SemiBold,
        color = when {
            expiry == null -> colors.onVariant
            expiry < Clock.System.now().toEpochMilliseconds() -> MaterialTheme.colorScheme.error
            else -> colors.accent
        },
        maxLines = 1, overflow = TextOverflow.Ellipsis
    )
}

/** Up and down in one pill; at the ends the arrow that leads nowhere fades. */
@Composable
private fun MoveArrows(colors: RedesignColors, onUp: (() -> Unit)?, onDown: (() -> Unit)?) = Row(
    Modifier.padding(end = 10.dp).clip(CircleShape).background(colors.track), verticalAlignment = Alignment.CenterVertically
) {
    MoveButton(Icons.Rounded.KeyboardArrowUp, stringResource(Res.string.move_up), colors, onUp)
    Box(Modifier.size(width = 1.dp, height = 20.dp).background(colors.separator))
    MoveButton(Icons.Rounded.KeyboardArrowDown, stringResource(Res.string.move_down), colors, onDown)
}

@Composable
private fun MoveButton(icon: ImageVector, description: String, colors: RedesignColors, onClick: (() -> Unit)?) = Box(
    Modifier.size(width = 40.dp, height = 44.dp).redesignPress(enabled = onClick != null, role = Role.Button, onClick = { onClick?.invoke() }),
    contentAlignment = Alignment.Center
) {
    Icon(icon, contentDescription = description, tint = colors.on.copy(alpha = if (onClick != null) 1f else 0.3f), modifier = Modifier.size(22.dp))
}

private class OrderMove {
    var index = -1
    var top = 0f
    val shift = mutableFloatStateOf(0f)
    var job: Job? = null
}

/**
 * A row of a plain column slides to its new place when its [index] changes (moved, or another one left); what only
 * pushes the whole column leaves it alone.
 */
@Composable
internal fun Modifier.slidesToPlace(index: Int, enabled: Boolean = true): Modifier {
    val move = remember { OrderMove() }
    val scope = rememberCoroutineScope()
    return this
        .onPlaced {
            val top = it.positionInParent().y
            if (enabled && move.index >= 0 && move.index != index && top != move.top) {
                move.shift.floatValue += move.top - top
                move.job?.cancel()
                move.job = scope.launch {
                    animate(move.shift.floatValue, 0f, animationSpec = tween(RedesignMotion.OPEN, easing = RedesignMotion.Smooth)) { at, _ ->
                        move.shift.floatValue = at
                    }
                }
            }
            move.index = index
            move.top = top
        }
        .graphicsLayer { translationY = move.shift.floatValue }
}
