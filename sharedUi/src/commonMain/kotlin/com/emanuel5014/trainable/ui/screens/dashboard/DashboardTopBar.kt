package com.emanuel5014.trainable.ui.screens.dashboard

import com.emanuel5014.trainable.ui.redesign.redesignPress
import com.emanuel5014.trainable.sharedui.resources.home_gym
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.layout.layout
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.data.model.GlassPart
import com.emanuel5014.trainable.data.model.ProfileLook
import com.emanuel5014.trainable.ui.profile.ProfileAvatar
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import com.emanuel5014.trainable.domain.guide.FirstStep
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.dashboard_date
import com.emanuel5014.trainable.sharedui.resources.expired
import com.emanuel5014.trainable.sharedui.resources.gym_membership
import com.emanuel5014.trainable.sharedui.resources.ic_app_logo
import com.emanuel5014.trainable.sharedui.resources.membership_until
import com.emanuel5014.trainable.sharedui.resources.selected
import com.emanuel5014.trainable.sharedui.resources.tap_to_set
import com.emanuel5014.trainable.ui.guide.GuideTip
import com.emanuel5014.trainable.ui.guide.guideAnchor
import com.emanuel5014.trainable.ui.guide.guideFirstStepsShown
import com.emanuel5014.trainable.ui.guide.guideStepDone
import com.emanuel5014.trainable.ui.redesign.Redesign
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.screens.history.MonthCalendar
import com.emanuel5014.trainable.ui.theme.Error
import com.emanuel5014.trainable.ui.theme.LocalGlassSettings
import com.emanuel5014.trainable.ui.theme.headerGlass
import com.emanuel5014.trainable.ui.util.DateFormatter
import com.emanuel5014.trainable.ui.util.uppercaseUi
import kotlinx.datetime.LocalDate
import kotlinx.datetime.isoDayNumber
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Clock

/** The membership chip at its widest, at the top of the page; it shrinks to the avatar as the page scrolls. */
private val ChipWide = 178.dp

/**
 * The Dashboard's top bar, over the page: the logo (three taps open the physical checks), the small title that
 * appears as the big one scrolls away ([titleAlpha]) and the membership chip that shrinks to its avatar ([collapse]
 * 0 → 1). While cards are selected it holds their count and the delete and close buttons instead.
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
    isSelectionMode: Boolean,
    selectedCount: Int,
    onClearSelection: () -> Unit,
    onDeleteSelection: () -> Unit,
    onLogoTripleClick: () -> Unit,
    onMembershipClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier
            .fillMaxWidth()
            .height(Redesign.TopBarHeight)
            .padding(horizontal = Redesign.Margin)
    ) {
        if (isSelectionMode) {
            Text(
                text = "$selectedCount ${stringResource(Res.string.selected)}",
                fontSize = 22.sp,
                fontWeight = FontWeight.ExtraBold,
                color = colors.on,
                maxLines = 1,
                modifier = Modifier.align(Alignment.CenterStart)
            )
            Row(Modifier.align(Alignment.CenterEnd), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TopCircleButton(Icons.Rounded.DeleteSweep, null, colors, tint = Error, onClick = onDeleteSelection)
                TopCircleButton(Icons.Rounded.Close, null, colors, onClick = onClearSelection)
            }
            return@Box
        }

        GradientLogo(
            colors = colors,
            onTripleClick = onLogoTripleClick,
            modifier = Modifier
                .align(Alignment.CenterStart)
                // The logo sits right above the first-steps card: its tip waits until that card is gone
                .guideAnchor(GuideTip.DashboardLogo, enabled = guideStepDone(FirstStep.Set) && !guideFirstStepsShown())
        )

        Text(
            text = title,
            fontSize = 19.sp,
            lineHeight = 24.sp,
            fontWeight = FontWeight.Medium,
            color = colors.on,
            textAlign = TextAlign.Center,
            maxLines = 1,
            modifier = Modifier.align(Alignment.Center).alpha(titleAlpha)
        )

        MembershipChip(
            width = lerp(ChipWide, Redesign.TopControl, collapse),
            textAlpha = (1f - collapse * 2f).coerceIn(0f, 1f),
            colors = colors,
            username = username,
            profile = profile,
            avatarPhoto = avatarPhoto,
            expiryMillis = expiryMillis,
            onClick = onMembershipClick,
            modifier = Modifier.align(Alignment.CenterEnd)
        )
    }
}

/**
 * The date, and under it the big title of the page with the name of the next tab beside it in grey, cut by the edge of
 * the screen: a tap goes there. They fade with [titleAlpha] as the small title takes over in the bar.
 */
@Composable
internal fun DashboardHeader(
    today: LocalDate,
    title: String,
    next: String,
    onNext: () -> Unit,
    colors: RedesignColors,
    titleAlpha: () -> Float,
    modifier: Modifier = Modifier
) {
    val weekdays = remember { MonthCalendar.weekdayNames() }
    val months = remember { MonthCalendar.monthNames() }
    val date = stringResource(
        Res.string.dashboard_date,
        weekdays.getOrElse(today.dayOfWeek.isoDayNumber - 1) { "" },
        today.day,
        months.getOrElse(today.month.ordinal) { "" }
    )
    Column(modifier) {
        Text(
            text = if (colors.material) date else date.uppercaseUi(),
            fontSize = 12.sp,
            lineHeight = 16.sp,
            fontWeight = if (colors.material) FontWeight.Medium else FontWeight(650),
            letterSpacing = if (colors.material) 0.1.sp else 1.4.sp,
            color = colors.accent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Row(
            // As wide as it needs: the next title runs past the margin and off the screen
            modifier = Modifier
                .graphicsLayer { alpha = titleAlpha() }
                .layout { measurable, constraints ->
                    val row = measurable.measure(constraints.copy(minWidth = 0, maxWidth = Constraints.Infinity))
                    layout(constraints.maxWidth, row.height) { row.placeRelative(0, 0) }
                },
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = title, fontSize = 46.sp, lineHeight = 52.sp, fontWeight = FontWeight.Medium, letterSpacing = (-1.2).sp,
                color = colors.on, maxLines = 1, softWrap = false, modifier = Modifier.semantics { heading() }
            )
            Text(
                text = next, fontSize = 46.sp, lineHeight = 52.sp, fontWeight = FontWeight.Normal, letterSpacing = (-1.2).sp,
                color = colors.onVariant.copy(alpha = 0.55f), maxLines = 1, softWrap = false,
                modifier = Modifier.clickable(
                    interactionSource = remember { MutableInteractionSource() }, indication = null, role = Role.Button, onClick = onNext
                )
            )
        }
    }
}

/** The app's mark in the theme's gradient; three quick taps open the physical checks. */
@Composable
private fun GradientLogo(colors: RedesignColors, onTripleClick: () -> Unit, modifier: Modifier = Modifier) {
    var clicks by remember { mutableIntStateOf(0) }
    var lastClick by remember { mutableLongStateOf(0L) }
    val brush = colors.gradient
    Icon(
        painter = painterResource(Res.drawable.ic_app_logo),
        contentDescription = "Trainable Logo",
        tint = Color.Black,
        modifier = modifier
            .size(36.dp)
            .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
            .drawWithContent {
                drawContent()
                drawRect(brush, blendMode = BlendMode.SrcIn)
            }
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                val now = Clock.System.now().toEpochMilliseconds()
                clicks = if (now - lastClick < 500L) clicks + 1 else 1
                lastClick = now
                if (clicks >= 3) {
                    clicks = 0
                    onTripleClick()
                }
            }
    )
}

/** The membership chip: tinted with the accent and ringed by it in Ritmo, only outlined in Material, glass when it is on. */
@Composable
private fun Modifier.chipSurface(colors: RedesignColors): Modifier = when {
    LocalGlassSettings.current.isOn(GlassPart.HeaderButtons) -> headerGlass().clip(CircleShape)
    colors.material -> border(1.dp, colors.separator, CircleShape).clip(CircleShape)
    else -> background(colors.accent.copy(alpha = if (colors.dark) 0.18f else 0.12f), CircleShape)
        .border(1.dp, colors.accent, CircleShape).clip(CircleShape)
}

/** The surface of a top control: the header glass when the user has it on, otherwise the card colour. */
@Composable
private fun Modifier.topControlSurface(colors: RedesignColors): Modifier =
    if (LocalGlassSettings.current.isOn(GlassPart.HeaderButtons)) headerGlass().clip(CircleShape)
    else clip(CircleShape).background(colors.cardHigh)

@Composable
internal fun TopCircleButton(
    icon: ImageVector,
    description: String?,
    colors: RedesignColors,
    tint: Color = colors.on,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(Redesign.TopControl)
            .topControlSurface(colors)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = description, tint = tint, modifier = Modifier.size(22.dp))
    }
}

/**
 * The gym membership as a chip: the user's avatar (in red once the membership is over), the name and until when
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
            .width(width)
            .height(Redesign.TopControl)
            .chipSurface(colors)
            .redesignPress(role = Role.Button, onClickLabel = membership, onClick = onClick)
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
                        text = stringResource(Res.string.home_gym).let { if (colors.material) it else it.uppercaseUi() },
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
