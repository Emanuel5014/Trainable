package com.emanuel5014.trainable.ui.screens.physicalcheck

import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import com.emanuel5014.trainable.ui.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.password_hide
import com.emanuel5014.trainable.sharedui.resources.password_show
import com.emanuel5014.trainable.sharedui.resources.physical_check_auth_button
import com.emanuel5014.trainable.sharedui.resources.physical_check_auth_reason
import com.emanuel5014.trainable.sharedui.resources.physical_check_encrypted_vault
import com.emanuel5014.trainable.sharedui.resources.physical_check_encryption_disabled
import com.emanuel5014.trainable.sharedui.resources.physical_check_enter_password_desc
import com.emanuel5014.trainable.sharedui.resources.physical_check_fingerprint_cd
import com.emanuel5014.trainable.sharedui.resources.physical_check_fingerprint_desc
import com.emanuel5014.trainable.sharedui.resources.physical_check_forgot_password
import com.emanuel5014.trainable.sharedui.resources.physical_check_lock_cd
import com.emanuel5014.trainable.sharedui.resources.physical_check_password_error
import com.emanuel5014.trainable.sharedui.resources.physical_check_password_label
import com.emanuel5014.trainable.sharedui.resources.physical_check_protected_access
import com.emanuel5014.trainable.sharedui.resources.physical_check_reset_confirm
import com.emanuel5014.trainable.sharedui.resources.physical_check_reset_message
import com.emanuel5014.trainable.sharedui.resources.physical_check_reset_title
import com.emanuel5014.trainable.sharedui.resources.physical_check_unlock
import com.emanuel5014.trainable.ui.components.GymLoadingIndicator
import com.emanuel5014.trainable.ui.components.LocalShowMessage
import com.emanuel5014.trainable.ui.redesign.FieldProblem
import com.emanuel5014.trainable.ui.redesign.PageTopBar
import com.emanuel5014.trainable.ui.redesign.Redesign
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.redesign.RedesignConfirm
import com.emanuel5014.trainable.ui.redesign.RedesignField
import com.emanuel5014.trainable.ui.redesign.RedesignText
import com.emanuel5014.trainable.ui.redesign.SheetButton
import com.emanuel5014.trainable.ui.redesign.redesignPress
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import org.jetbrains.compose.resources.stringResource

/**
 * A locked physical-check page: the mark, the title and the explanation, then [content] (the buttons, the password
 * field). Back stays in the corner so the lock is never a dead end.
 */
@Composable
private fun PhysicalCheckLockScreen(
    icon: ImageVector,
    iconDescription: String,
    title: String,
    description: String,
    onNavigateBack: () -> Unit,
    content: @Composable ColumnScope.(RedesignColors) -> Unit
) = RedesignText {
    val colors = rememberRedesignColors()
    Box(Modifier.fillMaxSize().background(colors.page).safeDrawingPadding().imePadding()) {
        Column(
            modifier = Modifier.align(Alignment.Center).widthIn(max = 348.dp).fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = Redesign.TopBarHeight),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(Modifier.size(88.dp).background(colors.action, CircleShape), contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = iconDescription, tint = colors.onAction, modifier = Modifier.size(40.dp))
            }
            Text(
                title, fontSize = 28.sp, lineHeight = 34.sp, fontWeight = FontWeight.ExtraBold, color = colors.on, textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 24.dp).semantics { heading() }
            )
            Text(
                description, fontSize = 15.sp, lineHeight = 21.sp, fontWeight = FontWeight.Medium, color = colors.onVariant, textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 10.dp, bottom = 22.dp)
            )
            Column(
                Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)
            ) { content(colors) }
        }
        PageTopBar("", { 0f }, colors, onBack = onNavigateBack)
    }
}

/** A password with the eye that shows it; [problem] is why it is refused. */
@Composable
internal fun PhysicalCheckPasswordField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    colors: RedesignColors,
    problem: String? = null,
    onDone: (() -> Unit)? = null
) = Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    var visible by remember { mutableStateOf(false) }
    RedesignField(
        value, onValueChange, label, colors, labelInside = true,
        keyboardOptions = KeyboardOptions(
            autoCorrectEnabled = false, keyboardType = KeyboardType.Password, imeAction = if (onDone == null) ImeAction.Next else ImeAction.Done
        ),
        keyboardActions = if (onDone == null) KeyboardActions.Default else KeyboardActions { onDone() },
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation()
    ) {
        Icon(
            if (visible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
            contentDescription = stringResource(if (visible) Res.string.password_hide else Res.string.password_show), tint = colors.onVariant,
            modifier = Modifier.size(36.dp).redesignPress(role = Role.Button) { visible = !visible }.padding(7.dp)
        )
    }
    if (problem != null) FieldProblem(problem)
}

/** The way out of a password that is gone. */
@Composable
internal fun ForgotPassword(colors: RedesignColors, modifier: Modifier = Modifier, onClick: () -> Unit) = Box(
    modifier.heightIn(min = 44.dp).redesignPress(role = Role.Button, onClick = onClick).padding(horizontal = 12.dp), contentAlignment = Alignment.Center
) {
    Text(
        stringResource(Res.string.physical_check_forgot_password), fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold, color = colors.accent,
        textDecoration = TextDecoration.Underline
    )
}

/** Without the password everything that was written with it can only go. */
@Composable
internal fun ResetChecksDialog(model: PhysicalCheckModel, colors: RedesignColors, onDismiss: () -> Unit) {
    val showMessage = LocalShowMessage.current
    val doneText = stringResource(Res.string.physical_check_encryption_disabled)
    RedesignConfirm(
        stringResource(Res.string.physical_check_reset_title), stringResource(Res.string.physical_check_reset_message),
        stringResource(Res.string.physical_check_reset_confirm), colors, onDismiss, danger = true
    ) {
        onDismiss()
        model.resetAllData { showMessage(doneText) }
    }
}

/**
 * What stands in front of every physical-check screen (list, compare, security settings): the fingerprint/PIN when
 * that lock is on and this visit has not given it yet, a loader while the vault opens by itself, the password
 * when it cannot. [content] (with its sheets and dialogs) is composed only once all of them are passed, so nothing
 * of it stays on screen when the section locks again.
 */
@Composable
internal fun PhysicalCheckGate(model: PhysicalCheckModel, onNavigateBack: () -> Unit, content: @Composable () -> Unit) {
    // Null until read: nothing is shown before the locks are known
    val biometricEnabled by model.biometricEnabled.collectAsState(initial = null)
    val encryptionEnabled by model.encryptionEnabled.collectAsState(initial = null)
    val sessionActive by model.sessionActive.collectAsState()
    val isUnlocked by model.isUnlocked.collectAsState()
    val isAutoUnlocking by model.isAutoUnlocking.collectAsState()

    var biometricRetry by remember { mutableIntStateOf(0) }
    var password by remember { mutableStateOf("") }
    var wrongPassword by remember { mutableStateOf(false) }
    var resetting by remember { mutableStateOf(false) }
    val platform = LocalPhysicalCheckPlatform.current
    // Screenshots, screen recording and the app-switcher preview never show the section (lock screens included)
    platform.KeepPrivate()
    val biometricPrompt = platform.rememberBiometricPrompt(
        title = stringResource(Res.string.physical_check_protected_access),
        subtitle = stringResource(Res.string.physical_check_auth_reason)
    )

    LaunchedEffect(biometricEnabled, sessionActive, biometricRetry) {
        if (biometricEnabled == true && !sessionActive) {
            // Cancelled or failed: the lock screen stays with its button, no new prompt on its own
            if (biometricPrompt != null) biometricPrompt({ model.setSessionActive(true) }, {})
            else model.setSessionActive(true)
        }
    }

    when {
        biometricEnabled == null || encryptionEnabled == null -> PhysicalCheckLoading()
        biometricEnabled == true && !sessionActive -> PhysicalCheckLockScreen(
            icon = Icons.Rounded.Fingerprint,
            iconDescription = stringResource(Res.string.physical_check_fingerprint_cd),
            title = stringResource(Res.string.physical_check_protected_access),
            description = stringResource(Res.string.physical_check_fingerprint_desc),
            onNavigateBack = onNavigateBack
        ) { colors ->
            SheetButton(stringResource(Res.string.physical_check_auth_button), colors, Modifier.fillMaxWidth(), main = true, height = 48.dp) { biometricRetry++ }
        }
        encryptionEnabled == true && isAutoUnlocking -> PhysicalCheckLoading()
        encryptionEnabled == true && !isUnlocked -> PhysicalCheckLockScreen(
            icon = Icons.Rounded.Lock,
            iconDescription = stringResource(Res.string.physical_check_lock_cd),
            title = stringResource(Res.string.physical_check_encrypted_vault),
            description = stringResource(Res.string.physical_check_enter_password_desc),
            onNavigateBack = onNavigateBack
        ) { colors ->
            val unlock = { model.unlock(password, onSuccess = { password = "" }, onError = { wrongPassword = true }) }
            PhysicalCheckPasswordField(
                password, { password = it; wrongPassword = false }, stringResource(Res.string.physical_check_password_label), colors,
                problem = if (wrongPassword) stringResource(Res.string.physical_check_password_error) else null, onDone = unlock
            )
            SheetButton(stringResource(Res.string.physical_check_unlock), colors, Modifier.fillMaxWidth(), main = true, height = 48.dp, onClick = unlock)
            ForgotPassword(colors) { resetting = true }
        }
        else -> content()
    }

    if (resetting) ResetChecksDialog(model, rememberRedesignColors()) { resetting = false }
}

@Composable
private fun PhysicalCheckLoading() {
    Box(Modifier.fillMaxSize().background(rememberRedesignColors().page), contentAlignment = Alignment.Center) { GymLoadingIndicator() }
}
