package com.emanuel5014.trainable.ui.components.shared

import androidx.compose.runtime.Composable
import com.emanuel5014.trainable.data.ai.backend.ConsentRequest
import com.emanuel5014.trainable.data.ai.remote.GeminiEndpoint
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.ai_consent_body
import com.emanuel5014.trainable.sharedui.resources.ai_consent_continue
import com.emanuel5014.trainable.sharedui.resources.ai_consent_gemini_note
import com.emanuel5014.trainable.sharedui.resources.ai_consent_title
import com.emanuel5014.trainable.ui.redesign.RedesignConfirm
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import org.jetbrains.compose.resources.stringResource

/** Asks, once per provider, whether a photo of a sheet may leave the phone for [ConsentRequest.host]. */
@Composable
fun ScanConsentDialog(
    request: ConsentRequest,
    onAccept: () -> Unit,
    onDecline: () -> Unit
) {
    val body = stringResource(Res.string.ai_consent_body, request.host)
    RedesignConfirm(
        title = stringResource(Res.string.ai_consent_title),
        text = if (request.host.equals(GeminiEndpoint.HOST, ignoreCase = true)) "$body\n\n${stringResource(Res.string.ai_consent_gemini_note)}" else body,
        confirmLabel = stringResource(Res.string.ai_consent_continue),
        colors = rememberRedesignColors(),
        onDismiss = onDecline,
        onConfirm = onAccept
    )
}
