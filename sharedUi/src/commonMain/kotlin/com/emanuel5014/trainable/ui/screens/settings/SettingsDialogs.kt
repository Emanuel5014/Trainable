package com.emanuel5014.trainable.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.cancel
import com.emanuel5014.trainable.sharedui.resources.include_images
import com.emanuel5014.trainable.sharedui.resources.include_images_description
import com.emanuel5014.trainable.sharedui.resources.language
import com.emanuel5014.trainable.sharedui.resources.language_english
import com.emanuel5014.trainable.sharedui.resources.language_french
import com.emanuel5014.trainable.sharedui.resources.language_german
import com.emanuel5014.trainable.sharedui.resources.language_italian
import com.emanuel5014.trainable.sharedui.resources.language_portuguese
import com.emanuel5014.trainable.sharedui.resources.language_spanish
import com.emanuel5014.trainable.sharedui.resources.language_system_default
import com.emanuel5014.trainable.sharedui.resources.language_turkish
import com.emanuel5014.trainable.sharedui.resources.no
import com.emanuel5014.trainable.sharedui.resources.preferences
import com.emanuel5014.trainable.sharedui.resources.reset_app_button
import com.emanuel5014.trainable.sharedui.resources.reset_app_dialog
import com.emanuel5014.trainable.sharedui.resources.reset_app_message
import com.emanuel5014.trainable.sharedui.resources.yes
import com.emanuel5014.trainable.ui.redesign.DialogButtons
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.redesign.RedesignConfirm
import com.emanuel5014.trainable.ui.redesign.RedesignDialog
import com.emanuel5014.trainable.ui.redesign.RedesignSheet
import com.emanuel5014.trainable.ui.redesign.SheetButton
import com.emanuel5014.trainable.ui.redesign.SheetTitle
import com.emanuel5014.trainable.ui.redesign.pressShrink
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import com.emanuel5014.trainable.ui.redesign.rememberRedesignPress
import org.jetbrains.compose.resources.stringResource

/** The languages of the app; "system" follows the phone. */
private val languageCodes = listOf("system", "en", "it", "es", "fr", "de", "pt", "tr")

/** The name of a language code as the picker shows it. */
@Composable
fun languageName(code: String?): String = stringResource(
    when (code) {
        "en" -> Res.string.language_english
        "it" -> Res.string.language_italian
        "es" -> Res.string.language_spanish
        "fr" -> Res.string.language_french
        "de" -> Res.string.language_german
        "pt" -> Res.string.language_portuguese
        "tr" -> Res.string.language_turkish
        else -> Res.string.language_system_default
    }
)

/** The language row of the Settings, with its sheet. */
@Composable
fun LanguageSettingRow(current: String?, onPick: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    SettingsRow(stringResource(Res.string.language), icon = Icons.Rounded.Language, description = languageName(current), onClick = { open = true })
    if (open) LanguageSheet(current, onPick = { open = false; onPick(it) }, onDismiss = { open = false })
}

/** The languages to choose from, shared with the Welcome step of the setup. */
@Composable
fun LanguageSheet(current: String?, onPick: (String) -> Unit, onDismiss: () -> Unit) {
    val colors = rememberRedesignColors()
    RedesignSheet(
        colors = colors, onDismiss = onDismiss,
        header = { SheetTitle(stringResource(Res.string.preferences), stringResource(Res.string.language), colors) }
    ) { _ ->
        SettingsSheetRows(Modifier.selectableGroup()) {
            languageCodes.forEach { code ->
                SettingsChoiceRow(languageName(code), selected = (current ?: "system") == code) { onPick(code) }
            }
        }
    }
}

/** One choice of [ChoiceDialog]. */
class DialogChoice<T>(val value: T, val title: String, val description: String)

/** A few choices that need a line each to be told apart; picking one closes the window. */
@Composable
fun <T> ChoiceDialog(title: String, choices: List<DialogChoice<T>>, selected: T, onDismiss: () -> Unit, onPick: (T) -> Unit) {
    val colors = rememberRedesignColors()
    RedesignDialog(title = title, colors = colors, onDismiss = onDismiss, body = {
        Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            choices.forEach { choice -> DialogChoiceRow(choice.title, choice.description, choice.value == selected, colors) { onPick(choice.value) } }
        }
    }) {
        SheetButton(stringResource(Res.string.cancel), colors, Modifier.fillMaxWidth(), height = 48.dp, onClick = onDismiss)
    }
}

@Composable
private fun DialogChoiceRow(title: String, description: String, selected: Boolean, colors: RedesignColors, onClick: () -> Unit) {
    val press = rememberRedesignPress()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .pressShrink(press)
            .background(if (selected) colors.track else Color.Transparent, RoundedCornerShape(22.dp))
            .selectable(selected, press.interaction, null, role = Role.RadioButton, onClick = onClick)
            .heightIn(min = 56.dp)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 16.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold, color = colors.on)
            Text(description, fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.Medium, color = colors.onVariant)
        }
        if (selected) Icon(Icons.Rounded.Check, contentDescription = null, tint = colors.accent, modifier = Modifier.size(20.dp))
    }
}

/** A window's mark, over its title. */
@Composable
fun DialogMark(icon: ImageVector, colors: RedesignColors) {
    Box(Modifier.size(48.dp).background(colors.track, CircleShape), contentAlignment = Alignment.Center) {
        Icon(icon, contentDescription = null, tint = colors.on, modifier = Modifier.size(24.dp))
    }
}

/** Asks whether the photos go in the backup, then makes it. */
@Composable
fun IncludeImagesDialog(onDismiss: () -> Unit, onPick: (Boolean) -> Unit) {
    val colors = rememberRedesignColors()
    RedesignDialog(
        title = stringResource(Res.string.include_images), colors = colors, onDismiss = onDismiss, text = stringResource(Res.string.include_images_description)
    ) {
        DialogButtons(
            stringResource(Res.string.yes), colors, onDismiss = { onPick(false) }, onConfirm = { onPick(true) }, dismissLabel = stringResource(Res.string.no)
        )
    }
}

/** Asks before deleting everything. */
@Composable
fun ResetAppDialog(onDismiss: () -> Unit, onConfirm: () -> Unit) = RedesignConfirm(
    title = stringResource(Res.string.reset_app_dialog), text = stringResource(Res.string.reset_app_message),
    confirmLabel = stringResource(Res.string.reset_app_button), colors = rememberRedesignColors(), onDismiss = onDismiss, danger = true, onConfirm = onConfirm
)
