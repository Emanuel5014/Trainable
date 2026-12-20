package com.emanuel5014.trainable.music

import android.app.NotificationManager
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.media.AudioManager
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import android.view.KeyEvent
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.emanuel5014.trainable.ui.music.MusicControls
import com.emanuel5014.trainable.ui.music.MusicNow
import com.emanuel5014.trainable.ui.music.MusicReach
import com.emanuel5014.trainable.ui.music.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch

/**
 * The player in use, whatever app it is. Its buttons work for everybody, as those of a headset do; what is playing is told
 * only once the user allows it in the system's settings ([MusicListenerService]).
 */
class AndroidMusicControls(context: Context) : MusicControls {
    private val context = context.applicationContext
    private val sessions = context.getSystemService(MediaSessionManager::class.java)
    private val audio = context.getSystemService(AudioManager::class.java)
    private val notifications = context.getSystemService(NotificationManager::class.java)
    private val listener = ComponentName(context, MusicListenerService::class.java)

    /** The player [now] is about, while it is followed. */
    private var player: MediaController? = null

    /** The last cover and what it is of. Every look at a player makes a new copy of it, which would be taken for another picture. */
    private var cover: Pair<String, Bitmap>? = null

    /** The same, as Compose draws it. */
    private var drawn: Pair<Bitmap, ImageBitmap>? = null

    private fun coverOf(about: MediaMetadata, title: String): Bitmap? {
        val track = listOf(title, about.text(MediaMetadata.METADATA_KEY_ARTIST), about.text(MediaMetadata.METADATA_KEY_ALBUM)).joinToString("\n")
        val last = cover?.takeIf { it.first == track }?.second
        val new = about.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART) ?: about.getBitmap(MediaMetadata.METADATA_KEY_ART)
            ?: about.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
        if (new == null || last?.sameAs(new) == true) return last
        cover = track to new
        return new
    }

    override val reach get() = MusicReach.AnyPlayer

    private val allowed get() = notifications.isNotificationListenerAccessGranted(listener)

    override val now: Flow<MusicNow> = callbackFlow {
        val main = Handler(Looper.getMainLooper())
        var following = false

        fun tell() {
            trySend(if (following) player.read() else MusicNow(playing = audio.isMusicActive, missing = true))
        }

        val changes = object : MediaController.Callback() {
            override fun onPlaybackStateChanged(state: PlaybackState?) = tell()
            override fun onMetadataChanged(metadata: MediaMetadata?) = tell()
        }

        fun follow(all: List<MediaController>) {
            // The most recent comes first; one that plays goes before one left paused
            val next = all.firstOrNull { it.playbackState?.state.isPlaying } ?: all.firstOrNull()
            // The same one says by itself what changes in it
            if (next?.sessionToken == player?.sessionToken) return
            player?.unregisterCallback(changes)
            player = next
            next?.registerCallback(changes, main)
            tell()
        }

        val switches = MediaSessionManager.OnActiveSessionsChangedListener { follow(it.orEmpty()) }

        fun start() = try {
            sessions.addOnActiveSessionsChangedListener(switches, listener, main)
            following = true
            follow(sessions.getActiveSessions(listener))
        } catch (_: SecurityException) {
            following = false
        }

        fun stop() {
            sessions.removeOnActiveSessionsChangedListener(switches)
            player?.unregisterCallback(changes)
            player = null
            following = false
        }

        if (allowed) start()
        tell()
        launch {
            // The permission is given in the system's settings and says nothing; without it nor does the music
            while (true) {
                delay(1000)
                if (allowed != following) {
                    if (following) stop() else start()
                    tell()
                }
                if (following) {
                    // Another player has started while the one followed is paused
                    if (player?.playbackState?.state.isPlaying != true) runCatching { follow(sessions.getActiveSessions(listener)) }
                } else tell()
            }
        }
        awaitClose { stop() }
    }.flowOn(Dispatchers.Main.immediate)

    private fun MediaController?.read(): MusicNow {
        val state = this?.playbackState
        val about = this?.metadata
        val title = about?.text(MediaMetadata.METADATA_KEY_TITLE) ?: about?.text(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
        val playing = state?.state.isPlaying
        if (about == null || title == null) return MusicNow(playing = playing || (this == null && audio.isMusicActive))
        val image = coverOf(about, title).let { bitmap ->
            if (bitmap !== drawn?.first) drawn = bitmap?.let { it to it.asImageBitmap() }
            drawn?.second
        }
        // The player says where it was when it last changed, not where it is
        val late = if (playing && state != null && state.lastPositionUpdateTime > 0) SystemClock.elapsedRealtime() - state.lastPositionUpdateTime else 0L
        return MusicNow(
            playing = playing,
            track = Track(
                title = title,
                artist = about.text(MediaMetadata.METADATA_KEY_ARTIST) ?: about.text(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
                    ?: about.text(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE),
                album = about.text(MediaMetadata.METADATA_KEY_ALBUM),
                cover = image,
                lengthMs = about.getLong(MediaMetadata.METADATA_KEY_DURATION).coerceAtLeast(0L),
                positionMs = ((state?.position ?: 0L) + (late * (state?.playbackSpeed ?: 1f)).toLong()).coerceAtLeast(0L),
                canSeek = ((state?.actions ?: 0L) and PlaybackState.ACTION_SEEK_TO) != 0L,
                speed = state?.playbackSpeed?.takeIf { it > 0f } ?: 1f
            )
        )
    }

    private fun MediaMetadata.text(key: String): String? = getText(key)?.toString()?.takeIf { it.isNotBlank() }

    /** From one track to the next it has not stopped. */
    private val Int?.isPlaying get() = when (this) {
        PlaybackState.STATE_PLAYING, PlaybackState.STATE_BUFFERING, PlaybackState.STATE_SKIPPING_TO_NEXT, PlaybackState.STATE_SKIPPING_TO_PREVIOUS,
        PlaybackState.STATE_SKIPPING_TO_QUEUE_ITEM -> true
        else -> false
    }

    override fun toggle() {
        val player = player ?: return press(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
        if (player.playbackState?.state.isPlaying) player.transportControls.pause() else player.transportControls.play()
    }

    override fun next() = player?.transportControls?.skipToNext() ?: press(KeyEvent.KEYCODE_MEDIA_NEXT)

    override fun previous() = player?.transportControls?.skipToPrevious() ?: press(KeyEvent.KEYCODE_MEDIA_PREVIOUS)

    override fun seek(positionMs: Long) {
        player?.transportControls?.seekTo(positionMs)
    }

    /** The button of a headset: it goes to whoever played last. */
    private fun press(key: Int) {
        audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, key))
        audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, key))
    }

    override fun allow() {
        // Straight to this app's page where there is one, otherwise the list of them all
        val page = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS)
            .putExtra(Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME, listener.flattenToString()) else null
        for (intent in listOfNotNull(page, Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))) try {
            return context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: ActivityNotFoundException) {
        }
    }
}
