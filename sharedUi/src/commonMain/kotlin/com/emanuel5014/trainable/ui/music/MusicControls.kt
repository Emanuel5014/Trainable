package com.emanuel5014.trainable.ui.music

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.ImageBitmap
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.heart_allow
import com.emanuel5014.trainable.sharedui.resources.music_access_spotify
import com.emanuel5014.trainable.sharedui.resources.music_controls_desc_spotify
import com.emanuel5014.trainable.sharedui.resources.music_spotify_open
import com.emanuel5014.trainable.sharedui.resources.music_access_android
import com.emanuel5014.trainable.sharedui.resources.music_access_ios
import com.emanuel5014.trainable.sharedui.resources.music_controls_desc
import com.emanuel5014.trainable.sharedui.resources.music_controls_desc_ios
import kotlin.time.TimeMark
import kotlin.time.TimeSource
import kotlinx.coroutines.flow.Flow
import org.jetbrains.compose.resources.StringResource

/** What is playing on the phone, and what can be asked of it. */
@Immutable
data class Track(
    val title: String,
    val artist: String?,
    val album: String?,
    val cover: ImageBitmap?,
    /** 0 when the player does not say. */
    val lengthMs: Long,
    /** Where it was at [read]; it goes on from there while the music plays, at its [speed]. */
    val positionMs: Long,
    val canSeek: Boolean,
    val speed: Float = 1f,
    val read: TimeMark = TimeSource.Monotonic.markNow()
) {
    fun positionNow(playing: Boolean): Long {
        val at = if (playing) positionMs + (read.elapsedNow().inWholeMilliseconds * speed).toLong() else positionMs
        return if (lengthMs > 0) at.coerceIn(0L, lengthMs) else at.coerceAtLeast(0L)
    }
}

@Immutable
data class MusicNow(
    val playing: Boolean = false,
    /** Null when nothing is playing, or when the app may not know what. */
    val track: Track? = null,
    /** The user still has to allow something, see [MusicReach.missing]. */
    val missing: Boolean = false,
    /** Whether play, next and previous do something as things are. */
    val commands: Boolean = true
)

/** How far the system lets this app go: what the settings say about it, and what is asked of the user. */
enum class MusicReach(
    internal val description: StringResource,
    internal val missing: StringResource,
    /** The button that takes the user to what is missing. */
    internal val allow: StringResource = Res.string.heart_allow
) {
    /** Android: any player. */
    AnyPlayer(Res.string.music_controls_desc, Res.string.music_access_android),

    /** iOS: Apple's own app alone. */
    AppleMusic(Res.string.music_controls_desc_ios, Res.string.music_access_ios),

    /** iOS, with the user's own code from Spotify ([SpotifySetup]): Spotify, through its own app. */
    Spotify(Res.string.music_controls_desc_spotify, Res.string.music_access_spotify, Res.string.music_spotify_open)
}

/**
 * iOS: Spotify answers an app only through a code it gives out itself, and to five people a code at most. So each user
 * registers the app with Spotify for themselves and gives it the code they get.
 */
interface SpotifySetup {
    /** The user's Client ID, empty when there is none: Apple's Music app is then the one commanded. */
    val clientId: Flow<String>

    fun setClientId(id: String)

    /** What Spotify's form asks for, as this very install needs it. */
    val redirectUri: String
    val bundleId: String

    fun copy(text: String)
}

/** The music of the phone, whatever app plays it, as far as the system lets this one command it. */
interface MusicControls {
    /** Followed only while it is collected, by one at a time. */
    val now: Flow<MusicNow>

    val reach: MusicReach

    fun toggle()
    fun next()
    fun previous()
    fun seek(positionMs: Long)

    /** Takes the user to what [MusicNow.missing] asks for. */
    fun allow()

    /** Null where Spotify needs no code of the user's, or cannot be commanded at all. */
    val spotify: SpotifySetup? get() = null
}

/** Null where there is none: the clock of the workout then opens nothing. */
val LocalMusicControls = staticCompositionLocalOf<MusicControls?> { null }
