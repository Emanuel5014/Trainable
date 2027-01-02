package com.emanuel5014.trainable.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import com.emanuel5014.trainable.ui.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.data.model.AvatarStyle
import com.emanuel5014.trainable.data.model.CardDecoration
import com.emanuel5014.trainable.data.model.ProfileLook
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.avatar_initials
import com.emanuel5014.trainable.sharedui.resources.avatar_photo
import com.emanuel5014.trainable.sharedui.resources.card_background
import com.emanuel5014.trainable.sharedui.resources.card_deco_default
import com.emanuel5014.trainable.sharedui.resources.card_deco_logo
import com.emanuel5014.trainable.sharedui.resources.card_deco_photo
import com.emanuel5014.trainable.sharedui.resources.nickname
import com.emanuel5014.trainable.sharedui.resources.nickname_clear
import com.emanuel5014.trainable.sharedui.resources.nickname_placeholder
import com.emanuel5014.trainable.sharedui.resources.nickname_text
import com.emanuel5014.trainable.sharedui.resources.profile_change_photo
import com.emanuel5014.trainable.sharedui.resources.profile_photo
import com.emanuel5014.trainable.sharedui.resources.profile_photo_text
import com.emanuel5014.trainable.sharedui.resources.profile_reset
import com.emanuel5014.trainable.sharedui.resources.profile_reset_text
import com.emanuel5014.trainable.sharedui.resources.profile_subtitle
import com.emanuel5014.trainable.sharedui.resources.profile_title
import com.emanuel5014.trainable.sharedui.resources.reset
import com.emanuel5014.trainable.ui.profile.MembershipCard
import com.emanuel5014.trainable.ui.profile.MembershipCardArt
import com.emanuel5014.trainable.ui.profile.ProfileAvatar
import com.emanuel5014.trainable.ui.profile.ProfilePhoto
import com.emanuel5014.trainable.ui.profile.rememberProfilePhoto
import com.emanuel5014.trainable.ui.profile.rememberProfilePhotoChooser
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.redesign.RedesignConfirm
import com.emanuel5014.trainable.ui.redesign.SheetButton
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import com.emanuel5014.trainable.ui.screens.settings.search.SettingKey
import com.emanuel5014.trainable.ui.screens.settings.search.settingsPanelTarget
import com.emanuel5014.trainable.ui.screens.settings.search.settingsTarget
import kotlinx.coroutines.flow.merge
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** The longest nickname that still fits on the card. */
private const val NICKNAME_MAX = 20

private val CardDecoration.label: StringResource
    get() = when (this) {
        CardDecoration.Shapes -> Res.string.card_deco_default
        CardDecoration.Logo -> Res.string.card_deco_logo
        CardDecoration.Photo -> Res.string.card_deco_photo
    }

/**
 * Settings › Profile: the membership card as it looks right now, then the profile photo (initials or a photo), the
 * nickname and the card's background. Every change shows on the card at once.
 */
@Composable
fun ProfileSettingsContent(onNavigateBack: () -> Unit, state: SettingsState) {
    val user by state.currentUser.collectAsState()
    val look by state.profileLook.collectAsState()
    val expiry by state.membershipExpiry.collectAsState()
    // Both photos are read even while not in use, so their options can show them
    val avatarPhoto = rememberProfilePhoto(ProfilePhoto.Avatar, look.avatarPhoto)
    val cardPhoto = rememberProfilePhoto(ProfilePhoto.Card, look.cardPhoto)
    val chooseAvatar = rememberProfilePhotoChooser(ProfilePhoto.Avatar, state::setAvatarPhoto)
    val chooseCard = rememberProfilePhotoChooser(ProfilePhoto.Card, state::setCardPhoto)

    // The nickname as typed: it is saved whenever it is not blank, and the card follows the typing
    var nickname by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(user) { if (nickname == null) user?.let { nickname = it.username } }
    val shownName = nickname?.trim()?.takeIf { it.isNotEmpty() } ?: user?.username ?: "Athlete"
    var confirmReset by remember { mutableStateOf(false) }

    SettingsPage(stringResource(Res.string.profile_title), onNavigateBack) {
        val colors = settingsColors()
        Text(
            stringResource(Res.string.profile_subtitle), fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium,
            color = LocalSettingsLook.current?.note ?: colors.onVariant, modifier = Modifier.padding(horizontal = 4.dp)
        )
        MembershipCard(look = look, name = shownName, expiryMillis = expiry, avatarPhoto = avatarPhoto, cardPhoto = cardPhoto)
        SettingsPanel(Modifier.settingsPanelTarget(SettingKey.ProfilePhoto)) {
            PickerLabel(stringResource(Res.string.profile_photo))
            PhotoSection(look, shownName, avatarPhoto, colors, onChoose = chooseAvatar, onStyle = state::setAvatarStyle)
        }
        SettingsPanel(Modifier.settingsPanelTarget(SettingKey.Nickname), spacing = 10.dp) {
            NicknameSection(nickname.orEmpty(), colors) { typed ->
                nickname = typed
                typed.trim().takeIf { it.isNotEmpty() && it != user?.username }?.let(state::updateUsername)
            }
        }
        SettingsPanel(Modifier.settingsPanelTarget(SettingKey.CardBackground)) {
            PickerLabel(stringResource(Res.string.card_background))
            DecorationRow(look = look, expiry = expiry, cardPhoto = cardPhoto, colors = colors) { decoration ->
                if (decoration == CardDecoration.Photo && cardPhoto == null) chooseCard() else state.setCardDecoration(decoration)
            }
            if (look.decoration == CardDecoration.Photo && cardPhoto != null) {
                SheetButton(stringResource(Res.string.profile_change_photo), colors, icon = Icons.Rounded.AddPhotoAlternate, onClick = chooseCard)
            }
        }
        Box(Modifier.settingsTarget(SettingKey.ProfileReset, inset = 0.dp).fillMaxWidth(), contentAlignment = Alignment.Center) {
            SheetButton(stringResource(Res.string.profile_reset), colors, icon = Icons.Rounded.RestartAlt, danger = true) { confirmReset = true }
        }
    }

    if (confirmReset) RedesignConfirm(
        stringResource(Res.string.profile_reset), stringResource(Res.string.profile_reset_text), stringResource(Res.string.reset),
        rememberRedesignColors(), onDismiss = { confirmReset = false }, danger = true
    ) {
        confirmReset = false
        state.resetProfileLook()
    }
}

/** The big avatar that opens the library, and the two kinds of avatar to pick from. */
@Composable
private fun PhotoSection(
    look: ProfileLook,
    name: String,
    photo: ImageBitmap?,
    colors: RedesignColors,
    onChoose: () -> Unit,
    onStyle: (AvatarStyle) -> Unit
) {
    val changePhoto = stringResource(Res.string.profile_change_photo)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box {
            Box(Modifier.clip(CircleShape).clickable(role = Role.Button, onClickLabel = changePhoto, onClick = onChoose)) {
                ProfileAvatar(look = look, name = name, photo = photo, size = 88.dp, colors = colors)
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(colors.cardMid)
                    .border(1.dp, colors.separator, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.PhotoCamera, contentDescription = null, tint = colors.on, modifier = Modifier.size(17.dp))
            }
        }
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = stringResource(Res.string.profile_photo_text),
                fontSize = 13.sp,
                lineHeight = 18.sp,
                fontWeight = FontWeight.Medium,
                color = colors.onVariant
            )
            SheetButton(changePhoto, colors, icon = Icons.Rounded.AddPhotoAlternate, onClick = onChoose)
        }
    }
    Box(Modifier.fillMaxWidth().padding(top = 4.dp).height(1.dp).background(colors.separator))
    Row(
        modifier = Modifier.fillMaxWidth().selectableGroup(),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        listOf(
            AvatarStyle.Initials to Res.string.avatar_initials,
            AvatarStyle.Photo to Res.string.avatar_photo
        ).forEach { (style, label) ->
            val selected = look.avatar == style && (style != AvatarStyle.Photo || photo != null)
            Column(
                modifier = Modifier
                    .width(72.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .selectable(selected = selected, role = Role.RadioButton) {
                        if (style == AvatarStyle.Photo && photo == null) onChoose() else onStyle(style)
                    }
                    .padding(vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .then(if (selected) Modifier.border(2.5.dp, colors.accent, CircleShape) else Modifier),
                    contentAlignment = Alignment.Center
                ) {
                    val inner = Modifier.scale(if (selected) 0.78f else 1f)
                    if (style == AvatarStyle.Photo && photo == null) {
                        Box(
                            modifier = inner.size(56.dp).clip(CircleShape).background(colors.track),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, tint = colors.on, modifier = Modifier.size(24.dp))
                        }
                    } else {
                        ProfileAvatar(look = look.copy(avatar = style), name = name, photo = photo, size = 56.dp, colors = colors, modifier = inner)
                    }
                }
                Text(
                    text = stringResource(label),
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                    color = if (selected) colors.on else colors.onVariant,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun NicknameSection(value: String, colors: RedesignColors, onValueChange: (String) -> Unit) {
    val clear = stringResource(Res.string.nickname_clear)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f)) { PickerLabel(stringResource(Res.string.nickname)) }
        Text(
            text = "${value.length}/$NICKNAME_MAX",
            fontSize = 12.sp,
            lineHeight = 16.sp,
            fontWeight = FontWeight.Bold,
            color = colors.onVariant
        )
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(26.dp))
            .background(colors.track)
            .padding(start = 20.dp, end = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val placeholder = stringResource(Res.string.nickname_placeholder)
        BasicTextField(
            value = value,
            // A nickname longer than the card allows can still be shortened, never lengthened
            onValueChange = { typed -> if (typed.length <= NICKNAME_MAX || typed.length < value.length) onValueChange(typed) },
            singleLine = true,
            textStyle = LocalTextStyle.current.merge(fontSize = 17.sp, fontWeight = FontWeight.Bold, color = colors.on),
            cursorBrush = SolidColor(colors.accent),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
            modifier = Modifier.weight(1f).semantics { contentDescription = placeholder },
            decorationBox = { field ->
                Box(contentAlignment = Alignment.CenterStart) {
                    if (value.isEmpty()) {
                        Text(placeholder, fontSize = 17.sp, fontWeight = FontWeight.Medium, color = colors.onVariant)
                    }
                    field()
                }
            }
        )
        Box(
            modifier = Modifier
                .size(40.dp)
                .alpha(if (value.isEmpty()) 0f else 1f)
                .clip(CircleShape)
                .clickable(enabled = value.isNotEmpty(), role = Role.Button, onClickLabel = clear) { onValueChange("") },
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Rounded.Cancel, contentDescription = clear, tint = colors.onVariant, modifier = Modifier.size(20.dp))
        }
    }
    Text(
        text = stringResource(Res.string.nickname_text),
        fontSize = 13.sp,
        lineHeight = 18.sp,
        fontWeight = FontWeight.Medium,
        color = colors.onVariant,
        modifier = Modifier.padding(horizontal = 4.dp)
    )
}

/** The three backgrounds as small cards in the colours the card has today, side by side. */
@Composable
private fun DecorationRow(
    look: ProfileLook,
    expiry: Long?,
    cardPhoto: ImageBitmap?,
    colors: RedesignColors,
    onPick: (CardDecoration) -> Unit
) {
    Row(Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        CardDecoration.entries.forEach { decoration ->
            val on = look.decoration == decoration && (decoration != CardDecoration.Photo || cardPhoto != null)
            val shape = RoundedCornerShape(14.dp)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .selectable(selected = on, role = Role.RadioButton) { onPick(decoration) },
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .clip(shape)
                        .border(if (on) 2.5.dp else 1.dp, if (on) colors.accent else colors.separator, shape),
                    contentAlignment = Alignment.Center
                ) {
                    MembershipCardArt(decoration, expiry, cardPhoto, Modifier.fillMaxSize())
                    if (decoration == CardDecoration.Photo && cardPhoto == null) {
                        Box(
                            modifier = Modifier.size(28.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.35f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                    }
                }
                Text(
                    text = stringResource(decoration.label),
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    fontWeight = if (on) FontWeight.ExtraBold else FontWeight.SemiBold,
                    color = if (on) colors.on else colors.onVariant,
                    maxLines = 1,
                    modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
                )
            }
        }
    }
}
