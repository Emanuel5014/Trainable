package com.emanuel5014.trainable.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.data.model.ScreenBackground
import com.emanuel5014.trainable.data.model.ScreenBackgroundStyle
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.background_logo
import com.emanuel5014.trainable.sharedui.resources.background_none
import com.emanuel5014.trainable.sharedui.resources.background_photo
import com.emanuel5014.trainable.sharedui.resources.profile_change_photo
import com.emanuel5014.trainable.sharedui.resources.screen_background
import com.emanuel5014.trainable.sharedui.resources.screen_background_blur
import com.emanuel5014.trainable.sharedui.resources.screen_background_desc
import com.emanuel5014.trainable.sharedui.resources.screen_background_intensity
import com.emanuel5014.trainable.ui.profile.ProfilePhoto
import com.emanuel5014.trainable.ui.profile.rememberProfilePhoto
import com.emanuel5014.trainable.ui.profile.rememberProfilePhotoChooser
import com.emanuel5014.trainable.ui.redesign.RedesignSlider
import com.emanuel5014.trainable.ui.redesign.ScreenBackgroundLayer
import com.emanuel5014.trainable.ui.redesign.SheetButton
import com.emanuel5014.trainable.ui.redesign.pressShrink
import com.emanuel5014.trainable.ui.redesign.rememberRedesignPress
import com.emanuel5014.trainable.ui.screens.settings.search.SettingKey
import com.emanuel5014.trainable.ui.screens.settings.search.settingsPanelTarget
import com.emanuel5014.trainable.ui.screens.settings.search.settingsTarget
import kotlin.math.roundToInt
import org.jetbrains.compose.resources.stringResource

/**
 * The background of the redesigned screens: the logo, a photo of the user's or nothing, as three small screens drawn
 * with the real layer in the theme's colours, how strong it is and how blurred. Picking the photo with none yet opens the
 * library; once picked it can be replaced.
 */
@Composable
internal fun ScreenBackgroundPanel(
    background: ScreenBackground,
    onStyleChange: (ScreenBackgroundStyle) -> Unit,
    onIntensityChange: (Float) -> Unit,
    onBlurChange: (Float) -> Unit,
    onPhotoSaved: (stamp: Long) -> Unit,
    /** The background as it would be with what is under the finger. */
    onLive: (ScreenBackground) -> Unit
) = SettingsPanel(Modifier.settingsPanelTarget(SettingKey.Background)) {
    val colors = settingsColors()
    val photo = rememberProfilePhoto(ProfilePhoto.Background, background.photo)
    val choosePhoto = rememberProfilePhotoChooser(ProfilePhoto.Background, onPhotoSaved)
    PickerHeader(stringResource(Res.string.screen_background), stringResource(background.style.label()))
    Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.SpaceEvenly) {
        ScreenBackgroundStyle.entries.forEach { style ->
            val missingPhoto = style == ScreenBackgroundStyle.Photo && photo == null
            BackgroundTile(
                // Without a photo yet the tile is the plain page with a picture to add on it
                ScreenBackground(if (missingPhoto) ScreenBackgroundStyle.None else style, background.intensity, blur = background.blur), photo, stringResource(style.label()),
                selected = style == background.style && !missingPhoto,
                icon = when {
                    missingPhoto -> Icons.Rounded.AddPhotoAlternate
                    style == ScreenBackgroundStyle.None -> Icons.Rounded.Block
                    else -> null
                }
            ) { if (missingPhoto) choosePhoto() else onStyleChange(style) }
        }
    }
    PickerHint(Res.string.screen_background_desc)
    if (background.style == ScreenBackgroundStyle.Photo && photo != null) {
        SheetButton(stringResource(Res.string.profile_change_photo), colors, icon = Icons.Rounded.AddPhotoAlternate, onClick = choosePhoto)
    }
    val drawn = background.style != ScreenBackgroundStyle.None
    Box(Modifier.fillMaxWidth().height(1.dp).background(colors.separator))
    BackgroundAmount(
        stringResource(Res.string.screen_background_intensity), background.intensity, drawn, { onLive(background.copy(intensity = it)) }, onIntensityChange,
        Modifier.settingsTarget(SettingKey.BackgroundIntensity, corner = 16.dp, inset = (-8).dp)
    )
    // In steps: each is a picture of its own, kept so that going back to it costs nothing
    BackgroundAmount(
        stringResource(Res.string.screen_background_blur), background.blur, drawn, { onLive(background.copy(blur = it)) }, onBlurChange,
        Modifier.settingsTarget(SettingKey.BackgroundBlur, corner = 16.dp, inset = (-8).dp)
    )
}

/** How much of something the background has, by twentieths: shown while it is slid ([onSlide]), kept once the finger leaves. */
@Composable
private fun BackgroundAmount(
    name: String, value: Float, enabled: Boolean, onSlide: (Float) -> Unit, onChange: (Float) -> Unit, modifier: Modifier = Modifier
) {
    val colors = settingsColors()
    var dragged by remember { mutableStateOf<Float?>(null) }
    // Until the value written comes back, the knob stays where the finger left it
    LaunchedEffect(value) { dragged = null }
    val shown = dragged ?: value
    val percent = "${(shown * 100).roundToInt()}%"
    Column(modifier.alpha(if (enabled) 1f else 0.4f)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(name, fontSize = 16.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold, color = colors.on)
            RowValue(percent)
        }
        RedesignSlider(
            shown,
            {
                val step = (it * 20).roundToInt() / 20f
                if (step != dragged) {
                    dragged = step
                    onSlide(step)
                }
            },
            colors, Modifier.semantics { contentDescription = name; stateDescription = percent }, enabled = enabled,
            onFinished = { dragged?.let(onChange) }
        )
    }
}

@Composable
private fun BackgroundTile(background: ScreenBackground, photo: ImageBitmap?, label: String, selected: Boolean, icon: ImageVector?, onClick: () -> Unit) {
    val colors = settingsColors()
    // The tile is a page of its own: solid, whatever is drawn behind this one
    val page = LocalSettingsLook.current?.solid ?: colors
    val press = rememberRedesignPress()
    Column(
        Modifier.width(76.dp).pressShrink(press).selectable(selected, press.interaction, null, role = Role.RadioButton, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            Modifier.fillMaxWidth().border(2.dp, if (selected) colors.accent else Color.Transparent, RoundedCornerShape(22.dp)).padding(4.dp),
            contentAlignment = Alignment.Center
        ) {
            val shape = RoundedCornerShape(18.dp)
            ScreenBackgroundLayer(background, page, Modifier.fillMaxWidth().aspectRatio(9f / 17f).clip(shape).border(1.dp, colors.separator, shape), photo)
            if (icon != null) Icon(icon, contentDescription = null, tint = page.onVariant, modifier = Modifier.size(22.dp))
            if (selected) PickedMark(Modifier.align(Alignment.BottomEnd).padding(6.dp))
        }
        Text(
            label, fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.Bold, color = if (selected) colors.on else colors.onVariant,
            textAlign = TextAlign.Center, maxLines = 1, softWrap = false, modifier = Modifier.wrapContentWidth(unbounded = true)
        )
    }
}

internal fun ScreenBackgroundStyle.label() = when (this) {
    ScreenBackgroundStyle.Logo -> Res.string.background_logo
    ScreenBackgroundStyle.Photo -> Res.string.background_photo
    ScreenBackgroundStyle.None -> Res.string.background_none
}
