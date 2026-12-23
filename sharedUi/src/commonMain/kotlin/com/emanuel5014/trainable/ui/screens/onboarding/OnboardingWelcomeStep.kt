package com.emanuel5014.trainable.ui.screens.onboarding

import com.emanuel5014.trainable.ui.components.floatingButtonBottom
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Language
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
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.data.remote.nextcloud.NextcloudConnectionResult
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.onboarding_have_backup
import com.emanuel5014.trainable.sharedui.resources.onboarding_restore_file
import com.emanuel5014.trainable.sharedui.resources.onboarding_restore_file_desc
import com.emanuel5014.trainable.sharedui.resources.onboarding_restore_nextcloud
import com.emanuel5014.trainable.sharedui.resources.onboarding_restore_nextcloud_desc
import com.emanuel5014.trainable.sharedui.resources.onboarding_restore_pick
import com.emanuel5014.trainable.sharedui.resources.onboarding_restore_title
import com.emanuel5014.trainable.sharedui.resources.onboarding_start
import com.emanuel5014.trainable.sharedui.resources.onboarding_welcome_line
import com.emanuel5014.trainable.sharedui.resources.onboarding_welcome_title
import com.emanuel5014.trainable.ui.redesign.GradientLogo
import com.emanuel5014.trainable.ui.redesign.Redesign
import com.emanuel5014.trainable.ui.redesign.RedesignSheet
import com.emanuel5014.trainable.ui.redesign.SheetButton
import com.emanuel5014.trainable.ui.redesign.SheetTitle
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import com.emanuel5014.trainable.ui.redesign.topControl
import com.emanuel5014.trainable.ui.screens.settings.LocalSettingsLook
import com.emanuel5014.trainable.ui.screens.settings.SettingsRow
import com.emanuel5014.trainable.ui.screens.settings.SettingsSheetRows
import com.emanuel5014.trainable.ui.screens.settings.settingsColors
import org.jetbrains.compose.resources.stringResource

/** What the Welcome restore sheet needs from the host: the file restore and the Nextcloud connection and list. */
data class OnboardingRestore(
    val fromFile: () -> Unit,
    val form: NextcloudForm,
    val connection: NextcloudConnection,
    /** Shows the host's NextcloudRestoreDialog (the list of backups on the server). */
    val openNextcloudBackups: () -> Unit
)

/** First step: the language at the top, the logo with the app's name in the middle, "Inizia" and "Ho già un backup" at the bottom. */
@Composable
internal fun WelcomeStep(
    languageLabel: String,
    onPickLanguage: () -> Unit,
    onStart: () -> Unit,
    restore: OnboardingRestore,
    /** Nextcloud got connected from this sheet, only to restore: the setup keeps its automatic uploads off. */
    onConnectedForRestore: () -> Unit = {}
) {
    val colors = settingsColors()
    var showRestore by remember { mutableStateOf(false) }

    // Three bands instead of one centred stack: they scroll only when a large font or a short screen needs it
    BoxWithConstraints(Modifier.fillMaxSize().statusBarsPadding().windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Horizontal)), contentAlignment = Alignment.TopCenter) {
        val viewport = maxHeight
        val logo = minOf(maxWidth * 0.28f, viewport * 0.2f).coerceIn(72.dp, 128.dp)
        Column(
            modifier = Modifier
                .widthIn(max = SetupWidth)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .heightIn(min = viewport)
                .padding(horizontal = Redesign.Margin)
                .padding(bottom = floatingButtonBottom()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier
                    .align(Alignment.End)
                    .topControl(colors.cardHigh, onClick = onPickLanguage)
                    .heightIn(min = Redesign.TopControl)
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.Language, contentDescription = null, tint = colors.on, modifier = Modifier.size(20.dp))
                Text(languageLabel, fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold, color = colors.on)
            }
            Column(Modifier.padding(vertical = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                GradientLogo(colors, Modifier.size(logo))
                Spacer(Modifier.size(28.dp))
                Text(
                    stringResource(Res.string.onboarding_welcome_title), fontSize = 36.sp, lineHeight = 44.sp, letterSpacing = 1.5.sp,
                    fontWeight = FontWeight.Medium, color = colors.on, modifier = Modifier.semantics { heading() }
                )
                Text(
                    stringResource(Res.string.onboarding_welcome_line), fontSize = 17.sp, lineHeight = 23.sp, fontWeight = FontWeight.SemiBold,
                    color = LocalSettingsLook.current?.note ?: colors.onVariant, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 6.dp)
                )
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                SetupButton(stringResource(Res.string.onboarding_have_backup), colors, Modifier.weight(1f, fill = false).padding(end = 12.dp), main = false) { showRestore = true }
                SetupButton(stringResource(Res.string.onboarding_start), colors, trailing = Icons.AutoMirrored.Rounded.ArrowForward, onClick = onStart)
            }
        }
    }

    if (showRestore) RestoreSheet(restore, onConnectedForRestore, onDismiss = { showRestore = false })
}

/** "Da un file" or "Da Nextcloud"; the second swaps the sheet to the connection form, then to the backup list. */
@Composable
private fun RestoreSheet(restore: OnboardingRestore, onConnectedForRestore: () -> Unit, onDismiss: () -> Unit) {
    val colors = rememberRedesignColors()
    val connection = restore.connection
    var nextcloud by remember { mutableStateOf(false) }
    LaunchedEffect(nextcloud, connection.state) {
        if (nextcloud && connection.state is NextcloudConnectionResult.Success) onConnectedForRestore()
    }
    RedesignSheet(
        colors = colors, onDismiss = onDismiss, spacing = if (nextcloud) 6.dp else 12.dp,
        header = {
            SheetTitle(
                stringResource(Res.string.onboarding_have_backup),
                stringResource(if (nextcloud) Res.string.onboarding_restore_nextcloud else Res.string.onboarding_restore_title), colors
            )
        }
    ) { close ->
        when {
            !nextcloud -> SettingsSheetRows(inset = 56.dp) {
                SettingsRow(stringResource(Res.string.onboarding_restore_file), icon = Icons.Rounded.FolderOpen, description = stringResource(Res.string.onboarding_restore_file_desc), onClick = {
                    close()
                    restore.fromFile()
                })
                SettingsRow(
                    stringResource(Res.string.onboarding_restore_nextcloud), icon = Icons.Rounded.Cloud,
                    description = stringResource(Res.string.onboarding_restore_nextcloud_desc), onClick = { nextcloud = true }
                )
            }
            connection.connectedAs == null || connection.state is NextcloudConnectionResult.Error -> NextcloudConnectFields(restore.form, connection, colors)
            else -> {
                SetupSheetText(connection.connectedAs, colors)
                SheetButton(stringResource(Res.string.onboarding_restore_pick), colors, Modifier.fillMaxWidth().padding(top = 8.dp), main = true) {
                    onDismiss()
                    restore.openNextcloudBackups()
                }
            }
        }
    }
}
