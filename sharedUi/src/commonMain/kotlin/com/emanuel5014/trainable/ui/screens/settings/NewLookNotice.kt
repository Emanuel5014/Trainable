package com.emanuel5014.trainable.ui.screens.settings

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.TextButton
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.semantics
import com.emanuel5014.trainable.data.model.RitmoPalette
import com.emanuel5014.trainable.sharedui.resources.back
import com.emanuel5014.trainable.sharedui.resources.look_colors_blue
import com.emanuel5014.trainable.sharedui.resources.look_colors_blue_text
import com.emanuel5014.trainable.sharedui.resources.look_colors_current
import com.emanuel5014.trainable.sharedui.resources.look_colors_current_kept
import com.emanuel5014.trainable.sharedui.resources.look_colors_current_ritmo
import com.emanuel5014.trainable.sharedui.resources.look_colors_of
import com.emanuel5014.trainable.sharedui.resources.look_news_background
import com.emanuel5014.trainable.sharedui.resources.look_news_background_text
import com.emanuel5014.trainable.sharedui.resources.look_news_music
import com.emanuel5014.trainable.sharedui.resources.look_news_music_text
import com.emanuel5014.trainable.sharedui.resources.look_news_profile
import com.emanuel5014.trainable.sharedui.resources.look_news_profile_text
import com.emanuel5014.trainable.sharedui.resources.look_news_styles
import com.emanuel5014.trainable.sharedui.resources.look_news_styles_text
import com.emanuel5014.trainable.sharedui.resources.look_news_text
import com.emanuel5014.trainable.sharedui.resources.look_news_title
import com.emanuel5014.trainable.sharedui.resources.look_news_widgets
import com.emanuel5014.trainable.sharedui.resources.look_news_widgets_text
import com.emanuel5014.trainable.sharedui.resources.look_news_workout
import com.emanuel5014.trainable.sharedui.resources.look_news_workout_text
import com.emanuel5014.trainable.sharedui.resources.look_notice_design
import com.emanuel5014.trainable.sharedui.resources.look_notice_design_text
import com.emanuel5014.trainable.sharedui.resources.look_notice_later_text
import com.emanuel5014.trainable.sharedui.resources.look_notice_next
import com.emanuel5014.trainable.sharedui.resources.look_notice_step
import com.emanuel5014.trainable.sharedui.resources.look_notice_style_step
import org.jetbrains.compose.resources.StringResource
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
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import com.emanuel5014.trainable.ui.collectAsState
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
import com.emanuel5014.trainable.sharedui.resources.look_notice_kept
import com.emanuel5014.trainable.sharedui.resources.look_notice_new
import com.emanuel5014.trainable.sharedui.resources.look_notice_open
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
 * [com.emanuel5014.trainable.data.repository.LookMigration]). First it tells what is new, then they see the new style beside
 * theirs, with the colours each would have, and take it or not, with the new bar, background and glass or without; or they go
 * and choose for themselves in the appearance page ([onOpenAppearance]). Closing it in any way is an answer too: it never
 * comes back.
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
        onUse = { look, design ->
            scope.launch {
                if (design) preferences.restoreOriginalLook(look) else if (look != theme) preferences.setThemeSettings(look)
            }
        },
        onAppearance = { leaving = true }
    )
}

/** Ritmo's colours offered here: its blue, or the colours the app has now carried over. */
private enum class RitmoColors { Blue, Current }

/**
 * Two steps: what is new, then the style. The style step says which colours each one will have, with the colours
 * themselves, and whether the bar, the background and the glass become the new ones too ([onUse] with design).
 */
@Composable
private fun NewLookSheet(
    theme: ThemeSettings, onDismiss: () -> Unit, onUse: (ThemeSettings, Boolean) -> Unit, onAppearance: () -> Unit
) {
    val colors = rememberRedesignColors()
    var step by remember { mutableIntStateOf(0) }
    var picked by remember { mutableStateOf(AppStyle.Ritmo) }
    var ritmoColors by remember { mutableStateOf(RitmoColors.Blue) }
    var design by remember { mutableStateOf(true) }
    // Material's colours are the ones on screen, the phone's wallpaper included; they stay so while the sheet goes away over the new style
    val onScreen = MaterialTheme.colorScheme
    val material = remember(colors.dark) { onScreen }
    val blueLook = remember(theme) { theme.copy(appStyle = AppStyle.Ritmo, ritmoPalette = RitmoPalette.Ocean) }
    val currentLook = remember(theme, material) { theme.inRitmo(material.primary) }
    val ritmoLook = if (ritmoColors == RitmoColors.Blue) blueLook else currentLook
    val ritmo = remember(ritmoLook, colors.dark) { AppColorSchemes.scheme(ritmoLook, colors.dark) }
    val current = remember(currentLook, colors.dark) { AppColorSchemes.scheme(currentLook, colors.dark) }
    val ritmoName = stringResource(Res.string.app_style_ritmo)
    val materialName = stringResource(Res.string.app_style_material)
    val steps = stringResource(Res.string.look_notice_step, step + 1, 2)
    RedesignSheet(
        colors = colors, onDismiss = onDismiss, spacing = 16.dp,
        header = {
            AnimatedContent(step, transitionSpec = { fadeIn(tween(RedesignMotion.OPEN)) togetherWith fadeOut(tween(RedesignMotion.OPEN)) }, label = "step") { at ->
                val eyebrow = stringResource(if (at == 0) Res.string.whats_new_title else Res.string.look_notice_style_step)
                SheetTitle("$eyebrow · $steps", stringResource(if (at == 0) Res.string.look_news_title else Res.string.look_notice_title), colors)
            }
        }
    ) { close ->
        if (step == 0) {
            NoticeText(stringResource(Res.string.look_news_text), colors)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                News.forEach { item -> NewsRow(item, colors) }
            }
            DialogButtons(
                stringResource(Res.string.look_notice_next), colors,
                onDismiss = close, onConfirm = { step = 1 }, dismissLabel = stringResource(Res.string.not_now)
            )
        } else {
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max).selectableGroup(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StyleOption(ritmoName, stringResource(Res.string.look_notice_new), ritmoLook, ritmo, picked == AppStyle.Ritmo, colors, Modifier.weight(1f)) {
                    picked = AppStyle.Ritmo
                }
                StyleOption(materialName, stringResource(Res.string.look_notice_kept), theme.copy(appStyle = AppStyle.Material), material, picked == AppStyle.Material, colors, Modifier.weight(1f)) {
                    picked = AppStyle.Material
                }
            }
            SettingsCard {
                SettingsGroupLabel(stringResource(Res.string.look_colors_of, if (picked == AppStyle.Ritmo) ritmoName else materialName), colors)
                if (picked == AppStyle.Ritmo) {
                    Column(Modifier.selectableGroup()) {
                        ColorsRow(
                            stringResource(Res.string.look_colors_blue), stringResource(Res.string.look_colors_blue_text),
                            listOf(Color(RitmoPalette.Ocean.start), Color(RitmoPalette.Ocean.end)), ritmoColors == RitmoColors.Blue, colors
                        ) { ritmoColors = RitmoColors.Blue }
                        ColorsRow(
                            stringResource(Res.string.look_colors_current), stringResource(Res.string.look_colors_current_ritmo, materialName),
                            listOf(current.primary, current.tertiary), ritmoColors == RitmoColors.Current, colors
                        ) { ritmoColors = RitmoColors.Current }
                    }
                } else {
                    ColorsRow(
                        stringResource(Res.string.look_colors_current), stringResource(Res.string.look_colors_current_kept),
                        listOf(material.primary, material.secondary, material.tertiary, material.surfaceContainerHighest), null, colors
                    )
                }
            }
            SettingsCard {
                SettingsToggleRow(
                    stringResource(Res.string.look_notice_design), design, { design = it },
                    description = stringResource(Res.string.look_notice_design_text)
                )
            }
            val appearance = stringResource(Res.string.personalization_title)
            Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(Res.string.look_notice_later_text, stringResource(Res.string.tab_settings), appearance),
                    fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Medium, color = colors.onVariant, modifier = Modifier.weight(1f)
                )
                TextButton(onClick = { onAppearance(); close() }) {
                    Text(stringResource(Res.string.look_notice_open, appearance), fontWeight = FontWeight.SemiBold, color = colors.accent)
                }
            }
            DialogButtons(
                stringResource(Res.string.look_notice_use, if (picked == AppStyle.Ritmo) ritmoName else materialName), colors,
                onDismiss = { step = 0 },
                onConfirm = {
                    onUse(if (picked == AppStyle.Ritmo) ritmoLook else theme.copy(appStyle = AppStyle.Material), design)
                    close()
                },
                dismissLabel = stringResource(Res.string.back)
            )
        }
    }
}

/** One novelty of the redesign: its icon, its name and a line. */
private class NewsItem(val icon: ImageVector, val title: StringResource, val text: StringResource)

private val News = listOf(
    NewsItem(Icons.Rounded.Palette, Res.string.look_news_styles, Res.string.look_news_styles_text),
    NewsItem(Icons.Rounded.Wallpaper, Res.string.look_news_background, Res.string.look_news_background_text),
    NewsItem(Icons.Rounded.AccountCircle, Res.string.look_news_profile, Res.string.look_news_profile_text),
    NewsItem(Icons.Rounded.MusicNote, Res.string.look_news_music, Res.string.look_news_music_text),
    NewsItem(Icons.Rounded.FitnessCenter, Res.string.look_news_workout, Res.string.look_news_workout_text),
    NewsItem(Icons.Rounded.Widgets, Res.string.look_news_widgets, Res.string.look_news_widgets_text)
)

@Composable
private fun NewsRow(item: NewsItem, colors: RedesignColors) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp).semantics(mergeDescendants = true) {}, horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.size(40.dp).clip(RoundedCornerShape(13.dp)).background(colors.accent.copy(alpha = if (colors.dark) 0.18f else 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(item.icon, contentDescription = null, tint = colors.accent, modifier = Modifier.size(22.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(stringResource(item.title), fontSize = 16.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold, color = colors.on)
            Text(stringResource(item.text), fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.Medium, color = colors.onVariant)
        }
    }
}

@Composable
private fun SettingsGroupLabel(text: String, colors: RedesignColors) = Text(
    text, fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.SemiBold, color = colors.onVariant,
    modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 2.dp)
)

/** The colours a style will have, drawn, and a word on where they come from; with [selected], one of a choice. */
@Composable
private fun ColorsRow(title: String, text: String, swatch: List<Color>, selected: Boolean?, colors: RedesignColors, onClick: () -> Unit = {}) {
    val press = rememberRedesignPress()
    SettingsRow(
        title,
        modifier = if (selected == null) Modifier else Modifier.selectable(selected, press.interaction, null, role = Role.RadioButton, onClick = onClick),
        mark = { Swatch(swatch, colors) },
        description = text,
        trailing = selected?.let { { ChoiceDot(it, colors) } }
    )
}

/** Two colours make one gradient circle (Ritmo's way); more are circles side by side (Material's). */
@Composable
private fun Swatch(swatch: List<Color>, colors: RedesignColors) {
    if (swatch.size <= 2) {
        Box(Modifier.size(30.dp).clip(CircleShape).background(Brush.linearGradient(swatch.ifEmpty { listOf(colors.accent, colors.accent) })))
    } else {
        Row(horizontalArrangement = Arrangement.spacedBy((-9).dp)) {
            swatch.forEach { color ->
                Box(Modifier.size(22.dp).border(2.dp, colors.cardHigh, CircleShape).padding(1.dp).clip(CircleShape).background(color))
            }
        }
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
