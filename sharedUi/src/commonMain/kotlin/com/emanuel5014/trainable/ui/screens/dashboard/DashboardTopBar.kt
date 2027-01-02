package com.emanuel5014.trainable.ui.screens.dashboard

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Box
import com.emanuel5014.trainable.ui.redesign.InLeftColumn
import com.emanuel5014.trainable.ui.redesign.InRightColumn
import com.emanuel5014.trainable.ui.redesign.PageColumns
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.data.model.ProfileLook
import com.emanuel5014.trainable.domain.guide.FirstStep
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.dashboard_date
import com.emanuel5014.trainable.sharedui.resources.expired
import com.emanuel5014.trainable.sharedui.resources.gym_membership
import com.emanuel5014.trainable.sharedui.resources.membership_title
import com.emanuel5014.trainable.sharedui.resources.membership_until
import com.emanuel5014.trainable.sharedui.resources.tap_to_set
import com.emanuel5014.trainable.ui.guide.GuideTip
import com.emanuel5014.trainable.ui.guide.guideAnchor
import com.emanuel5014.trainable.ui.guide.guideFirstStepsShown
import com.emanuel5014.trainable.ui.guide.guideStepDone
import com.emanuel5014.trainable.ui.profile.ProfileAvatar
import com.emanuel5014.trainable.ui.redesign.Redesign
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.redesign.SectionHeader
import com.emanuel5014.trainable.ui.redesign.SectionTopBar
import com.emanuel5014.trainable.ui.redesign.TopBarProgress
import com.emanuel5014.trainable.ui.redesign.pivotAction
import com.emanuel5014.trainable.ui.redesign.pivotActionContent
import com.emanuel5014.trainable.ui.redesign.topControl
import com.emanuel5014.trainable.ui.screens.history.MonthCalendar
import com.emanuel5014.trainable.ui.theme.Error
import com.emanuel5014.trainable.ui.util.DateFormatter
import com.emanuel5014.trainable.ui.util.uppercaseUi
import kotlin.time.Clock
import kotlinx.datetime.LocalDate
import kotlinx.datetime.isoDayNumber
import org.jetbrains.compose.resources.stringResource

/** The membership chip at its widest, at the top of the page; it shrinks to the avatar as the page scrolls. */
private val ChipWide = 178.dp

/**
 * The Dashboard's top bar, over the page: the logo (three taps open the physical checks), the small title that
 * appears as the big one scrolls away ([titleAlpha]) and the membership chip that shrinks to its avatar ([collapse]
 * 0 → 1).
 */
@Composable
internal fun DashboardTopBar(
    collapse: Float,
    titleAlpha: Float,
    title: String,
    colors: RedesignColors,
    username: String,
    profile: ProfileLook,
    avatarPhoto: ImageBitmap?,
    expiryMillis: Long?,
    onLogoTripleClick: () -> Unit,
    onMembershipClick: () -> Unit,
    /** The two columns of a wide window: the chip is then at the end of the right one. */
    columns: PageColumns?,
    modifier: Modifier = Modifier
) {
    val chip: @Composable (Modifier) -> Unit = { place ->
        MembershipChip(
            width = lerp(ChipWide, Redesign.TopControl, collapse),
            textAlpha = (1f - collapse * 2f).coerceIn(0f, 1f),
            colors = colors,
            username = username,
            profile = profile,
            avatarPhoto = avatarPhoto,
            expiryMillis = expiryMillis,
            onClick = onMembershipClick,
            modifier = place
        )
    }
    InLeftColumn(columns) { SectionTopBar(
        title = title,
        titleAlpha = { titleAlpha },
        colors = colors,
        modifier = modifier,
        onLogoTripleClick = onLogoTripleClick,
        // The logo sits right above the first-steps card: its tip waits until that card is gone. It is part of the
        // bar, which hides from the guide what scrolls under it
        logoModifier = Modifier.guideAnchor(GuideTip.DashboardLogo, enabled = guideStepDone(FirstStep.Set) && !guideFirstStepsShown(), onCover = true)
    ) { if (columns == null) chip(Modifier.align(Alignment.CenterEnd)) } }
    if (columns != null) InRightColumn(columns) {
        Box(modifier.fillMaxWidth().height(Redesign.TopBarHeight).padding(horizontal = Redesign.Margin)) { chip(Modifier.align(Alignment.CenterEnd)) }
    }
}

/** A day as the Dashboard writes it: weekday, day and month. */
@Composable
internal fun dashboardDate(day: LocalDate): String {
    val weekdays = remember { MonthCalendar.weekdayNames() }
    val months = remember { MonthCalendar.monthNames() }
    return stringResource(
        Res.string.dashboard_date,
        weekdays.getOrElse(day.dayOfWeek.isoDayNumber - 1) { "" },
        day.day,
        months.getOrElse(day.month.ordinal) { "" }
    )
}

/** The head of the Dashboard: today's date over the big title. */
@Composable
internal fun DashboardHeader(
    today: LocalDate,
    title: String,
    next: String,
    onNext: () -> Unit,
    colors: RedesignColors,
    bar: TopBarProgress,
    modifier: Modifier = Modifier
) {
    SectionHeader(eyebrow = dashboardDate(today), title = title, next = next, onNext = onNext, colors = colors, bar = bar, modifier = modifier)
}

/**
 * The gym membership as a chip, tinted with the accent and ringed by it in Ritmo, only outlined in Material: the user's avatar (in red once the membership is over), the name and until when
 * it is valid. Tapping it opens the membership sheet.
 */
@Composable
private fun MembershipChip(
    width: Dp,
    textAlpha: Float,
    colors: RedesignColors,
    username: String,
    profile: ProfileLook,
    avatarPhoto: ImageBitmap?,
    expiryMillis: Long?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val expired = expiryMillis != null && expiryMillis < Clock.System.now().toEpochMilliseconds()
    val line = when {
        expiryMillis == null -> stringResource(Res.string.tap_to_set)
        expired -> stringResource(Res.string.expired)
        else -> stringResource(Res.string.membership_until, DateFormatter.format(expiryMillis))
    }
    val membership = stringResource(Res.string.gym_membership)
    Row(
        modifier = modifier
            .pivotAction(width)
            .height(Redesign.TopControl)
            .topControl(
                body = if (colors.material) Color.Transparent else colors.accent.copy(alpha = if (colors.dark) 0.18f else 0.12f),
                border = BorderStroke(1.dp, if (colors.material) colors.separator else colors.accent),
                onClickLabel = membership, onClick = onClick
            )
            .pivotActionContent()
            .padding(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (expired) {
            ProfileAvatar(
                look = profile,
                name = username,
                photo = avatarPhoto,
                size = 36.dp,
                fill = SolidColor(Error),
                ink = Color.White
            )
        } else {
            ProfileAvatar(look = profile, name = username, photo = avatarPhoto, size = 36.dp, colors = colors)
        }
        if (textAlpha > 0f) {
            Spacer(Modifier.width(8.dp))
            // The chip is as tall as its picture, so its two lines stop growing before they leave it
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, density.fontScale.coerceAtMost(1.2f))) {
                Column(Modifier.weight(1f).alpha(textAlpha)) {
                    Text(
                        text = stringResource(Res.string.membership_title).let { if (colors.material) it else it.uppercaseUi() },
                        fontSize = 12.sp,
                        lineHeight = 15.sp,
                        fontWeight = FontWeight(650),
                        letterSpacing = if (colors.material) 0.1.sp else 0.5.sp,
                        color = colors.on,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = line,
                        fontSize = 11.sp,
                        lineHeight = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (expired) Error else colors.onVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Icon(
                Icons.Rounded.KeyboardArrowDown, contentDescription = null, tint = colors.onVariant,
                modifier = Modifier.padding(start = 2.dp, end = 6.dp).size(16.dp).alpha(textAlpha)
            )
        }
    }
}
