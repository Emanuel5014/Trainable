package com.emanuel5014.trainable.ui

import androidx.compose.ui.graphics.ImageBitmap
import com.emanuel5014.trainable.ui.music.MusicControls
import com.emanuel5014.trainable.ui.music.MusicNow
import com.emanuel5014.trainable.ui.music.MusicReach
import com.emanuel5014.trainable.ui.music.SpotifySetup
import com.emanuel5014.trainable.ui.music.Track
import com.emanuel5014.trainable.ui.screens.physicalcheck.decodePhotoBitmap
import com.emanuel5014.trainable.data.repository.toByteArray
import kotlin.math.roundToLong
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import platform.CoreGraphics.CGSizeMake
import platform.Foundation.NSBundle
import platform.Foundation.NSURL
import platform.MediaPlayer.MPMediaItem
import platform.MediaPlayer.MPMediaLibrary
import platform.MediaPlayer.MPMediaLibraryAuthorizationStatusAuthorized
import platform.MediaPlayer.MPMediaLibraryAuthorizationStatusNotDetermined
import platform.MediaPlayer.MPMusicPlaybackState
import platform.MediaPlayer.MPMusicPlayerController
import platform.UIKit.UIApplication
import platform.UIKit.UIApplicationOpenSettingsURLString
import platform.UIKit.UIImagePNGRepresentation
import platform.UIKit.UIPasteboard

/**
 * The music the workout commands on iOS: Spotify once the user has given the app a code of theirs ([SpotifySetup]),
 * Apple's Music app otherwise.
 */
@OptIn(ExperimentalCoroutinesApi::class)
object IosMusicControls : MusicControls {
    private val scope = MainScope()

    /** Null until the settings are read: nothing is asked of either player before. */
    private val code = IosAppGraph.preferences.spotifyClientId
        .onEach { IosSpotify.clientId = it }
        .stateIn(scope, SharingStarted.Eagerly, null)

    private val player: MusicControls get() = if (code.value.isNullOrEmpty()) AppleMusicControls else IosSpotify

    override val reach get() = player.reach

    override val now: Flow<MusicNow> = code.flatMapLatest {
        when {
            it == null -> emptyFlow()
            it.isEmpty() -> AppleMusicControls.now
            else -> IosSpotify.now
        }
    }

    override fun toggle() = player.toggle()
    override fun next() = player.next()
    override fun previous() = player.previous()
    override fun seek(positionMs: Long) = player.seek(positionMs)
    override fun allow() = player.allow()

    /** True when [url] is Spotify coming back with its permission. */
    fun open(url: String): Boolean = IosSpotify.open(url)

    override val spotify = object : SpotifySetup {
        override val clientId get() = IosAppGraph.preferences.spotifyClientId
        override val redirectUri get() = IosSpotify.REDIRECT
        override val bundleId get() = NSBundle.mainBundle.bundleIdentifier.orEmpty()

        override fun setClientId(id: String) {
            scope.launch { IosAppGraph.preferences.setSpotifyClientId(id) }
        }

        override fun copy(text: String) {
            UIPasteboard.generalPasteboard.string = text
        }
    }
}

/** Apple's Music app: the only one iOS lets another app command, or even see, without a kit of the player's own. */
@OptIn(ExperimentalForeignApi::class)
private object AppleMusicControls : MusicControls {
    private val player get() = MPMusicPlayerController.systemMusicPlayer
    private val allowed get() = MPMediaLibrary.authorizationStatus() == MPMediaLibraryAuthorizationStatusAuthorized

    /** The cover of the last track, which is not drawn again at every look. */
    private var cover: Pair<ULong, ImageBitmap?>? = null

    override val reach get() = MusicReach.AppleMusic

    override val now: Flow<MusicNow> = flow {
        var last: MusicNow? = null
        while (true) {
            val read = read()
            // Where it is goes on by itself: told again only when the player is elsewhere
            if (last == null || !read.follows(last)) {
                last = read
                emit(read)
            }
            delay(500)
        }
    }.flowOn(Dispatchers.Main)

    private fun MusicNow.follows(before: MusicNow): Boolean {
        val a = track
        val b = before.track
        if (playing != before.playing || missing != before.missing || (a == null) != (b == null)) return false
        if (a == null || b == null) return true
        return a.title == b.title && a.artist == b.artist && a.album == b.album && a.lengthMs == b.lengthMs && a.cover === b.cover &&
            kotlin.math.abs(a.positionMs - b.positionNow(playing)) < 1500
    }

    private fun read(): MusicNow {
        if (!allowed) return MusicNow(missing = true, commands = false)
        val playing = player.playbackState == MPMusicPlaybackState.MPMusicPlaybackStatePlaying
        val item = player.nowPlayingItem ?: return MusicNow(playing)
        return MusicNow(
            playing,
            Track(
                title = item.title ?: return MusicNow(playing), artist = item.artist, album = item.albumTitle, cover = coverOf(item),
                lengthMs = (item.playbackDuration * 1000).roundToLong(),
                positionMs = player.currentPlaybackTime.takeIf { it.isFinite() }?.let { (it * 1000).roundToLong() } ?: 0L, canSeek = true
            )
        )
    }

    private fun coverOf(item: MPMediaItem): ImageBitmap? {
        cover?.takeIf { it.first == item.persistentID && it.second != null }?.let { return it.second }
        val image = item.artwork?.imageWithSize(CGSizeMake(256.0, 256.0))?.let { UIImagePNGRepresentation(it) }?.toByteArray()?.let(::decodePhotoBitmap)
        cover = item.persistentID to image
        return image
    }

    override fun toggle() = if (player.playbackState == MPMusicPlaybackState.MPMusicPlaybackStatePlaying) player.pause() else player.play()
    override fun next() = player.skipToNextItem()
    override fun previous() = player.skipToPreviousItem()
    override fun seek(positionMs: Long) = player.setCurrentPlaybackTime(positionMs / 1000.0)

    override fun allow() {
        if (MPMediaLibrary.authorizationStatus() == MPMediaLibraryAuthorizationStatusNotDetermined) MPMediaLibrary.requestAuthorization { }
        else NSURL.URLWithString(UIApplicationOpenSettingsURLString)?.let { UIApplication.sharedApplication.openURL(it, emptyMap<Any?, Any>(), null) }
    }
}
