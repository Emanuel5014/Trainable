package com.emanuel5014.trainable.ui.screens.onboarding

import com.emanuel5014.trainable.ui.screens.settings.WorkoutGlowRows
import com.emanuel5014.trainable.data.model.WorkoutGlow
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp
import com.emanuel5014.trainable.data.model.AppStyle
import com.emanuel5014.trainable.data.model.GlassSettings
import com.emanuel5014.trainable.data.model.NavBarStyle
import com.emanuel5014.trainable.data.model.ScreenBackground
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.frosted_windows
import com.emanuel5014.trainable.sharedui.resources.frosted_windows_desc
import com.emanuel5014.trainable.sharedui.resources.frosted_windows_unavailable
import com.emanuel5014.trainable.sharedui.resources.liquid_glass
import com.emanuel5014.trainable.sharedui.resources.liquid_glass_desc
import com.emanuel5014.trainable.sharedui.resources.onboarding_details_glass
import com.emanuel5014.trainable.sharedui.resources.onboarding_details_title
import com.emanuel5014.trainable.ui.redesign.RedesignText
import com.emanuel5014.trainable.ui.screens.settings.AppearancePreview
import com.emanuel5014.trainable.ui.screens.settings.NavBarChoice
import com.emanuel5014.trainable.ui.screens.settings.PreviewScene
import com.emanuel5014.trainable.ui.screens.settings.PreviewSpot
import com.emanuel5014.trainable.ui.screens.settings.ScreenBackgroundPanel
import com.emanuel5014.trainable.ui.screens.settings.SettingsCard
import com.emanuel5014.trainable.ui.screens.settings.SettingsNote
import com.emanuel5014.trainable.ui.screens.settings.SettingsToggleRow
import com.emanuel5014.trainable.ui.theme.GlassCanBlur
import com.emanuel5014.trainable.ui.theme.LocalAppLook
import org.jetbrains.compose.resources.stringResource

/**
 * "Rifinisci l'aspetto": what is behind the screens (Ritmo only, as in Settings), the navigation bar and the effects,
 * written at once. The style and its colours come just before ([ColorsStep]).
 */
@Composable
fun LookStep(model: OnboardingModel, hero: @Composable () -> Unit) {
    val stored by model.screenBackground.collectAsState(initial = null)
    val navBarStyle by model.navBarStyle.collectAsState(initial = NavBarStyle.Floating)
    val glass by model.glassSettings.collectAsState(initial = GlassSettings())
    val glow by model.workoutGlow.collectAsState(initial = true)
    val glowIntensity by model.workoutGlowIntensity.collectAsState(initial = WorkoutGlow.DEFAULT_INTENSITY)
    // The preview turns to the part of the app the last choice shows in
    var scene by remember { mutableStateOf(PreviewScene.Home) }
    // What is under the finger, until it is kept
    var live by remember(stored) { mutableStateOf(stored) }
    var liveGlow by remember(glow, glowIntensity) { mutableStateOf<Float?>(null) }

    OnboardingPage(underTopRow = true) {
        hero()
        OnboardingTitle(stringResource(Res.string.onboarding_details_title))
        LivePreview(model, scene, live, liveGlow)
        RedesignText {
            Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
                stored?.takeIf { LocalAppLook.current.appStyle == AppStyle.Ritmo }?.let { background ->
                    ScreenBackgroundPanel(
                        background, { scene = PreviewScene.Home; model.setScreenBackgroundStyle(it) }, model::setScreenBackgroundIntensity,
                        model::setScreenBackgroundBlur, onPhotoSaved = { scene = PreviewScene.Home; model.setScreenBackgroundPhoto(it) },
                        onLive = { scene = PreviewScene.Home; live = it }
                    )
                }
                NavBarChoice(navBarStyle) { scene = PreviewScene.Home; model.setNavBarStyle(it) }
                SettingsCard {
                    WorkoutGlowRows(
                        glow, glowIntensity, { scene = PreviewScene.Workout; model.setWorkoutGlow(it) }, model::setWorkoutGlowIntensity,
                        onSlide = { scene = PreviewScene.Workout; liveGlow = it }
                    )
                    SettingsToggleRow(
                        stringResource(Res.string.frosted_windows), glass.frost && GlassCanBlur, { scene = PreviewScene.Window; model.setFrostedWindows(it) },
                        icon = Icons.Rounded.BlurOn, enabled = GlassCanBlur,
                        description = stringResource(if (GlassCanBlur) Res.string.frosted_windows_desc else Res.string.frosted_windows_unavailable)
                    )
                    SettingsToggleRow(
                        stringResource(Res.string.liquid_glass), glass.enabled, { scene = PreviewScene.Home; model.setLiquidGlassEnabled(it) },
                        icon = Icons.Rounded.AutoAwesome, description = stringResource(Res.string.liquid_glass_desc)
                    )
                }
                if (glass.enabled) SettingsNote(stringResource(Res.string.onboarding_details_glass))
            }
        }
    }
}

/** The piece of the app of Settings › Appearance, with the choices as they are now; it stays in sight while the rest scrolls. */
@Composable
internal fun ColumnScope.LivePreview(model: OnboardingModel, scene: PreviewScene, live: ScreenBackground? = null, liveGlow: Float? = null) {
    val background by model.screenBackground.collectAsState(initial = ScreenBackground())
    val bar by model.navBarStyle.collectAsState(initial = NavBarStyle.Floating)
    val glass by model.glassSettings.collectAsState(initial = GlassSettings())
    val glow by model.workoutGlowShown.collectAsState(initial = WorkoutGlow.DEFAULT_INTENSITY)
    val spot = remember { PreviewSpot() }
    StaysInSight { RedesignText { AppearancePreview(scene, live ?: background, bar, glass, spot, liveGlow ?: glow, workoutPanel = false) } }
}
