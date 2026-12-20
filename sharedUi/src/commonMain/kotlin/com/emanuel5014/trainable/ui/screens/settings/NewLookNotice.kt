package com.emanuel5014.trainable.ui.screens.settings

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.data.model.AppStyle
import com.emanuel5014.trainable.data.model.ThemeSettings
import com.emanuel5014.trainable.data.model.WorkoutGlow
import com.emanuel5014.trainable.data.repository.UserPreferencesRepository
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.app_style_material
import com.emanuel5014.trainable.sharedui.resources.app_style_ritmo
import com.emanuel5014.trainable.sharedui.resources.look_notice_defaults
import com.emanuel5014.trainable.sharedui.resources.look_notice_defaults_text
import com.emanuel5014.trainable.sharedui.resources.look_notice_kept
import com.emanuel5014.trainable.sharedui.resources.look_notice_new
import com.emanuel5014.trainable.sharedui.resources.look_notice_open
import com.emanuel5014.trainable.sharedui.resources.look_notice_open_text
import com.emanuel5014.trainable.sharedui.resources.look_notice_text
import com.emanuel5014.trainable.sharedui.resources.look_notice_title
import com.emanuel5014.trainable.sharedui.resources.look_notice_use
import com.emanuel5014.trainable.sharedui.resources.not_now
import com.emanuel5014.trainable.sharedui.resources.personalization_title
import com.emanuel5014.trainable.sharedui.resources.tab_settings
import com.emanuel5014.trainable.sharedui.resources.whats_new_title
import com.emanuel5014.trainable.ui.components.LocalNavBarStyle
import com.emanuel5014.trainable.ui.redesign.DialogButtons
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.redesign.RedesignMotion
import com.emanuel5014.trainable.ui.redesign.RedesignSheet
import com.emanuel5014.trainable.ui.redesign.SheetTitle
import com.emanuel5014.trainable.ui.redesign.pressShrink
import com.emanuel5014.trainable.ui.redesign.redesignSurface
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import com.emanuel5014.trainable.ui.redesign.rememberRedesignPress
import com.emanuel5014.trainable.ui.theme.AppColorSchemes
import com.emanuel5014.trainable.ui.theme.LocalAppLook
import com.emanuel5014.trainable.ui.theme.LocalGlassSettings
import com.kyant.shapes.RoundedRectangle
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.stringResource

/**
 * Shown once to whoever had the app before the two styles, on the first launch with them: their look was kept (Material 3,
 * [com.emanuel5014.trainable.data.repository.LookMigration]), here they see the new one beside it and take it or not.
 * They can also take everything else of the design and keep their colours, or go and choose for themselves in the appearance
 * page ([onOpenAppearance]). Closing it in any way is an answer too: it never comes back.
 */
@Composable
fun NewLookNotice(preferences: UserPreferencesRepository, onOpenAppearance: () -> Unit) {
    val pending by preferences.newLookNotice.collectAsState(initial = false)
    val stored by preferences.themeSettings.collectAsState(initial = null)
    val theme = stored
    if (!pending || theme == null) return
    val scope = rememberCoroutineScope()
    val openAppearance by rememberUpdatedState(onOpenAppearance)
    var leaving by remember { mutableStateOf(false) }
    NewLookSheet(
        theme,
        onDismiss = {
            scope.launch {
                // Once seen it leaves the screen, and this with it
                withContext(NonCancellable) {
                    preferences.newLookNoticeSeen()
                    if (leaving) openAppearance()
                }
            }
        },
        onUse = { style -> if (style != theme.appStyle) scope.launch { preferences.setThemeSettings(theme.copy(appStyle = style)) } },
        onDefaults = { look -> scope.launch { preferences.restoreOriginalLook(look) } },
        onAppearance = { leaving = true }
    )
}

@Composable
private fun NewLookSheet(
    theme: ThemeSettings, onDismiss: () -> Unit, onUse: (AppStyle) -> Unit, onDefaults: (ThemeSettings) -> Unit, onAppearance: () -> Unit
) {
    val colors = rememberRedesignColors()
    var picked by remember { mutableStateOf(AppStyle.Ritmo) }
    // Material's colours are the ones on screen, the phone's wallpaper included; they stay so while the sheet goes away over the new style
    val onScreen = MaterialTheme.colorScheme
    val material = remember(colors.dark) { onScreen }
    val ritmo = remember(theme, colors.dark) { AppColorSchemes.scheme(theme.copy(appStyle = AppStyle.Ritmo), colors.dark) }
    val ritmoName = stringResource(Res.string.app_style_ritmo)
    val materialName = stringResource(Res.string.app_style_material)
    RedesignSheet(
        colors = colors, onDismiss = onDismiss, spacing = 16.dp,
        header = { SheetTitle(stringResource(Res.string.whats_new_title), stringResource(Res.string.look_notice_title), colors) }
    ) { close ->
        NoticeText(stringResource(Res.string.look_notice_text), colors)
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max).selectableGroup(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StyleOption(ritmoName, stringResource(Res.string.look_notice_new), theme.copy(appStyle = AppStyle.Ritmo), ritmo, picked == AppStyle.Ritmo, colors, Modifier.weight(1f)) {
                picked = AppStyle.Ritmo
            }
            StyleOption(materialName, stringResource(Res.string.look_notice_kept), theme.copy(appStyle = AppStyle.Material), material, picked == AppStyle.Material, colors, Modifier.weight(1f)) {
                picked = AppStyle.Material
            }
        }
        val appearance = stringResource(Res.string.personalization_title)
        SettingsCard {
            SettingsRow(
                stringResource(Res.string.look_notice_defaults), icon = Icons.Rounded.RestartAlt, description = stringResource(Res.string.look_notice_defaults_text),
                onClick = {
                    onDefaults(if (picked == AppStyle.Ritmo) theme.inRitmo(material.primary) else theme.copy(appStyle = AppStyle.Material))
                    close()
                }
            )
            SettingsRow(
                stringResource(Res.string.look_notice_open, appearance), icon = Icons.Rounded.Palette,
                description = stringResource(Res.string.look_notice_open_text, stringResource(Res.string.tab_settings), appearance),
                onClick = {
                    onAppearance()
                    close()
                }
            )
        }
        DialogButtons(
            stringResource(Res.string.look_notice_use, if (picked == AppStyle.Ritmo) ritmoName else materialName), colors,
            onDismiss = close, onConfirm = { onUse(picked); close() }, dismissLabel = stringResource(Res.string.not_now)
        )
    }
}

@Composable
private fun NoticeText(text: String, colors: RedesignColors) = Text(
    text, fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium, color = colors.onVariant, modifier = Modifier.padding(horizontal = 6.dp)
)

/** A style with the app drawn in it, in the colours it would have on this phone. */
@Composable
private fun StyleOption(
    name: String, note: String, look: ThemeSettings, scheme: ColorScheme, selected: Boolean, colors: RedesignColors, modifier: Modifier, onClick: () -> Unit
) {
    val press = rememberRedesignPress()
    val line by animateDpAsState(if (selected) 2.dp else 0.dp, tween(RedesignMotion.OPEN), label = "option")
    val cut = RoundedCornerShape(28.dp)
    val spot = remember { PreviewSpot() }
    Column(
        modifier = modifier
            .fillMaxHeight()
            .pressShrink(press)
            .redesignSurface(RoundedRectangle(28.dp), colors.cardHigh)
            .border(line, if (line > 0.dp) colors.accent else Color.Transparent, cut)
            .clip(cut)
            .selectable(selected, press.interaction, null, role = Role.RadioButton, onClick = onClick)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        CompositionLocalProvider(LocalAppLook provides look) {
            MaterialTheme(colorScheme = scheme) {
                // The two cards are as tall as the taller one: the preview can't be asked its height, its shape tells it
                Box(Modifier.aspectRatio(PreviewRatio)) {
                    AppearancePreview(PreviewScene.Home, LocalScreenBackground.current, LocalNavBarStyle.current, LocalGlassSettings.current, spot, WorkoutGlow.DEFAULT_INTENSITY)
                }
            }
        }
        Row(Modifier.padding(start = 6.dp, end = 2.dp, bottom = 2.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(name, fontSize = 16.sp, lineHeight = 21.sp, fontWeight = FontWeight.Bold, color = colors.on)
                Text(note, fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.Medium, color = colors.onVariant)
            }
            ChoiceDot(selected, colors)
        }
    }
}
