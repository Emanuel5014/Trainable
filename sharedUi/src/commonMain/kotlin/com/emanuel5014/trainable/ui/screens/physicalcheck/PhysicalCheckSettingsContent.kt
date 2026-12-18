package com.emanuel5014.trainable.ui.screens.physicalcheck

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Password
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.emanuel5014.trainable.data.repository.PhysicalCheckRepository
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.physical_check_biometric_desc
import com.emanuel5014.trainable.sharedui.resources.physical_check_biometric_lock
import com.emanuel5014.trainable.sharedui.resources.physical_check_change_password
import com.emanuel5014.trainable.sharedui.resources.physical_check_change_password_desc
import com.emanuel5014.trainable.sharedui.resources.physical_check_confirm_password
import com.emanuel5014.trainable.sharedui.resources.physical_check_current_password
import com.emanuel5014.trainable.sharedui.resources.physical_check_disable
import com.emanuel5014.trainable.sharedui.resources.physical_check_disable_encryption
import com.emanuel5014.trainable.sharedui.resources.physical_check_disable_encryption_desc
import com.emanuel5014.trainable.sharedui.resources.physical_check_enable
import com.emanuel5014.trainable.sharedui.resources.physical_check_enable_encryption
import com.emanuel5014.trainable.sharedui.resources.physical_check_enable_encryption_desc
import com.emanuel5014.trainable.sharedui.resources.physical_check_encryption
import com.emanuel5014.trainable.sharedui.resources.physical_check_encryption_desc
import com.emanuel5014.trainable.sharedui.resources.physical_check_encryption_disabled
import com.emanuel5014.trainable.sharedui.resources.physical_check_encryption_enabled
import com.emanuel5014.trainable.sharedui.resources.physical_check_encryption_error
import com.emanuel5014.trainable.sharedui.resources.physical_check_health_section
import com.emanuel5014.trainable.sharedui.resources.physical_check_new_password
import com.emanuel5014.trainable.sharedui.resources.physical_check_password_changed
import com.emanuel5014.trainable.sharedui.resources.physical_check_password_error
import com.emanuel5014.trainable.sharedui.resources.physical_check_password_label
import com.emanuel5014.trainable.sharedui.resources.physical_check_password_min_length
import com.emanuel5014.trainable.sharedui.resources.physical_check_passwords_dont_match
import com.emanuel5014.trainable.sharedui.resources.physical_check_settings_title
import com.emanuel5014.trainable.sharedui.resources.physical_check_title
import com.emanuel5014.trainable.sharedui.resources.save
import com.emanuel5014.trainable.ui.components.LocalShowMessage
import com.emanuel5014.trainable.ui.redesign.DialogButtons
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.redesign.RedesignDialog
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import com.emanuel5014.trainable.ui.screens.settings.SettingsCard
import com.emanuel5014.trainable.ui.screens.settings.SettingsGroup
import com.emanuel5014.trainable.ui.screens.settings.SettingsPage
import com.emanuel5014.trainable.ui.screens.settings.SettingsReveal
import com.emanuel5014.trainable.ui.screens.settings.SettingsRow
import com.emanuel5014.trainable.ui.screens.settings.SettingsToggleRow
import org.jetbrains.compose.resources.stringResource

private enum class LockWindow { Enable, Disable, ChangePassword, Reset }

/** The lock and the encryption of the physical checks, in one card like the other settings pages. */
@Composable
fun PhysicalCheckSettingsContent(onNavigateBack: () -> Unit, viewModel: PhysicalCheckModel) {
    // Turning the locks off needs the locks passed first
    PhysicalCheckGate(viewModel, onNavigateBack) {
        val biometricEnabled by viewModel.biometricEnabled.collectAsState(initial = false)
        val encryptionEnabled by viewModel.encryptionEnabled.collectAsState(initial = false)
        var window by remember { mutableStateOf<LockWindow?>(null) }
        SettingsPage(
            stringResource(Res.string.physical_check_settings_title), onNavigateBack, eyebrow = stringResource(Res.string.physical_check_title)
        ) {
            SettingsGroup(stringResource(Res.string.physical_check_health_section)) {
                SettingsCard {
                    SettingsToggleRow(
                        stringResource(Res.string.physical_check_biometric_lock), biometricEnabled, viewModel::setBiometricEnabled,
                        icon = Icons.Rounded.Fingerprint, description = stringResource(Res.string.physical_check_biometric_desc)
                    )
                    SettingsToggleRow(
                        stringResource(Res.string.physical_check_encryption), encryptionEnabled,
                        { on -> window = if (on) LockWindow.Enable else LockWindow.Disable },
                        icon = Icons.Rounded.Lock, description = stringResource(Res.string.physical_check_encryption_desc)
                    )
                    SettingsReveal(encryptionEnabled) {
                        SettingsRow(
                            stringResource(Res.string.physical_check_change_password), icon = Icons.Rounded.Password,
                            description = stringResource(Res.string.physical_check_change_password_desc), onClick = { window = LockWindow.ChangePassword }
                        )
                    }
                }
            }
        }

        val colors = rememberRedesignColors()
        val dismiss = { window = null }
        when (window) {
            LockWindow.Enable -> EnableDialog(viewModel, colors, dismiss)
            LockWindow.Disable -> DisableDialog(viewModel, colors, dismiss) { window = LockWindow.Reset }
            LockWindow.ChangePassword -> ChangePasswordDialog(viewModel, colors, dismiss)
            LockWindow.Reset -> ResetChecksDialog(viewModel, colors, dismiss)
            null -> Unit
        }
    }
}

/** Why a new password is refused, each under the field it is about. */
private enum class PasswordProblem { WrongCurrent, TooShort, Different, Failed }

private fun problemOf(password: String, repeated: String): PasswordProblem? = when {
    password.length < PhysicalCheckRepository.MIN_PASSWORD_LENGTH -> PasswordProblem.TooShort
    password != repeated -> PasswordProblem.Different
    else -> null
}

/** A new password, typed twice. */
@Composable
private fun NewPasswordFields(
    password: String, onPassword: (String) -> Unit, repeated: String, onRepeated: (String) -> Unit, problem: PasswordProblem?, colors: RedesignColors, onDone: () -> Unit
) {
    PhysicalCheckPasswordField(
        password, onPassword, stringResource(Res.string.physical_check_new_password), colors,
        problem = if (problem == PasswordProblem.TooShort) stringResource(Res.string.physical_check_password_min_length) else null
    )
    PhysicalCheckPasswordField(
        repeated, onRepeated, stringResource(Res.string.physical_check_confirm_password), colors,
        problem = when (problem) {
            PasswordProblem.Different -> stringResource(Res.string.physical_check_passwords_dont_match)
            PasswordProblem.Failed -> stringResource(Res.string.physical_check_encryption_error)
            else -> null
        },
        onDone = onDone
    )
}

@Composable
private fun EnableDialog(model: PhysicalCheckModel, colors: RedesignColors, onDismiss: () -> Unit) {
    val showMessage = LocalShowMessage.current
    val doneText = stringResource(Res.string.physical_check_encryption_enabled)
    var password by remember { mutableStateOf("") }
    var repeated by remember { mutableStateOf("") }
    var problem by remember { mutableStateOf<PasswordProblem?>(null) }
    var working by remember { mutableStateOf(false) }
    fun confirm() {
        problem = problemOf(password, repeated)
        if (problem != null || working) return
        working = true
        model.enableEncryption(
            password,
            onSuccess = {
                showMessage(doneText)
                onDismiss()
            },
            onError = {
                working = false
                problem = PasswordProblem.Failed
            }
        )
    }
    PasswordDialog(
        stringResource(Res.string.physical_check_enable_encryption), stringResource(Res.string.physical_check_enable_encryption_desc),
        stringResource(Res.string.physical_check_enable), colors, working, onDismiss, ::confirm
    ) {
        NewPasswordFields(password, { password = it; problem = null }, repeated, { repeated = it; problem = null }, problem, colors, ::confirm)
    }
}

@Composable
private fun DisableDialog(model: PhysicalCheckModel, colors: RedesignColors, onDismiss: () -> Unit, onForgotten: () -> Unit) {
    val showMessage = LocalShowMessage.current
    val doneText = stringResource(Res.string.physical_check_encryption_disabled)
    var password by remember { mutableStateOf("") }
    var wrong by remember { mutableStateOf(false) }
    var working by remember { mutableStateOf(false) }
    fun confirm() {
        if (working) return
        working = true
        model.disableEncryption(
            password,
            onSuccess = {
                showMessage(doneText)
                onDismiss()
            },
            onError = {
                working = false
                wrong = true
            }
        )
    }
    PasswordDialog(
        stringResource(Res.string.physical_check_disable_encryption), stringResource(Res.string.physical_check_disable_encryption_desc),
        stringResource(Res.string.physical_check_disable), colors, working, onDismiss, ::confirm
    ) {
        PhysicalCheckPasswordField(
            password, { password = it; wrong = false }, stringResource(Res.string.physical_check_password_label), colors,
            problem = if (wrong) stringResource(Res.string.physical_check_password_error) else null, onDone = ::confirm
        )
        ForgotPassword(colors, Modifier.align(Alignment.CenterHorizontally), onForgotten)
    }
}

@Composable
private fun ChangePasswordDialog(model: PhysicalCheckModel, colors: RedesignColors, onDismiss: () -> Unit) {
    val showMessage = LocalShowMessage.current
    val doneText = stringResource(Res.string.physical_check_password_changed)
    var current by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var repeated by remember { mutableStateOf("") }
    var problem by remember { mutableStateOf<PasswordProblem?>(null) }
    var working by remember { mutableStateOf(false) }
    fun confirm() {
        problem = problemOf(password, repeated)
        if (problem != null || working) return
        working = true
        model.changePassword(
            current, password,
            onSuccess = {
                showMessage(doneText)
                onDismiss()
            },
            onError = {
                working = false
                problem = PasswordProblem.WrongCurrent
            }
        )
    }
    PasswordDialog(
        stringResource(Res.string.physical_check_change_password), null, stringResource(Res.string.save), colors, working, onDismiss, ::confirm
    ) {
        PhysicalCheckPasswordField(
            current, { current = it; problem = null }, stringResource(Res.string.physical_check_current_password), colors,
            problem = if (problem == PasswordProblem.WrongCurrent) stringResource(Res.string.physical_check_password_error) else null
        )
        NewPasswordFields(password, { password = it; problem = null }, repeated, { repeated = it; problem = null }, problem, colors, ::confirm)
    }
}

/** While it is [working] every photo is ciphered again, which can take a moment with many: the window stays. */
@Composable
private fun PasswordDialog(
    title: String, text: String?, confirmLabel: String, colors: RedesignColors, working: Boolean, onDismiss: () -> Unit, onConfirm: () -> Unit,
    fields: @Composable ColumnScope.() -> Unit
) {
    val leave = { if (!working) onDismiss() }
    RedesignDialog(
        title = title, colors = colors, onDismiss = leave, text = text,
        body = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                fields()
                if (working) LinearProgressIndicator(Modifier.fillMaxWidth().padding(top = 8.dp), color = colors.accent, trackColor = colors.track)
            }
        }
    ) { DialogButtons(confirmLabel, colors, onDismiss = leave, onConfirm = onConfirm, enabled = !working) }
}
