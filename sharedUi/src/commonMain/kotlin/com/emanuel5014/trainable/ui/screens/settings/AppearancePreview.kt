package com.emanuel5014.trainable.ui.screens.settings

import com.emanuel5014.trainable.ui.screens.workout.OnWorkoutPage
import com.emanuel5014.trainable.ui.screens.workout.WorkoutBackground
import com.emanuel5014.trainable.ui.screens.workout.rememberWorkoutLook
import com.emanuel5014.trainable.ui.screens.workout.workoutColors
import com.emanuel5014.trainable.ui.redesign.veil
import com.emanuel5014.trainable.ui.redesign.sheetBody
import com.emanuel5014.trainable.ui.redesign.frostRadius
import com.emanuel5014.trainable.ui.theme.plainFrost
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import androidx.navigation.compose.rememberNavController
import com.emanuel5014.trainable.data.model.GlassPart
import com.emanuel5014.trainable.data.model.GlassSettings
import com.emanuel5014.trainable.data.model.NavBarStyle
import com.emanuel5014.trainable.data.model.ScreenBackground
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.cancel
import com.emanuel5014.trainable.sharedui.resources.exercises_title
import com.emanuel5014.trainable.sharedui.resources.home_quick_workout
import com.emanuel5014.trainable.sharedui.resources.home_start_workout
import com.emanuel5014.trainable.sharedui.resources.next_exercise_btn
import com.emanuel5014.trainable.sharedui.resources.next_set_done
import com.emanuel5014.trainable.sharedui.resources.screen_background_intensity
import com.emanuel5014.trainable.sharedui.resources.start
import com.emanuel5014.trainable.sharedui.resources.tactile_feedback
import com.emanuel5014.trainable.sharedui.resources.weekly_goal
import com.emanuel5014.trainable.ui.components.BottomNavBar
import com.emanuel5014.trainable.ui.components.BottomNavBarExpressive
import com.emanuel5014.trainable.ui.components.BottomNavBarFlo
import com.emanuel5014.trainable.ui.components.BottomNavBarGlass
import com.emanuel5014.trainable.ui.components.FloatingNavBar
import com.emanuel5014.trainable.ui.components.NavBarAction
import com.emanuel5014.trainable.ui.components.ExerciseSearchField
import com.emanuel5014.trainable.ui.redesign.LocalCardGlass
import com.emanuel5014.trainable.ui.redesign.Redesign
import com.emanuel5014.trainable.ui.redesign.RedesignCard
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.redesign.RedesignMotion
import com.emanuel5014.trainable.ui.redesign.RedesignSlider
import com.emanuel5014.trainable.ui.redesign.RedesignText
import com.emanuel5014.trainable.ui.redesign.RedesignToggle
import com.emanuel5014.trainable.ui.redesign.ScreenBackgroundLayer
import com.emanuel5014.trainable.ui.redesign.SheetButton
import com.emanuel5014.trainable.ui.redesign.TopAction
import com.emanuel5014.trainable.ui.redesign.TopActions
import com.emanuel5014.trainable.ui.redesign.openRing
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import com.emanuel5014.trainable.ui.redesign.rememberSectionLook
import com.emanuel5014.trainable.ui.redesign.sheet
import com.emanuel5014.trainable.ui.redesign.sheetRim
import com.emanuel5014.trainable.ui.theme.LocalAppGlassBackdrop
import com.emanuel5014.trainable.ui.theme.LocalGlassSettings
import com.emanuel5014.trainable.ui.theme.actionGlass
import com.emanuel5014.trainable.ui.theme.actionGlassSource
import com.emanuel5014.trainable.ui.theme.panelGlass
import com.emanuel5014.trainable.ui.theme.rememberPanelGlassSource
import com.emanuel5014.trainable.ui.theme.surfaceGlass
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.shapes.RoundedRectangle
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeSource
import org.jetbrains.compose.resources.stringResource

/** The pieces of the app the preview can be. */
internal enum class PreviewScene { Home, Screen, Workout, Controls, Window }

/** Where the preview points at for a moment, because that is what has just been changed. */
internal class PreviewSpot {
    var part by mutableStateOf<GlassPart?>(null)
        private set
    var times by mutableIntStateOf(0)
        private set

    private var shownAt: TimeSource.Monotonic.ValueTimeMark? = null

    fun show(part: GlassPart) {
        this.part = part
        shownAt = TimeSource.Monotonic.markNow()
        times++
    }

    /** It was just now: also for a scene that comes in because of it, not for one that is opened later. */
    fun isFresh(part: GlassPart) = part == this.part && (shownAt?.elapsedNow() ?: Duration.INFINITE) < 600.milliseconds
}

/** The design's phone is this wide: the preview is a screen of that width, only made smaller. */
private val FrameWidth = 390.dp
private val FrameHeight = 780.dp
private val SceneHeight = 250.dp
internal val PreviewRatio = FrameWidth / SceneHeight

/**
 * The lower part of a screen of the app, drawn by the app's own pieces (background, cards, bars, glass) with the choices
 * as they are now, so it changes exactly as the app does. It says nothing and cannot be touched, but for the controls,
 * whose glass only shows while they move. Without its [workoutPanel] a workout shows all of its page.
 */
@Composable
internal fun AppearancePreview(scene: PreviewScene, background: ScreenBackground, bar: NavBarStyle, glass: GlassSettings, spot: PreviewSpot, workoutGlow: Float, workoutPanel: Boolean = true) {
    BoxWithConstraints(Modifier.fillMaxWidth().clearAndSetSemantics { }, contentAlignment = Alignment.Center) {
        val width = minOf(maxWidth, 460.dp)
        val shape = RoundedRectangle(Redesign.CardRadius)
        val real = LocalDensity.current
        Box(Modifier.width(width).height(width * (SceneHeight / FrameWidth)).clip(shape).border(1.dp, settingsColors().separator, shape)) {
            CompositionLocalProvider(
                // A picture of the app: it keeps its proportions with large fonts too
                LocalDensity provides Density(real.density * (width / FrameWidth), 1f),
                LocalGlassSettings provides glass
            ) {
                RedesignText {
                    Crossfade(scene, Modifier.fillMaxSize().focusProperties { canFocus = false }, tween(RedesignMotion.OPEN), label = "scene") { shown ->
                        when (shown) {
                            PreviewScene.Home -> HomeScene(background, bar, spot)
                            PreviewScene.Screen -> ScreenScene(background, spot)
                            PreviewScene.Workout -> WorkoutScene(workoutGlow, spot, workoutPanel)
                            PreviewScene.Controls -> ControlsScene(background, spot)
                            PreviewScene.Window -> WindowScene(background, bar, glass, spot)
                        }
                    }
                }
            }
            if (scene != PreviewScene.Controls) Box(Modifier.matchParentSize().pointerInput(Unit) { })
        }
    }
}

/** The page under a scene, as every screen of the app builds it; [record] copies what the glass over it bends. */
@Composable
private fun ScenePage(background: ScreenBackground, record: Modifier = Modifier, content: @Composable BoxScope.(RedesignColors) -> Unit) {
    val look = rememberSectionLook(background)
    Box(Modifier.fillMaxSize().then(record)) {
        // As tall as a whole screen, seen from its bottom: the drawing has the place and the size it has there
        ScreenBackgroundLayer(
            look.background, look.colors, photo = look.photo,
            modifier = Modifier.wrapContentHeight(Alignment.Bottom, unbounded = true).fillMaxWidth().height(FrameHeight).let { look.cardGlass?.record(it) ?: it }
        )
        CompositionLocalProvider(LocalCardGlass provides look.cardGlass, LocalSettingsLook provides look) { content(look.colors) }
    }
}

// --- The Dashboard, with the bar ---

@Composable
private fun HomeScene(background: ScreenBackground, bar: NavBarStyle, spot: PreviewSpot) {
    val glass = LocalGlassSettings.current
    val page = MaterialTheme.colorScheme.surface
    val haze = rememberHazeState()
    val screen = rememberLayerBackdrop {
        drawRect(page)
        drawContent()
    }
    val glassBar = bar == NavBarStyle.Floating && glass.isOn(GlassPart.NavBar)
    val glassAction = glass.isOn(GlassPart.ActionButtons)
    Box(Modifier.fillMaxSize()) {
        ScenePage(background, Modifier.hazeSource(haze).then(if (glassBar || glassAction) Modifier.actionGlassSource(screen) else Modifier)) { colors ->
            Column(Modifier.padding(horizontal = Redesign.Margin).padding(top = 6.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                GoalCard(colors, spot)
                SuggestedCard(colors, spot)
            }
        }
        Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().consumeWindowInsets(WindowInsets.systemBars)) {
            SceneBar(bar, glassBar, if (glassAction) screen else null, screen, haze, spot)
        }
    }
}

@Composable
private fun GoalCard(colors: RedesignColors, spot: PreviewSpot) = RedesignCard(colors.cardMid, Modifier.fillMaxWidth().spot(spot, GlassPart.Cards, Redesign.CardRadius)) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Spacer(
            Modifier.size(56.dp).drawWithContent {
                val stroke = Stroke(7.dp.toPx(), cap = StrokeCap.Round)
                val inset = stroke.width / 2
                val ring = Size(size.width - stroke.width, size.height - stroke.width)
                drawArc(colors.track, 0f, 360f, false, Offset(inset, inset), ring, style = stroke)
                drawArc(colors.gradient, -90f, 240f, false, Offset(inset, inset), ring, style = stroke)
            }
        )
        Column(Modifier.weight(1f)) {
            SceneText("2/3", 26, colors.on)
            SceneText(stringResource(Res.string.weekly_goal), 14, colors.onVariant)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            repeat(3) { Box(Modifier.size(width = 10.dp, height = 34.dp).background(if (it < 2) colors.done else colors.track, CircleShape)) }
        }
    }
}

@Composable
private fun SuggestedCard(colors: RedesignColors, spot: PreviewSpot) = RedesignCard(colors.cardHigh, Modifier.fillMaxWidth().spot(spot, GlassPart.Cards, Redesign.CardRadius)) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Tile(Icons.Rounded.FitnessCenter, colors)
        // Short: the button of the bar floats over the rest of the line
        SceneText("Push", 18, colors.on)
    }
    // What runs under the bar, for it to blur or bend
    Row(Modifier.padding(top = 18.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        listOf("80 kg", "32 kg", "45 kg").forEachIndexed { index, weight ->
            Box(
                Modifier.weight(1f).height(44.dp).background(if (index == 1) colors.gradientEnd else colors.action, RoundedCornerShape(Redesign.TileRadius)),
                contentAlignment = Alignment.Center
            ) { SceneText(weight, 16, if (index == 1) colors.onGradientEnd else colors.onAction) }
        }
    }
}

/** The bar in use and the main button, over it or beside it. */
@Composable
private fun SceneBar(
    bar: NavBarStyle, glassBar: Boolean, action: LayerBackdrop?, screen: LayerBackdrop, haze: HazeState, spot: PreviewSpot
) {
    val colors = settingsColors()
    val controller = rememberNavController()
    val pager = rememberPagerState { 5 }
    val label = stringResource(Res.string.home_quick_workout)
    when (bar) {
        NavBarStyle.Floating, NavBarStyle.Classic -> Column(horizontalAlignment = Alignment.End) {
            val material = colors.material
            val body = if (material) MaterialTheme.colorScheme.primaryContainer else colors.action
            val ink = if (material) MaterialTheme.colorScheme.onPrimaryContainer else colors.onAction
            val corner = if (material) 16.dp else FloatingNavBar.ActionHeight / 2
            Row(
                Modifier
                    .padding(end = if (bar == NavBarStyle.Classic) Redesign.Margin else FloatingNavBar.Margin, bottom = FloatingNavBar.ActionGap)
                    .spot(spot, GlassPart.ActionButtons, corner)
                    .height(FloatingNavBar.ActionHeight)
                    .actionGlass(action, body, corner)
                    .then(if (action == null) Modifier.background(body, RoundedCornerShape(corner)) else Modifier)
                    .padding(horizontal = FloatingNavBar.ActionPadding),
                horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.Bolt, contentDescription = null, tint = ink, modifier = Modifier.size(FloatingNavBar.ActionIcon))
                SceneText(label, 16, ink)
            }
            if (bar == NavBarStyle.Classic) BottomNavBar(controller, pager, systemInset = 0.dp)
            else Box {
                if (glassBar) BottomNavBarGlass(controller, pager, screen, colors.dark, LocalGlassSettings.current.intensity, systemInset = 0.dp)
                else BottomNavBarFlo(controller, pager, haze, colors.dark, systemInset = 0.dp)
                // The bar keeps its margins inside itself
                Box(Modifier.matchParentSize().padding(start = FloatingNavBar.Margin, end = FloatingNavBar.Margin, bottom = FloatingNavBar.Margin).spot(spot, GlassPart.NavBar, FloatingNavBar.Height / 2))
            }
        }
        NavBarStyle.Expressive -> {
            val quick = remember(label) { NavBarAction.Click(Icons.Rounded.Bolt, label, onClick = {}) }
            CompositionLocalProvider(LocalAppGlassBackdrop provides action) { BottomNavBarExpressive(controller, pager, actionOf = { quick }, systemInset = 0.dp, isPreview = true) }
        }
    }
}

// --- A list, with the buttons at the top and the search ---

@Composable
private fun ScreenScene(background: ScreenBackground, spot: PreviewSpot) = ScenePage(background) { colors ->
    Column(Modifier.padding(horizontal = Redesign.Margin).padding(top = 16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SceneText(stringResource(Res.string.exercises_title), 28, colors.on, Modifier.weight(1f))
            TopActions(
                listOf(TopAction(Icons.Rounded.Tune, null) {}, TopAction(Icons.Rounded.MoreVert, null) {}), colors,
                Modifier.spot(spot, GlassPart.HeaderButtons, Redesign.TopControl / 2)
            )
        }
        ExerciseSearchField("", {}, Modifier.spot(spot, GlassPart.SearchBars, 28.dp), onPage = true)
        GoalCard(colors, spot)
    }
}

// --- The workout, with its panel ---

@Composable
private fun WorkoutScene(glow: Float, spot: PreviewSpot, panel: Boolean) {
    val look = rememberWorkoutLook(glow)
    val recorded = rememberPanelGlassSource()
    val source = recorded.takeIf { LocalGlassSettings.current.isOn(GlassPart.WorkoutPanel) }
    Box(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize().actionGlassSource(recorded)) { OnWorkoutPage(look) {
            val colors = workoutColors()
            WorkoutBackground(look, resting = false, look.cardGlass?.record(Modifier) ?: Modifier)
            Column(Modifier.padding(horizontal = Redesign.Margin).padding(top = 14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                repeat(4) { index ->
                    val done = index < 2
                    RedesignCard(colors.cardMid, Modifier.fillMaxWidth(), radius = Redesign.RowRadius, contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            SceneText("${index + 1}", 15, colors.onVariant)
                            SceneText("80 kg", 18, colors.on)
                            SceneText("× 8", 18, colors.onVariant, Modifier.weight(1f))
                            val (line, tint) = colors.openRing()
                            Box(
                                Modifier.size(34.dp).then(if (done) Modifier.background(colors.action, CircleShape) else Modifier.background(tint, CircleShape).border(2.dp, line, CircleShape)),
                                contentAlignment = Alignment.Center
                            ) { if (done) Icon(Icons.Rounded.Check, contentDescription = null, tint = colors.onAction, modifier = Modifier.size(20.dp)) }
                        }
                    }
                }
            }
        } }
        if (!panel) return@Box
        val colors = rememberRedesignColors()
        val shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .spot(spot, GlassPart.WorkoutPanel, 32.dp)
                .then(
                    when {
                        source != null -> Modifier.panelGlass(source, shape, colors.sheet)
                        recorded != null -> Modifier.plainFrost(recorded, { shape }, colors.sheetBody).border(0.5.dp, colors.sheetRim, shape)
                        else -> Modifier.background(colors.sheet, shape).border(0.5.dp, colors.sheetRim, shape)
                    }
                )
                .padding(horizontal = 16.dp).padding(top = 8.dp, bottom = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(Modifier.size(width = 36.dp, height = 4.dp).background(colors.onVariant.copy(alpha = 0.4f), CircleShape))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                NavPill(Icons.AutoMirrored.Rounded.ArrowBack, null, colors, spot)
                NavPill(Icons.AutoMirrored.Rounded.ArrowForward, stringResource(Res.string.next_exercise_btn), colors, spot)
            }
            SheetButton(stringResource(Res.string.next_set_done), colors, Modifier.fillMaxWidth(), icon = Icons.Rounded.Check, main = true, height = 52.dp) {}
        }
    }
}

@Composable
private fun NavPill(icon: ImageVector, label: String?, colors: RedesignColors, spot: PreviewSpot) {
    val (line, tint) = colors.openRing()
    val glass = LocalGlassSettings.current.isOn(GlassPart.WorkoutNav)
    Row(
        Modifier.spot(spot, GlassPart.WorkoutNav, 22.dp).surfaceGlass(GlassPart.WorkoutNav).height(44.dp).widthIn(min = 44.dp)
            .then(if (glass) Modifier else Modifier.background(tint, CircleShape)).border(1.dp, line, CircleShape)
            .padding(horizontal = if (label == null) 12.dp else 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically
    ) {
        if (label != null) SceneText(label, 14, colors.on)
        Icon(icon, contentDescription = null, tint = colors.on, modifier = Modifier.size(18.dp))
    }
}

// --- The controls, to be tried ---

@Composable
private fun ControlsScene(background: ScreenBackground, spot: PreviewSpot) = ScenePage(background) { colors ->
    var checked by remember { mutableStateOf(true) }
    var value by remember { mutableFloatStateOf(0.6f) }
    RedesignCard(colors.cardHigh, Modifier.align(Alignment.Center).padding(horizontal = Redesign.Margin).fillMaxWidth(), contentPadding = PaddingValues(20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SceneText(stringResource(Res.string.tactile_feedback), 18, colors.on, Modifier.weight(1f))
            Box(Modifier.spot(spot, GlassPart.Switches, 20.dp)) { RedesignToggle(checked, colors, onCheckedChange = { checked = it }) }
        }
        Spacer(Modifier.height(22.dp))
        SceneText(stringResource(Res.string.screen_background_intensity), 18, colors.on)
        RedesignSlider(value, { value = it }, colors, Modifier.padding(top = 4.dp).spot(spot, GlassPart.Sliders, 24.dp))
    }
}

// --- A sheet over the Dashboard ---

@Composable
private fun WindowScene(background: ScreenBackground, bar: NavBarStyle, glass: GlassSettings, spot: PreviewSpot) {
    val colors = rememberRedesignColors()
    // As the app blurs what is behind its windows
    val radius = when {
        colors.frosted -> frostRadius().value
        glass.isOn(GlassPart.Overlays) -> lerp(16f, 40f, glass.intensity) * glass.blurScale
        else -> 0f
    }
    Box(Modifier.fillMaxSize()) {
        Box(if (radius > 0f) Modifier.blur(radius.dp) else Modifier) { HomeScene(background, bar, spot) }
        Box(Modifier.matchParentSize().background(if (colors.frosted) colors.veil else Color.Black.copy(alpha = 0.4f)))
        val shape = RoundedRectangle(36.dp)
        Column(
            Modifier.align(Alignment.Center).padding(horizontal = 36.dp).fillMaxWidth().spot(spot, GlassPart.Overlays, 36.dp)
                .background(colors.sheetBody, shape).border(0.5.dp, colors.sheetRim, shape).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            SceneText(stringResource(Res.string.home_start_workout), 22, colors.on)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SheetButton(stringResource(Res.string.cancel), colors, Modifier.weight(1f), height = 48.dp) {}
                SheetButton(stringResource(Res.string.start), colors, Modifier.weight(1f), main = true, height = 48.dp) {}
            }
        }
    }
}

// --- Pieces ---

@Composable
private fun Tile(icon: ImageVector, colors: RedesignColors) =
    Box(Modifier.size(44.dp).background(colors.tile, RoundedCornerShape(Redesign.TileRadius)), contentAlignment = Alignment.Center) {
        Icon(icon, contentDescription = null, tint = colors.onTile, modifier = Modifier.size(24.dp))
    }

@Composable
private fun SceneText(text: String, size: Int, color: Color, modifier: Modifier = Modifier) = Text(
    text, fontSize = size.sp, lineHeight = (size * 1.25f).sp, fontWeight = FontWeight.Bold, color = color, maxLines = 1, overflow = TextOverflow.Ellipsis,
    modifier = modifier
)

/** A line of the accent around [part] that shows and fades when it is what has just been changed. */
@Composable
private fun Modifier.spot(spot: PreviewSpot, part: GlassPart, corner: Dp): Modifier {
    val shown = remember { Animatable(0f) }
    LaunchedEffect(spot.times) {
        if (!spot.isFresh(part)) return@LaunchedEffect shown.snapTo(0f)
        shown.animateTo(1f, tween(160))
        shown.animateTo(0f, tween(900, delayMillis = 450))
    }
    val color = settingsColors().accent
    return drawWithContent {
        drawContent()
        if (shown.value == 0f) return@drawWithContent
        val gap = 4.dp.toPx()
        drawRoundRect(
            color, Offset(-gap, -gap), Size(size.width + gap * 2, size.height + gap * 2), CornerRadius(corner.toPx() + gap), Stroke(2.5.dp.toPx()),
            alpha = shown.value
        )
    }
}
