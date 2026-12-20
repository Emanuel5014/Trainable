package com.emanuel5014.trainable.ui.screens.onboarding

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.emanuel5014.trainable.ui.components.isKeyboardVisible
import com.emanuel5014.trainable.ui.redesign.PageHeader
import com.emanuel5014.trainable.ui.redesign.Redesign
import com.emanuel5014.trainable.ui.redesign.TopBarProgress
import com.emanuel5014.trainable.ui.redesign.TopBarVeil
import com.emanuel5014.trainable.ui.redesign.fadesUnderButtons
import com.emanuel5014.trainable.ui.screens.settings.settingsColors

/** Widest the content gets; on tablets and landscape it is centred instead of stretched. */
internal val SetupWidth = 560.dp

/** Between two parts of a step. */
internal val SetupGap = 16.dp

/** From the bottom of the screen, over what the system keeps, to the buttons. */
internal val SetupButtonGap = 16.dp

/**
 * One step of the setup: its mark ([hero]), the line that says what it is about, its name and what there is to choose. It
 * scrolls under the back button and the progress, which stay where they are, and fades out behind "Continue".
 */
@Composable
internal fun OnboardingPage(
    eyebrow: String,
    title: String,
    hero: @Composable () -> Unit,
    subtitle: String? = null,
    /** Short where something stays still right below the bar ([LivePreview]). */
    tightVeil: Boolean = false,
    content: @Composable ColumnScope.(ScrollState) -> Unit
) {
    val colors = settingsColors()
    val scroll = rememberScrollState()
    val density = LocalDensity.current
    val bar = remember(density, scroll) { TopBarProgress { with(density) { scroll.value.toDp().value } } }
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    // While typing there is no button to fade under, and the step has all the room there is
    val typing = isKeyboardVisible
    Box(Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .then(if (typing) Modifier else Modifier.fadesUnderButtons(bottom))
                .verticalScroll(scroll)
                .fillMaxWidth()
                .wrapContentWidth()
                .widthIn(max = SetupWidth)
                .fillMaxWidth()
                .padding(horizontal = Redesign.Margin)
                .padding(top = top + Redesign.TopBarHeight + 12.dp, bottom = if (typing) 24.dp else bottom + SetupButtonGap + 56.dp + 32.dp),
            verticalArrangement = Arrangement.spacedBy(SetupGap)
        ) {
            Column(Modifier.padding(bottom = 4.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                hero()
                // The titles were written on two lines for the old, larger type
                PageHeader(eyebrow, title.replace('\n', ' '), colors, bar = null, subtitle = subtitle)
            }
            content(scroll)
        }
        Box(Modifier.align(Alignment.TopCenter)) { TopBarVeil(top = top, alpha = { bar.veil }, colors = colors, fade = if (tightVeil) 4.dp else 28.dp) }
    }
}
