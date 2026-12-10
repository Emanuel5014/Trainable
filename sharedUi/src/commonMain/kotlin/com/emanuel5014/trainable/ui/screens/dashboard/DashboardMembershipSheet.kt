package com.emanuel5014.trainable.ui.screens.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.data.model.ProfileLook
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.cancel
import com.emanuel5014.trainable.sharedui.resources.month_1
import com.emanuel5014.trainable.sharedui.resources.membership_choose_date
import com.emanuel5014.trainable.sharedui.resources.membership_customize
import com.emanuel5014.trainable.sharedui.resources.membership_remove
import com.emanuel5014.trainable.sharedui.resources.membership_title
import com.emanuel5014.trainable.sharedui.resources.months_3
import com.emanuel5014.trainable.sharedui.resources.months_6
import com.emanuel5014.trainable.sharedui.resources.quick_renewal
import com.emanuel5014.trainable.sharedui.resources.year_1
import com.emanuel5014.trainable.ui.profile.MembershipCard
import com.emanuel5014.trainable.ui.redesign.Redesign
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.theme.Error
import com.emanuel5014.trainable.ui.util.uppercaseUi
import org.jetbrains.compose.resources.stringResource

/** The quick renewals: what the button says and how many months it adds. */
private val Renewals = listOf(Res.string.month_1 to 1, Res.string.months_3 to 3, Res.string.months_6 to 6, Res.string.year_1 to 12)

/**
 * The membership, opened from the Dashboard chip: the card as it looks (where it stands today is on it), the quick
 * renewals, a date of the user's choice, the way to the card's look in Settings and, once set, its removal.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MembershipSheet(
    look: ProfileLook,
    name: String,
    expiryMillis: Long?,
    avatarPhoto: ImageBitmap?,
    cardPhoto: ImageBitmap?,
    colors: RedesignColors,
    onRenew: (months: Int) -> Unit,
    onChooseDate: () -> Unit,
    onRemove: () -> Unit,
    onCustomize: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = 44.dp, topEnd = 44.dp),
        containerColor = colors.cardHigh
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Redesign.Margin)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(Res.string.membership_title).uppercaseUi(),
                    fontSize = 22.sp,
                    lineHeight = 26.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = colors.on,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .size(Redesign.TopControl)
                        .clip(CircleShape)
                        .background(colors.track)
                        .clickable(role = Role.Button, onClick = onDismiss),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = stringResource(Res.string.cancel), tint = colors.on, modifier = Modifier.size(22.dp))
                }
            }

            MembershipCard(
                look = look,
                name = name,
                expiryMillis = expiryMillis,
                avatarPhoto = avatarPhoto,
                cardPhoto = cardPhoto,
                modifier = Modifier.padding(top = 4.dp, bottom = 4.dp)
            )

            Text(
                text = stringResource(Res.string.quick_renewal).uppercaseUi(),
                fontSize = 11.sp,
                lineHeight = 15.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.6.sp,
                color = colors.onVariant,
                modifier = Modifier.padding(start = 4.dp, top = 8.dp)
            )
            Renewals.chunked(2).forEach { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    pair.forEach { (label, months) ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(24.dp))
                                .background(colors.gradient)
                                .clickable(role = Role.Button) { onRenew(months) }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "+ ${stringResource(label)}",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = colors.onGradientStart,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .padding(top = 8.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(Redesign.RowRadius))
                    .background(colors.rowBackground)
            ) {
                SheetRow(Icons.Rounded.CalendarMonth, stringResource(Res.string.membership_choose_date), colors, onClick = onChooseDate)
                RowSeparator(colors)
                SheetRow(Icons.Rounded.Palette, stringResource(Res.string.membership_customize), colors, chevron = true, onClick = onCustomize)
                if (expiryMillis != null) {
                    RowSeparator(colors)
                    SheetRow(Icons.Rounded.Delete, stringResource(Res.string.membership_remove), colors, tint = Error, onClick = onRemove)
                }
            }
        }
    }
}

@Composable
private fun SheetRow(
    icon: ImageVector,
    label: String,
    colors: RedesignColors,
    tint: Color = colors.on,
    chevron: Boolean = false,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.size(32.dp).clip(CircleShape).background(colors.track),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(14.dp))
        Text(
            text = label,
            fontSize = 16.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.Bold,
            color = tint,
            modifier = Modifier.weight(1f)
        )
        if (chevron) {
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = colors.onVariant, modifier = Modifier.size(22.dp))
        }
    }
}

@Composable
private fun RowSeparator(colors: RedesignColors) {
    Box(Modifier.fillMaxWidth().padding(start = 60.dp).height(1.dp).background(colors.separator))
}
