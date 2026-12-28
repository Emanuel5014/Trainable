package com.emanuel5014.trainable.ui.music

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.layout.layout
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.derivedStateOf
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.domain.exercise.DurationDigits
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.emom_action_pause
import com.emanuel5014.trainable.sharedui.resources.heart_allow
import com.emanuel5014.trainable.sharedui.resources.music_controls
import com.emanuel5014.trainable.sharedui.resources.music_next
import com.emanuel5014.trainable.sharedui.resources.music_nothing
import com.emanuel5014.trainable.sharedui.resources.music_play
import com.emanuel5014.trainable.sharedui.resources.music_position
import com.emanuel5014.trainable.sharedui.resources.music_previous
import com.emanuel5014.trainable.ui.redesign.PillOrigin
import com.emanuel5014.trainable.ui.redesign.PillWindow
import com.emanuel5014.trainable.ui.redesign.PillWindowPlace
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.redesign.RedesignMotion
import com.emanuel5014.trainable.ui.redesign.RedesignSlider
import com.emanuel5014.trainable.ui.redesign.SheetButton
import com.emanuel5014.trainable.ui.redesign.redesignButton
import com.emanuel5014.trainable.ui.screens.onboarding.rememberReduceMotion
import com.emanuel5014.trainable.ui.screens.workout.PlayPauseIcon
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource

/**
 * The music of the phone under the pill it opens out of, which stays at the top of it: the cover, the title, where it is
 * and the three buttons, on a surface lit by the colours of the cover ([rememberMusicAura]). [heard] is null until the player is known. [face] is the pill on the page, [header] the same one in the window.
 */
@Composable
fun MusicWindow(
    origin: PillOrigin, music: MusicControls, heard: MusicNow?, colors: RedesignColors, face: @Composable () -> Unit, header: @Composable () -> Unit
) {
    // Looked for before the window opens: it opens in the colours of the cover
    val cover = rememberCoverTints(heard?.track?.cover)
    if (origin.open) PillWindow(
        origin, colors, radius = 16.dp, title = stringResource(Res.string.music_controls), place = PillWindowPlace.Island, face = face, header = { header() },
        aura = rememberMusicAura(cover, heard?.playing == true, colors)
    ) { MusicPanel(music, heard, cover, rememberCoverPanelColors(cover, colors)) }
}

@Composable
private fun MusicPanel(music: MusicControls, heard: MusicNow?, cover: List<CoverTint>, colors: RedesignColors) {
    val now = heard ?: MusicNow()
    // A tap shows at once; what the player answers comes a moment later and has the last word
    var asked by remember { mutableStateOf<Boolean?>(null) }
    LaunchedEffect(asked, now.playing) {
        if (asked == now.playing) asked = null
        if (asked != null) {
            delay(1500)
            asked = null
        }
    }
    val playing = asked ?: now.playing
    Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Cover(now.track?.cover, colors)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    now.track?.title ?: stringResource(if (now.missing || heard == null) Res.string.music_controls else Res.string.music_nothing),
                    fontSize = 17.sp, lineHeight = 22.sp, fontWeight = FontWeight.Bold, color = colors.on, maxLines = 2, overflow = TextOverflow.Ellipsis
                )
                (now.track?.artist ?: if (now.missing) stringResource(music.reach.missing) else null)?.let {
                    Text(
                        it, fontSize = 14.sp, lineHeight = 19.sp, fontWeight = FontWeight.Medium, color = colors.onVariant,
                        maxLines = if (now.track != null) 1 else 5, overflow = TextOverflow.Ellipsis
                    )
                }
                now.track?.album?.let {
                    Text(
                        it, fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.Medium, color = colors.onVariant, maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        if (now.missing) SheetButton(stringResource(Res.string.heart_allow), colors, Modifier.fillMaxWidth(), onClick = music::allow)
        now.track?.takeIf { it.lengthMs > 0 }?.let { Position(it, playing, colors, music::seek) }
        if (now.commands) Row(
            Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(26.dp, Alignment.CenterHorizontally)
        ) {
            Skip(Icons.Rounded.SkipPrevious, stringResource(Res.string.music_previous), colors, music::previous)
            PlayPause(playing, cover, colors) {
                asked = !playing
                music.toggle()
            }
            Skip(Icons.Rounded.SkipNext, stringResource(Res.string.music_next), colors, music::next)
        }
    }
}

private val CoverShape = RoundedCornerShape(16.dp)

@Composable
private fun Cover(cover: ImageBitmap?, colors: RedesignColors, size: Dp = 72.dp, shape: Shape = CoverShape) =
    Crossfade(cover, animationSpec = tween(RedesignMotion.BACK), label = "cover") { image ->
        if (image != null) Image(image, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.size(size).clip(shape))
        else Box(Modifier.size(size).background(colors.track, shape), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = colors.on, modifier = Modifier.size(size * 0.44f))
        }
    }

private val BubbleGap = 6.dp

/** What the light melts into past the bubble, which takes no room for it: a layer that fades cuts what is outside of it. */
private val GlowRoom = 7.dp

/** How long the music may be silent, from one track to the next, before its bubble goes. */
private const val SILENCE_MS = 1200L

/**
 * The cover of what is playing, in a small circle on a disc that beats, its window in small ([MusicDisc]). It comes out of the
 * pill on its left and goes back into it when the music stops, taking its room from the row as it comes, so that the pill
 * makes way. While the app still has to be allowed to see the music ([MusicNow.missing]) it is there all the time, with a
 * music note in place of a cover.
 */
@Composable
fun MusicBubble(now: MusicNow?, size: Dp, colors: RedesignColors, line: Color, modifier: Modifier = Modifier) {
    var track by remember { mutableStateOf<Track?>(null) }
    // What it shows while it goes away: the note, or the last cover
    var asking by remember { mutableStateOf(false) }
    var shown by remember { mutableStateOf(false) }
    val playing = now?.playing == true && now.track != null
    val missing = now?.missing == true
    LaunchedEffect(now) {
        if (missing) asking = true
        else now?.track?.let {
            track = it
            asking = false
        }
    }
    LaunchedEffect(playing, missing) {
        if (!playing && !missing) delay(SILENCE_MS)
        shown = playing || missing
    }
    val out by animateFloatAsState(
        if (shown) 1f else 0f,
        if (rememberReduceMotion()) snap() else tween(if (shown) RedesignMotion.PAGE else RedesignMotion.BACK, easing = if (shown) RedesignMotion.bouncy(colors.material) else RedesignMotion.Back),
        label = "bubble"
    )
    val seen = track
    val tints = rememberCoverTints(seen?.cover)
    if (!asking && seen == null) return
    val about = if (asking || seen == null) stringResource(Res.string.music_controls) else listOfNotNull(seen.title, seen.artist).joinToString(", ")
    // Gone, it is not there for a screen reader either
    val there by remember { derivedStateOf { out > 0f } }
    if (there) Box(
        modifier
            .layout { measurable, constraints ->
                val bubble = measurable.measure(Constraints())
                val gap = BubbleGap.roundToPx()
                val room = GlowRoom.roundToPx()
                val width = bubble.width - room * 2
                // No room for it beside the buttons of a very narrow screen
                if (constraints.maxWidth < width + gap) return@layout layout(0, 0) {}
                layout(((width + gap) * out).roundToInt().coerceIn(0, constraints.maxWidth), bubble.height - room * 2) {
                    bubble.placeWithLayer(((gap + width) * out).roundToInt() - width - room, -room) {
                        scaleX = 0.5f + 0.5f * out
                        scaleY = scaleX
                        alpha = (out * 1.6f).coerceIn(0f, 1f)
                    }
                }
            }
            .padding(GlowRoom)
            .semantics { contentDescription = about }
    ) {
        MusicDisc(now?.playing == true, size, tints, colors, line) { Cover(if (asking) null else seen?.cover, colors, size, CircleShape) }
    }
}

/** Bare on the window, as the buttons beside it, with some more of its light behind: less when nothing plays. */
@Composable
private fun PlayPause(playing: Boolean, cover: List<CoverTint>, colors: RedesignColors, onClick: () -> Unit) {
    // Only the colour the cover has most of: two of them would make a ring
    val light = rememberAuraLights(cover.take(1), colors)[1]
    val glow by animateFloatAsState(if (playing) 1f else 0.45f, tween(RedesignMotion.PAGE), label = "playGlow")
    val label = stringResource(if (playing) Res.string.emom_action_pause else Res.string.music_play)
    Box(
        Modifier
            .drawBehind {
                val middle = Offset(center.x, center.y + 6.dp.toPx())
                val reach = 68.dp.toPx()
                val color = light.value
                val brush = Brush.radialGradient(
                    0f to color.copy(alpha = 0.5f), 0.3f to color.copy(alpha = 0.36f), 0.6f to color.copy(alpha = 0.13f), 0.8f to color.copy(alpha = 0.04f),
                    1f to color.copy(alpha = 0f), center = middle, radius = reach
                )
                scale(1f, 0.9f, middle) { drawCircle(brush, reach, middle, alpha = glow) }
            }
            .redesignButton(CircleShape, onClick = onClick).size(76.dp).semantics { contentDescription = label },
        contentAlignment = Alignment.Center
    ) { PlayPauseIcon(playing, 56.dp, colors.on) }
}

@Composable
private fun Skip(icon: ImageVector, label: String, colors: RedesignColors, onClick: () -> Unit) = Box(
    Modifier.redesignButton(CircleShape, onClick = onClick).size(56.dp).semantics { contentDescription = label }, contentAlignment = Alignment.Center
) { Icon(icon, contentDescription = null, tint = colors.on, modifier = Modifier.size(40.dp)) }

/** Where the track is, moved with a finger when the player lets it. */
@Composable
private fun Position(track: Track, playing: Boolean, colors: RedesignColors, onSeek: (Long) -> Unit) {
    var at by remember { mutableLongStateOf(track.positionNow(playing)) }
    var held by remember { mutableFloatStateOf(-1f) }
    LaunchedEffect(track, playing) {
        at = track.positionNow(playing)
        // Moved by the finger, it stays there until the player says where it is
        held = -1f
        while (playing) {
            delay(250)
            at = track.positionNow(true)
        }
    }
    val shown = if (held >= 0f) (held * track.lengthMs).toLong() else at
    val label = stringResource(Res.string.music_position)
    Column(Modifier.fillMaxWidth()) {
        RedesignSlider(
            shown.toFloat() / track.lengthMs, { held = it }, colors, Modifier.fillMaxWidth().semantics { contentDescription = label }, enabled = track.canSeek,
            onFinished = { if (held >= 0f) onSeek((held * track.lengthMs).toLong()) }, wavy = true, waveMoving = playing
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Moment(shown, colors)
            Moment(track.lengthMs, colors)
        }
    }
}

@Composable
private fun Moment(ms: Long, colors: RedesignColors) = Text(
    DurationDigits.format((ms / 1000).toInt()), style = LocalTextStyle.current.merge(fontFeatureSettings = "tnum"), fontSize = 13.sp, lineHeight = 17.sp,
    fontWeight = FontWeight.SemiBold, color = colors.onVariant, maxLines = 1
)
