package com.emanuel5014.trainable.ui.screens.onboarding

import com.emanuel5014.trainable.ui.components.floatingButtonBottom
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.WindowInsets
import com.emanuel5014.trainable.ui.screens.settings.title
import com.emanuel5014.trainable.ui.screens.settings.label
import com.emanuel5014.trainable.ui.screens.settings.ritmoColorName
import com.emanuel5014.trainable.sharedui.resources.app_style_material
import com.emanuel5014.trainable.sharedui.resources.app_style_ritmo
import com.emanuel5014.trainable.data.model.ScreenBackground
import com.emanuel5014.trainable.data.model.OriginalLook
import com.emanuel5014.trainable.data.model.AppStyle
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import com.emanuel5014.trainable.ui.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.onboarding_save_failed
import com.emanuel5014.trainable.sharedui.resources.theme_mode_dark
import com.emanuel5014.trainable.sharedui.resources.theme_mode_light
import com.emanuel5014.trainable.sharedui.resources.theme_mode_system
import com.emanuel5014.trainable.ui.components.LocalShowMessage
import com.emanuel5014.trainable.ui.components.isKeyboardVisible
import com.emanuel5014.trainable.ui.screens.settings.colorName
import com.emanuel5014.trainable.ui.redesign.LocalCardGlass
import com.emanuel5014.trainable.ui.redesign.Redesign
import com.emanuel5014.trainable.ui.redesign.RedesignText
import com.emanuel5014.trainable.ui.redesign.ScreenBackgroundLayer
import com.emanuel5014.trainable.ui.redesign.rememberSectionLook
import com.emanuel5014.trainable.ui.screens.settings.LocalSettingsLook
import com.emanuel5014.trainable.ui.util.PlatformBackHandler
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource

/**
 * The first-launch setup: Welcome, You, how one trains, Tweaks, the look in two steps (style and colours, then
 * background, bar and effects), Alerts, AI, Your data, Ready. The look is written as the user picks it; every
 * other choice is kept in [choices] and written once by [OnboardingModel.completeOnboarding] at the end.
 */
@Composable
fun OnboardingContent(
    model: OnboardingModel,
    onFinished: () -> Unit,
    choices: OnboardingChoices,
    /** Where the scan runs: providers, plus the on-device model when this phone can run it. */
    ai: OnboardingAi,
    selectedAiModelVariant: String,
    languageLabel: String,
    onPickLanguage: () -> Unit,
    restore: OnboardingRestore,
    dataLocal: @Composable () -> Unit,
    dataNextcloud: @Composable () -> Unit,
    /** The phone shares its wallpaper colours (Android 12+); [wallpaperColors] are those colours. */
    wallpaperSupported: Boolean = true,
    wallpaperColors: List<Int> = emptyList(),
    customVibrationSupported: Boolean = true,
    prepareCompletion: suspend (OnboardingChoices) -> Unit = {},
    /** Called when the user moves on from the Alerts step; the platform may ask for its permission here. */
    onNotificationsPageLeft: (timerEnabled: Boolean, membershipEnabled: Boolean) -> Unit = { _, _ -> }
) {
    val steps = onboardingSteps()
    val pagerState = rememberPagerState(pageCount = { steps.size })
    val scope = rememberCoroutineScope()
    val showMessage = LocalShowMessage.current
    var completing by remember { mutableStateOf(false) }
    // After the last step: the question about the guide; its answer finishes the setup
    var askingGuide by remember { mutableStateOf(false) }

    val themeSettings by model.themeSettings.collectAsState(initial = null)
    val themeMode by model.themeMode.collectAsState(initial = com.emanuel5014.trainable.data.model.OriginalLook.MODE)

    val currentStep = steps.getOrElse(pagerState.currentPage) { OnboardingStep.Welcome }
    val goTo: (OnboardingStep) -> Unit = { step ->
        val index = steps.indexOf(step)
        if (index >= 0) scope.launch { pagerState.animateScrollToPage(index) }
    }
    val back: () -> Unit = { scope.launch { pagerState.animateScrollToPage((pagerState.currentPage - 1).coerceAtLeast(0)) } }

    // Back goes to the previous step instead of leaving the app
    PlatformBackHandler(enabled = pagerState.currentPage > 0) { back() }

    // Moving forward from Alerts, by the button or by a swipe: tracked by step, since the AI step can come and go
    val notificationsPageLeft by rememberUpdatedState(onNotificationsPageLeft)
    val latestSteps by rememberUpdatedState(steps)
    LaunchedEffect(pagerState) {
        var previous = latestSteps.getOrNull(pagerState.currentPage)
        snapshotFlow { pagerState.currentPage }.collect { page ->
            val now = latestSteps.getOrNull(page)
            if (previous == OnboardingStep.Alerts && now != null && latestSteps.indexOf(now) > latestSteps.indexOf(OnboardingStep.Alerts)) {
                notificationsPageLeft(choices.timerNotificationsEnabled.value, choices.gymMembershipExpiryNotificationsEnabled.value)
            }
            previous = now
        }
    }

    val finish: (Boolean) -> Unit = { guide ->
        scope.launch {
            if (completing) return@launch
            completing = true
            try {
                prepareCompletion(choices)
                model.completeOnboarding(
                    choices.toSettings(ThemeChoice(model.themeSettings.first(), themeMode), selectedAiModelVariant)
                        .copy(guide = guide)
                )
                onFinished()
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                showMessage(getString(Res.string.onboarding_save_failed))
            } finally {
                completing = false
            }
        }
    }

    val themeLabel = when (themeMode) {
        1 -> stringResource(Res.string.theme_mode_light)
        2 -> stringResource(Res.string.theme_mode_dark)
        else -> stringResource(Res.string.theme_mode_system)
    }

    // "Ritmo · Oceano", "Material 3 · Da foto": the style and the name of its colour
    val theme = (themeSettings ?: OriginalLook.theme).migrated(wallpaperSupported, wallpaperColors)
    val ritmo = theme.appStyle == AppStyle.Ritmo
    val colorsLabel = stringResource(if (ritmo) Res.string.app_style_ritmo else Res.string.app_style_material) + " · " +
        if (ritmo) theme.ritmoColorName() else theme.colorName()
    val background by model.screenBackground.collectAsState(initial = ScreenBackground())
    val navBarStyle by model.navBarStyle.collectAsState(initial = OriginalLook.navBar)

    val look = rememberSectionLook(background)
    val colors = look.colors
    // The page of the app, with what the user wants behind it, under every step; the steps go by over it
    Box(Modifier.fillMaxSize().background(colors.page)) {
        ScreenBackgroundLayer(
            look.background, colors, photo = look.photo, modifier = Modifier.fillMaxSize().let { base -> look.cardGlass?.record(base) ?: base }
        )
        CompositionLocalProvider(LocalCardGlass provides look.cardGlass, LocalSettingsLook provides look) { RedesignText {
            HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize(), beyondViewportPageCount = 1) { page ->
                val step = steps[page]
                val hero: @Composable () -> Unit = {
                    OnboardingHeroShape(page, active = pagerState.currentPage == page, done = step == OnboardingStep.Ready, colors)
                }
                when (step) {
                    OnboardingStep.Welcome -> WelcomeStep(
                        languageLabel, onPickLanguage, onStart = { goTo(OnboardingStep.You) }, restore = restore,
                        onConnectedForRestore = { choices.connectedForRestoreOnly() }
                    )
                    OnboardingStep.You -> ProfileStep(choices, hero)
                    OnboardingStep.Style -> StyleStep(choices, hero)
                    OnboardingStep.Tweaks -> TweaksStep(choices, hero)
                    OnboardingStep.Colors -> ColorsStep(model, wallpaperSupported, wallpaperColors, hero)
                    OnboardingStep.Look -> LookStep(model, hero)
                    OnboardingStep.Alerts -> AlertsStep(choices, customVibrationSupported, hero)
                    OnboardingStep.Ai -> AiStep(choices, ai, hero)
                    OnboardingStep.Data -> DataStep(dataLocal, dataNextcloud, hero)
                    OnboardingStep.Ready -> ReadyStep(
                        choices, colorsLabel, themeLabel, backgroundLabel = if (ritmo) stringResource(background.style.label()) else null,
                        barLabel = stringResource(navBarStyle.title), goTo, hero
                    )
                }
            }

            // Fixed over the pages: back and progress (not on Welcome)
            AnimatedVisibility(currentStep != OnboardingStep.Welcome, Modifier.align(Alignment.TopCenter), enter = fadeIn(), exit = fadeOut()) {
                OnboardingTopRow(
                    progress = pagerState.currentPage / (steps.size - 1).coerceAtLeast(1).toFloat(), colors, onBack = back,
                    modifier = Modifier.statusBarsPadding().widthIn(max = SetupWidth).padding(horizontal = Redesign.Margin)
                )
            }

            // The keyboard covers the button anyway: the step has the whole screen while typing
            AnimatedVisibility(
                !isKeyboardVisible && currentStep != OnboardingStep.Welcome, Modifier.align(Alignment.BottomCenter).widthIn(max = SetupWidth).fillMaxWidth(),
                enter = fadeIn(), exit = fadeOut()
            ) {
                Box(Modifier.windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Horizontal)).padding(horizontal = Redesign.Margin).padding(bottom = floatingButtonBottom()), contentAlignment = Alignment.CenterEnd) {
                    OnboardingNextButton(isLast = currentStep == OnboardingStep.Ready, enabled = !completing, colors, onClick = {
                        if (currentStep == OnboardingStep.Ready) askingGuide = true
                        else scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                    })
                }
            }
        } }
        if (askingGuide) GuideQuestion(enabled = !completing, onYes = { finish(true) }, onNo = { finish(false) }, onDismiss = { askingGuide = false })
    }
}
