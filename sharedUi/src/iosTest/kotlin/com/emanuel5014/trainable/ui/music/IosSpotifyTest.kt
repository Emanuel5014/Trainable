package com.emanuel5014.trainable.ui.music

import com.emanuel5014.trainable.ui.IosSpotify
import com.emanuel5014.trainable.ui.IosSpotifyBridge
import com.emanuel5014.trainable.ui.IosSpotifyListener
import com.emanuel5014.trainable.ui.IosSpotifyRemote
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import platform.Foundation.NSUserDefaults

/** Spotify with a stand-in for its SDK: when the app asks to be linked, connects, and what it shows. */
class IosSpotifyTest {
    private class Remote : IosSpotifyRemote {
        var authorized = 0
        var connectedWith: String? = null
        var listener: IosSpotifyListener? = null
        val asked = mutableListOf<String>()

        override fun authorize(clientId: String, redirectUri: String): Boolean {
            authorized++
            return true
        }

        override fun token(url: String, clientId: String, redirectUri: String) = url.substringAfter("access_token=", "").ifEmpty { null }

        override fun connect(clientId: String, redirectUri: String, token: String, listener: IosSpotifyListener) {
            connectedWith = "$clientId $token"
            this.listener = listener
        }

        override fun disconnect() {
            asked += "disconnect"
            listener = null
        }

        override fun resume() { asked += "resume" }
        override fun pause() { asked += "pause" }
        override fun next() { asked += "next" }
        override fun previous() { asked += "previous" }
        override fun seek(positionMs: Long) { asked += "seek $positionMs" }
    }

    private val remote = Remote()
    private val now get() = IosSpotify.state.value

    private fun forget() {
        IosSpotify.unwatch()
        NSUserDefaults.standardUserDefaults.removeObjectForKey("spotify_access_token")
        IosSpotify.clientId = ""
    }

    @BeforeTest fun start() {
        IosSpotifyBridge.remote = remote
        forget()
        IosSpotify.clientId = "a".repeat(32)
        remote.asked.clear()
    }

    @AfterTest fun end() {
        forget()
        IosSpotifyBridge.remote = null
    }

    private fun play(paused: Boolean = false) = remote.listener!!.player("spotify:track:1", "Song", "Artist", "", 200_000, 5_000, paused, 1f, true)

    @Test fun withoutPermissionItAsksAndTheButtonOpensSpotify() {
        IosSpotify.watch()
        assertTrue(now.missing)
        assertFalse(now.commands)
        assertNull(remote.connectedWith)
        IosSpotify.allow()
        assertEquals(1, remote.authorized)
    }

    @Test fun spotifyComingBackConnectsAndShowsTheTrack() {
        IosSpotify.watch()
        assertTrue(IosSpotify.open("${IosSpotify.REDIRECT}?spotify_version=9#access_token=tok"))
        assertEquals("${"a".repeat(32)} tok", remote.connectedWith)
        play()
        assertTrue(now.playing)
        assertFalse(now.missing)
        assertEquals("Song", now.track?.title)
        assertEquals("Artist", now.track?.artist)
        assertNull(now.track?.album)
        assertEquals(200_000, now.track?.lengthMs)
        IosSpotify.toggle()
        play(paused = true)
        IosSpotify.toggle()
        IosSpotify.next()
        IosSpotify.seek(30_000)
        assertEquals(listOf("pause", "resume", "next", "seek 30000"), remote.asked)
    }

    @Test fun thePermissionIsKeptForTheNextTimeTheWorkoutIsOnScreen() {
        assertTrue(IosSpotify.open("${IosSpotify.REDIRECT}#access_token=tok"))
        assertNull(remote.connectedWith)
        IosSpotify.watch()
        assertEquals("${"a".repeat(32)} tok", remote.connectedWith)
        IosSpotify.unwatch()
        assertEquals("disconnect", remote.asked.last())
    }

    @Test fun whenSpotifyLetsGoItAsksAgain() {
        IosSpotify.open("${IosSpotify.REDIRECT}#access_token=tok")
        IosSpotify.watch()
        play()
        remote.listener!!.disconnected("Connection terminated.")
        assertTrue(now.missing)
        assertNull(now.track)
    }

    @Test fun anotherCodeForgetsThePermissionOfTheOldOne() {
        IosSpotify.open("${IosSpotify.REDIRECT}#access_token=tok")
        IosSpotify.watch()
        remote.connectedWith = null
        IosSpotify.clientId = "b".repeat(32)
        assertNull(remote.connectedWith)
        assertTrue(now.missing)
    }

    @Test fun otherLinksAreNotSpotifys() {
        assertFalse(IosSpotify.open("trainable://workout?plan=1"))
        assertFalse(IosSpotify.open("file:///routine.trainableplan"))
    }
}
