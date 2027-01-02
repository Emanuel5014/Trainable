import Foundation
import UIKit
import Shared
import SpotifyiOS

/// Spotify's App Remote SDK (Objective-C, so Swift's to call) for the music panel: Kotlin decides when to connect and
/// what to show (IosSpotify.kt). The SDK talks to the Spotify app on the phone; this app plays nothing itself.
/// Everything here runs on the main thread, as the SDK asks.
final class SpotifyRemoteService: NSObject, IosSpotifyRemote, SPTAppRemoteDelegate, SPTAppRemotePlayerStateDelegate {
    private var remote: SPTAppRemote?
    /// The Client ID and redirect `remote` was made for: neither can be changed on it afterwards.
    private var madeFor = ""
    private var listener: IosSpotifyListener?
    /// The track whose cover was last asked for, which is not asked again at every change of the player.
    private var coverUri: String?

    private func remote(_ clientId: String, _ redirectUri: String) -> SPTAppRemote? {
        let wanted = clientId + "|" + redirectUri
        if let remote, madeFor == wanted { return remote }
        guard !clientId.isEmpty, let url = URL(string: redirectUri) else { return nil }
        remote?.disconnect()
        let made = SPTAppRemote(configuration: SPTConfiguration(clientID: clientId, redirectURL: url), logLevel: .none)
        made.delegate = self
        remote = made
        madeFor = wanted
        return made
    }

    func authorize(clientId: String, redirectUri: String) -> Bool {
        guard let spotify = URL(string: "spotify:"), UIApplication.shared.canOpenURL(spotify),
              let remote = remote(clientId, redirectUri) else { return false }
        // An empty URI goes on with what the user was last listening to
        remote.authorizeAndPlayURI("", completionHandler: nil)
        return true
    }

    func token(url: String, clientId: String, redirectUri: String) -> String? {
        guard let link = URL(string: url), let remote = remote(clientId, redirectUri) else { return nil }
        return remote.authorizationParameters(from: link)?[SPTAppRemoteAccessTokenKey]
    }

    func connect(clientId: String, redirectUri: String, token: String, listener: IosSpotifyListener) {
        guard let remote = remote(clientId, redirectUri) else {
            listener.disconnected(error: nil)
            return
        }
        self.listener = listener
        if remote.isConnected {
            follow(remote)
            return
        }
        remote.connectionParameters.accessToken = token
        remote.connect()
    }

    func disconnect() {
        listener = nil
        coverUri = nil
        remote?.disconnect()
    }

    func resume() { remote?.playerAPI?.resume(nil) }
    func pause() { remote?.playerAPI?.pause(nil) }
    func next() { remote?.playerAPI?.skip(toNext: nil) }
    func previous() { remote?.playerAPI?.skip(toPrevious: nil) }
    func seek(positionMs: Int64) { remote?.playerAPI?.seek(toPosition: Int(positionMs), callback: nil) }

    private func follow(_ remote: SPTAppRemote) {
        remote.playerAPI?.delegate = self
        remote.playerAPI?.subscribe(toPlayerState: nil)
        remote.playerAPI?.getPlayerState { [weak self] result, _ in
            if let state = result as? SPTAppRemotePlayerState { self?.tell(state) }
        }
    }

    private func tell(_ state: SPTAppRemotePlayerState) {
        guard let listener else { return }
        let track = state.track
        let uri = track.uri
        listener.player(
            uri: uri, title: track.name, artist: track.artist.name, album: track.album.name, lengthMs: Int64(track.duration),
            positionMs: Int64(state.playbackPosition), paused: state.isPaused, speed: state.playbackSpeed,
            canSeek: state.playbackRestrictions.canSeek
        )
        guard uri != coverUri else { return }
        coverUri = uri
        remote?.imageAPI?.fetchImage(forItem: track, with: CGSize(width: 256, height: 256)) { [weak self] image, _ in
            self?.listener?.cover(uri: uri, image: (image as? UIImage)?.pngData())
        }
    }

    // MARK: SPTAppRemoteDelegate

    func appRemoteDidEstablishConnection(_ appRemote: SPTAppRemote) {
        // Let go of while it was still coming up, or made for a code the user has since changed
        guard appRemote === remote, let listener else {
            appRemote.disconnect()
            return
        }
        listener.connected()
        follow(appRemote)
    }

    func appRemote(_ appRemote: SPTAppRemote, didFailConnectionAttemptWithError error: Error?) {
        if appRemote === remote { listener?.disconnected(error: error?.localizedDescription) }
    }

    func appRemote(_ appRemote: SPTAppRemote, didDisconnectWithError error: Error?) {
        coverUri = nil
        if appRemote === remote { listener?.disconnected(error: error?.localizedDescription) }
    }

    // MARK: SPTAppRemotePlayerStateDelegate

    func playerStateDidChange(_ playerState: SPTAppRemotePlayerState) {
        tell(playerState)
    }
}
