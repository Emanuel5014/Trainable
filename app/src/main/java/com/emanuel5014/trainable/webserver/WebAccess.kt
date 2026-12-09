package com.emanuel5014.trainable.webserver

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64

/**
 * A browser paired with the web dashboard. Only the SHA-256 of its token is kept, so the list on the phone cannot be
 * used to get in.
 */
@Serializable
data class WebBrowser(
    val id: String,
    val tokenHash: String,
    val name: String,
    val canEdit: Boolean,
    /** Body check photos and measurements; off until the owner turns it on from the phone. */
    val canSeeBody: Boolean = false,
    /** "Remember this browser": 30 days from the last use, else [WebAccess.SESSION_MS]. */
    val remembered: Boolean,
    val createdAt: Long,
    val lastSeenAt: Long,
    val expiresAt: Long
)

/** The code the phone shows; a new one after [expiresAt] and after every use. */
data class WebPin(val code: String, val expiresAt: Long)

sealed interface PairResult {
    data class Paired(val token: String, val browser: WebBrowser) : PairResult
    data class WrongPin(val attemptsLeft: Int) : PairResult
    data class Locked(val until: Long) : PairResult
    /** The server is off, so there is no code to match. */
    data object NoPin : PairResult
}

/** Where paired browsers are kept between runs. */
interface WebBrowserStore {
    fun load(): List<WebBrowser>
    fun save(browsers: List<WebBrowser>)
}

/**
 * Who may use the web dashboard: the rotating pairing code, the paired browsers and the limit on wrong codes.
 * Pure Kotlin (clock and randomness passed in) so it is tested on the JVM.
 */
class WebAccess(
    private val store: WebBrowserStore,
    private val clock: () -> Long = System::currentTimeMillis,
    private val random: SecureRandom = SecureRandom()
) {
    private val lock = Any()
    private val _browsers = MutableStateFlow(store.load().filter { it.expiresAt > clock() })
    val browsers: StateFlow<List<WebBrowser>> = _browsers.asStateFlow()

    private val _pin = MutableStateFlow<WebPin?>(null)
    /** Null while the server is off. Read [currentPin] to have it renewed when it expires. */
    val pin: StateFlow<WebPin?> = _pin.asStateFlow()

    /** Last time each browser's use was saved, so a busy page does not write on every request. */
    private val savedSeen = HashMap<String, Long>()
    private val failures = ArrayDeque<Long>()
    private var lockedUntil = 0L

    /** Called when the server starts: from now on there is a code to pair with. */
    fun open() = synchronized(lock) { _pin.value = newPin() }

    /** Called when the server stops: no code, nobody can pair. Paired browsers stay. */
    fun close() = synchronized(lock) { _pin.value = null }

    /** The code to show now, renewed if it has expired; null while the server is off. */
    fun currentPin(): WebPin? = synchronized(lock) {
        val pin = _pin.value ?: return null
        if (pin.expiresAt <= clock()) newPin().also { _pin.value = it } else pin
    }

    fun pair(code: String, canEdit: Boolean, remember: Boolean, userAgent: String?): PairResult = synchronized(lock) {
        val now = clock()
        if (now < lockedUntil) return PairResult.Locked(lockedUntil)
        val pin = currentPin() ?: return PairResult.NoPin
        while (failures.isNotEmpty() && failures.first() <= now - FAILURE_WINDOW_MS) failures.removeFirst()
        if (!MessageDigest.isEqual(code.trim().toByteArray(), pin.code.toByteArray())) {
            failures.addLast(now)
            if (failures.size >= MAX_FAILURES) {
                failures.clear()
                lockedUntil = now + LOCK_MS
                _pin.value = newPin()
                return PairResult.Locked(lockedUntil)
            }
            return PairResult.WrongPin(MAX_FAILURES - failures.size)
        }
        failures.clear()
        _pin.value = newPin()
        val token = randomToken()
        val browser = WebBrowser(
            id = randomId(),
            tokenHash = hash(token),
            name = browserName(userAgent),
            canEdit = canEdit,
            remembered = remember,
            createdAt = now,
            lastSeenAt = now,
            expiresAt = now + if (remember) REMEMBER_MS else SESSION_MS
        )
        update(_browsers.value.filter { it.expiresAt > now } + browser)
        savedSeen[browser.id] = now
        PairResult.Paired(token, browser)
    }

    /** The browser holding [token], with its use recorded; null when unknown, revoked or expired. */
    fun authenticate(token: String?): WebBrowser? = synchronized(lock) {
        if (token.isNullOrBlank()) return null
        val now = clock()
        val tokenHash = hash(token)
        val found = _browsers.value.firstOrNull { MessageDigest.isEqual(it.tokenHash.toByteArray(), tokenHash.toByteArray()) }
            ?: return null
        if (found.expiresAt <= now) {
            update(_browsers.value.filter { it.id != found.id })
            return null
        }
        val seen = found.copy(lastSeenAt = now, expiresAt = now + if (found.remembered) REMEMBER_MS else SESSION_MS)
        val list = _browsers.value.map { if (it.id == found.id) seen else it }
        if (now - (savedSeen[found.id] ?: 0L) >= SEEN_SAVE_EVERY_MS) {
            savedSeen[found.id] = now
            update(list)
        } else {
            _browsers.value = list
        }
        seen
    }

    fun revoke(id: String) = synchronized(lock) { update(_browsers.value.filter { it.id != id }) }

    fun revokeAll() = synchronized(lock) { update(emptyList()) }

    fun setPermissions(id: String, canEdit: Boolean, canSeeBody: Boolean) = synchronized(lock) {
        update(_browsers.value.map { if (it.id == id) it.copy(canEdit = canEdit, canSeeBody = canSeeBody) else it })
    }

    private fun update(list: List<WebBrowser>) {
        _browsers.value = list
        store.save(list)
    }

    private fun newPin(): WebPin {
        var code: String
        do {
            code = random.nextInt(1_000_000).toString().padStart(6, '0')
        } while (code == _pin.value?.code)
        return WebPin(code, clock() + PIN_LIFETIME_MS)
    }

    private fun randomToken(): String = ByteArray(32).also(random::nextBytes).let { Base64.getUrlEncoder().withoutPadding().encodeToString(it) }

    private fun randomId(): String = ByteArray(9).also(random::nextBytes).let { Base64.getUrlEncoder().withoutPadding().encodeToString(it) }

    companion object {
        const val PIN_LIFETIME_MS = 2 * 60_000L
        const val MAX_FAILURES = 5
        const val FAILURE_WINDOW_MS = 60_000L
        const val LOCK_MS = 5 * 60_000L
        const val REMEMBER_MS = 30L * 24 * 60 * 60_000L
        const val SESSION_MS = 12L * 60 * 60_000L
        const val SEEN_SAVE_EVERY_MS = 60_000L

        fun hash(token: String): String =
            MessageDigest.getInstance("SHA-256").digest(token.toByteArray()).joinToString("") { "%02x".format(it) }

        /** "Chrome · macOS" from a User-Agent; "Browser" when nothing is recognised. */
        fun browserName(userAgent: String?): String {
            val ua = userAgent.orEmpty()
            val browser = when {
                "Edg/" in ua -> "Edge"
                "OPR/" in ua -> "Opera"
                "Firefox/" in ua -> "Firefox"
                "SamsungBrowser/" in ua -> "Samsung Internet"
                "Chrome/" in ua || "CriOS/" in ua -> "Chrome"
                "Safari/" in ua -> "Safari"
                else -> null
            }
            val system = when {
                "iPad" in ua -> "iPad"
                "iPhone" in ua -> "iPhone"
                "Android" in ua -> "Android"
                "Mac OS X" in ua || "Macintosh" in ua -> "macOS"
                "Windows" in ua -> "Windows"
                "CrOS" in ua -> "ChromeOS"
                "Linux" in ua -> "Linux"
                else -> null
            }
            return listOfNotNull(browser, system).joinToString(" · ").ifEmpty { "Browser" }
        }
    }
}
