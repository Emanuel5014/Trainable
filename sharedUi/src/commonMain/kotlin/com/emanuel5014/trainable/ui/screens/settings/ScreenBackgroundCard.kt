package com.emanuel5014.trainable.ui.screens.settings

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.emanuel5014.trainable.data.model.ScreenBackground
import com.emanuel5014.trainable.data.model.ScreenBackgroundStyle
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.background_logo
import com.emanuel5014.trainable.sharedui.resources.background_none
import com.emanuel5014.trainable.sharedui.resources.background_photo
import com.emanuel5014.trainable.sharedui.resources.profile_change_photo
import com.emanuel5014.trainable.ui.components.GymButton
import com.emanuel5014.trainable.ui.profile.ProfilePhoto
import com.emanuel5014.trainable.ui.profile.rememberProfilePhoto
import com.emanuel5014.trainable.ui.profile.rememberProfilePhotoChooser
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import com.emanuel5014.trainable.sharedui.resources.screen_background
import com.emanuel5014.trainable.sharedui.resources.screen_background_desc
import com.emanuel5014.trainable.sharedui.resources.screen_background_intensity
import com.emanuel5014.trainable.ui.components.GymCard
import com.emanuel5014.trainable.ui.redesign.ScreenBackgroundLayer
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import com.emanuel5014.trainable.ui.theme.OnSurface
import com.emanuel5014.trainable.ui.theme.OnSurfaceVariant
import com.emanuel5014.trainable.ui.theme.Primary
import com.emanuel5014.trainable.ui.theme.Surface
import com.emanuel5014.trainable.ui.theme.SurfaceContainerHigh
import org.jetbrains.compose.resources.stringResource

/**
 * The background of the redesigned screens: the logo, a photo of the user's or nothing, as three small screens drawn
 * with the real layer in the theme's colours, and how strong it is. Picking the photo with none yet opens the
 * library; once picked it can be replaced.
 */
@Composable
internal fun ScreenBackgroundCard(
    background: ScreenBackground,
    onStyleChange: (ScreenBackgroundStyle) -> Unit,
    onIntensityChange: (Float) -> Unit,
    onPhotoSaved: (stamp: Long) -> Unit
) {
    val colors = rememberRedesignColors()
    val photo = rememberProfilePhoto(ProfilePhoto.Background, background.photo)
    val choosePhoto = rememberProfilePhotoChooser(ProfilePhoto.Background, onPhotoSaved)
    GymCard(containerColor = SurfaceContainerHigh) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Wallpaper, contentDescription = null, tint = Primary, modifier = Modifier.size(24.dp))
                Spacer(modifier = Modifier.width(16.dp))
                Column {
                    Text(
                        stringResource(Res.string.screen_background),
                        style = MaterialTheme.typography.titleMedium,
                        color = OnSurface,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        stringResource(Res.string.screen_background_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = OnSurfaceVariant
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().selectableGroup(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ScreenBackgroundStyle.entries.forEach { style ->
                    val missingPhoto = style == ScreenBackgroundStyle.Photo && photo == null
                    val selected = style == background.style && !missingPhoto
                    val label = stringResource(style.label())
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .selectable(selected = selected, role = Role.RadioButton) {
                                if (missingPhoto) choosePhoto() else onStyleChange(style)
                            },
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        val shape = RoundedCornerShape(14.dp)
                        Box(contentAlignment = Alignment.Center) {
                            ScreenBackgroundLayer(
                                // Without a photo yet the tile is the plain page with a + on it
                                background = ScreenBackground(
                                    if (missingPhoto) ScreenBackgroundStyle.None else style,
                                    background.intensity
                                ),
                                colors = colors,
                                photo = photo,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(390f / 844f)
                                    .clip(shape)
                                    .border(
                                        width = if (selected) 2.5.dp else 1.dp,
                                        color = if (selected) Primary else OnSurface.copy(alpha = 0.12f),
                                        shape = shape
                                    )
                            )
                            if (missingPhoto) {
                                Box(
                                    modifier = Modifier.size(36.dp).clip(CircleShape).background(Primary.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, tint = Primary, modifier = Modifier.size(20.dp))
                                }
                            }
                        }
                        Text(
                            label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) Primary else OnSurfaceVariant,
                            fontWeight = if (selected) FontWeight.Black else FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
                        )
                    }
                }
            }

            if (background.style == ScreenBackgroundStyle.Photo && photo != null) {
                GymButton(
                    onClick = choosePhoto,
                    containerColor = Primary.copy(alpha = 0.12f),
                    contentColor = Primary,
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(Res.string.profile_change_photo), fontWeight = FontWeight.ExtraBold)
                }
            }

            if (background.style != ScreenBackgroundStyle.None) {
                HorizontalDivider(color = Surface.copy(alpha = 0.5f))
                GlassLevelSlider(
                    title = stringResource(Res.string.screen_background_intensity),
                    description = null,
                    value = background.intensity,
                    onValueChange = onIntensityChange
                )
            }
        }
    }
}

private fun ScreenBackgroundStyle.label() = when (this) {
    ScreenBackgroundStyle.Logo -> Res.string.background_logo
    ScreenBackgroundStyle.Photo -> Res.string.background_photo
    ScreenBackgroundStyle.None -> Res.string.background_none
}
