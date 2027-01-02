package com.emanuel5014.trainable.ui

import androidx.compose.ui.graphics.ImageBitmap
import com.emanuel5014.trainable.data.repository.toByteArray
import com.emanuel5014.trainable.ui.music.MusicControls
import com.emanuel5014.trainable.ui.music.MusicNow
import com.emanuel5014.trainable.ui.music.MusicReach
import com.emanuel5014.trainable.ui.music.Track
import com.emanuel5014.trainable.ui.screens.physicalcheck.decodePhotoBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import platform.Foundation.NSData
import platform.Foundation.NSUserDefaults

/**
 * Spotify's own SDK, which is Swift's to call (iosApp/SpotifyRemoteService.swift, installed in [IosSpotifyBridge] at
 * launch). It talks to the Spotify app on the phone: nothing is played by this app.
 */
interface IosSpotifyRemote {
    /**
     * Opens Spotify, which asks the user once and comes back with a link for [token]. Spotify also starts playing where
     * it was left: it gives no way to be reached without. False when the Spotify app is not on the phone.
     */
    fun authorize(clientId: String, redirectUri: String): Boolean

    /** The access token in the link Spotify came back with; null when it brought a refusal. */
    fun token(url: String, clientId: String, redirectUri: String): String?

    /** Answers on [listener], on the main thread, until [disconnect]. */
    fun connect(clientId: String, redirectUri: String, token: String, listener: IosSpotifyListener)
    fun disconnect()

    fun resume()
    fun pause()
    fun next()
    fun previous()
    fun seek(positionMs: Long)
}

interface IosSpotifyListener {
    fun connected()

    /** The connection did not come up, or went: Spotify closes it soon after the music is paused. */
    fun disconnected(error: String?)

    fun player(
        uri: String, title: String, artist: String?, album: String?, lengthMs: Long, positionMs: Long, paused: Boolean, speed: Float, canSeek: Boolean
    )

    /** The cover of the track with this [uri], as PNG or JPEG. */
    fun cover(uri: String, image: NSData?)
}

object IosSpotifyBridge {
    var remote: IosSpotifyRemote? = null
}

/**
 * Spotify, commanded with the user's own Client ID ([clientId], set by [IosMusicControls]). It is connected only while
 * [now] is followed, as Spotify asks: an app in the background must let go of it.
 */
internal object IosSpotify : MusicControls, IosSpotifyListener {
    /** Where Spotify comes back to: the user copies it into Spotify's form, and it must be the same to the letter. */
    const val REDIRECT = "trainable://spotify-login"
    private const val TOKEN = "spotify_access_token"

    /** Still to be allowed, or let go by Spotify: the user's tap is what brings it back. */
    private val asking = MusicNow(missing = true, commands = false)

    var clientId = ""
        set(value) {
            if (field == value) return
            // Another code is another app for Spotify: what it allowed the old one is of no use
            if (field.isNotEmpty()) token = null
            field = value
            remote?.disconnect()
            state.value = asking
            if (watching) connect()
        }

    private val remote get() = IosSpotifyBridge.remote
    private val defaults get() = NSUserDefaults.standardUserDefaults

    /** Good for an hour; kept so that an app opened again within it does not send the user back to Spotify. */
    private var token: String?
        get() = defaults.stringForKey(TOKEN)
        set(value) = if (value == null) defaults.removeObjectForKey(TOKEN) else defaults.setObject(value, TOKEN)

    internal val state = MutableStateFlow(asking)
    private var watching = false
    private var uri: String? = null
    private var cover: Pair<String, ImageBitmap?>? = null

    override val reach get() = MusicReach.Spotify

    override val now: Flow<MusicNow> = flow {
        watch()
        try {
            emitAll(state)
        } finally {
            unwatch()
        }
    }.flowOn(Dispatchers.Main)

    internal fun watch() {
        watching = true
        connect()
    }

    internal fun unwatch() {
        watching = false
        remote?.disconnect()
    }

    private fun connect() {
        val remote = remote
        val token = token
        if (remote == null || token == null || clientId.isEmpty()) state.value = asking
        else remote.connect(clientId, REDIRECT, token, this)
    }

    /** True when [url] is Spotify coming back from [allow], so that nothing else takes it for its own. */
    fun open(url: String): Boolean {
        if (!url.startsWith(REDIRECT, ignoreCase = true)) return false
        remote?.token(url, clientId, REDIRECT)?.let {
            token = it
            if (watching) connect()
        }
        return true
    }

    override fun connected() = Unit

    override fun disconnected(error: String?) {
        uri = null
        if (watching) state.value = asking
    }

    override fun player(
        uri: String, title: String, artist: String?, album: String?, lengthMs: Long, positionMs: Long, paused: Boolean, speed: Float, canSeek: Boolean
    ) {
        this.uri = uri
        state.value = MusicNow(
            playing = !paused,
            track = Track(
                title = title, artist = artist?.ifBlank { null }, album = album?.ifBlank { null }, cover = cover?.takeIf { it.first == uri }?.second,
                lengthMs = lengthMs, positionMs = positionMs, canSeek = canSeek, speed = if (speed > 0f) speed else 1f
            )
        )
    }

    override fun cover(uri: String, image: NSData?) {
        val bitmap = image?.toByteArray()?.let(::decodePhotoBitmap)
        cover = uri to bitmap
        val now = state.value
        if (uri == this.uri && now.track != null) state.value = now.copy(track = now.track.copy(cover = bitmap))
    }

    override fun toggle() {
        if (state.value.playing) remote?.pause() else remote?.resume()
    }

    override fun next() {
        remote?.next()
    }

    override fun previous() {
        remote?.previous()
    }

    override fun seek(positionMs: Long) {
        remote?.seek(positionMs)
    }

    override fun allow() {
        remote?.authorize(clientId, REDIRECT)
    }
}
