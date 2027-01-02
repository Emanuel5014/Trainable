package com.emanuel5014.trainable.ui.components.journal

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.domain.journal.JournalRating
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.journal_not_rated
import com.emanuel5014.trainable.sharedui.resources.journal_rating_1
import com.emanuel5014.trainable.sharedui.resources.journal_rating_2
import com.emanuel5014.trainable.sharedui.resources.journal_rating_3
import com.emanuel5014.trainable.sharedui.resources.journal_rating_4
import com.emanuel5014.trainable.sharedui.resources.journal_rating_5
import com.emanuel5014.trainable.sharedui.resources.journal_rating_cd
import com.emanuel5014.trainable.ui.redesign.SmallBadge
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource

/** Gap between two stars lighting up one after the other. */
private const val STAGGER_MS = 30L

@Composable
fun ratingLabel(rating: Int): String = stringResource(
    when (rating) {
        1 -> Res.string.journal_rating_1
        2 -> Res.string.journal_rating_2
        3 -> Res.string.journal_rating_3
        4 -> Res.string.journal_rating_4
        else -> Res.string.journal_rating_5
    }
)

/** "★ 4": a rating as small as a chip, for lists. */
@Composable
fun RatingPill(rating: Int, modifier: Modifier = Modifier) {
    val description = stringResource(Res.string.journal_rating_cd, rating)
    SmallBadge("$rating", rememberRedesignColors(), modifier.clearAndSetSemantics { contentDescription = description }, strong = true, icon = Icons.Rounded.Star)
}

/**
 * Five stars in a row. Tapping star n rates the workout n (stars 1..n light up in a quick cascade with a springy pop) and tapping the
 * chosen star again clears the rating. With [readOnly] it is only a row of small stars with its name: no tapping.
 */
@Composable
fun RatingStars(
    rating: Int?,
    onRatingChange: (Int?) -> Unit,
    modifier: Modifier = Modifier,
    hapticEnabled: Boolean = true,
    readOnly: Boolean = false
) {
    val colors = rememberRedesignColors()
    if (readOnly) {
        val description = rating?.let { stringResource(Res.string.journal_rating_cd, it) }
        Row(
            modifier = modifier.clearAndSetSemantics { description?.let { contentDescription = it } },
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            for (star in JournalRating.MIN..JournalRating.MAX) {
                Icon(
                    imageVector = if (rating != null && star <= rating) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                    contentDescription = null,
                    tint = if (rating != null && star <= rating) colors.accent else colors.onVariant,
                    modifier = Modifier.size(22.dp)
                )
            }
            if (rating != null) Text(
                ratingLabel(rating), fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold, color = colors.on, modifier = Modifier.padding(start = 10.dp)
            )
        }
        return
    }

    val haptic = LocalHapticFeedback.current
    // The stars that were already lit stay still: the cascade starts at the first one that is new
    val previous = remember { intArrayOf(rating ?: 0) }
    val firstNew = previous[0] + 1
    SideEffect { previous[0] = rating ?: 0 }

    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Row(modifier = Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            for (star in JournalRating.MIN..JournalRating.MAX) {
                StarButton(
                    star = star,
                    filled = rating != null && star <= rating,
                    chosen = star == rating,
                    stagger = (star - firstNew).coerceAtLeast(0) * STAGGER_MS,
                    onClick = {
                        if (hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onRatingChange(if (rating == star) null else star)
                    }
                )
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        AnimatedContent(
            targetState = rating,
            transitionSpec = {
                (fadeIn(tween(160)) + slideInVertically(tween(160)) { it / 3 }) togetherWith fadeOut(tween(90))
            },
            label = "ratingLabel"
        ) { shown ->
            Text(
                text = if (shown != null) ratingLabel(shown) else stringResource(Res.string.journal_not_rated),
                fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold, color = if (shown != null) colors.on else colors.onVariant
            )
        }
    }
}

@Composable
private fun StarButton(
    star: Int,
    filled: Boolean,
    chosen: Boolean,
    stagger: Long,
    onClick: () -> Unit
) {
    val colors = rememberRedesignColors()
    val tint by animateColorAsState(
        targetValue = if (filled) colors.accent else colors.onVariant,
        animationSpec = tween(durationMillis = 140, delayMillis = if (filled) stagger.toInt() else 0),
        label = "starTint"
    )

    // A little pop when the star lights up (not when the sheet opens with the stars already lit)
    val pop = remember { Animatable(1f) }
    val firstRun = remember { booleanArrayOf(true) }
    LaunchedEffect(filled) {
        val skip = firstRun[0]
        firstRun[0] = false
        if (filled && !skip) {
            delay(stagger)
            pop.animateTo(1.3f, tween(70))
            pop.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow))
        }
    }

    val description = stringResource(Res.string.journal_rating_cd, star)
    Box(
        modifier = Modifier
            .size(48.dp)
            .selectable(selected = chosen, interactionSource = null, indication = null, role = Role.RadioButton, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = if (filled) Icons.Rounded.Star else Icons.Rounded.StarBorder,
            contentDescription = null,
            tint = tint,
            modifier = Modifier
                .size(32.dp)
                .graphicsLayer {
                    scaleX = pop.value
                    scaleY = pop.value
                }
        )
    }
}
