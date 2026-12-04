package com.emanuel5014.trainable.webserver

/**
 * Checks on every request that do not depend on Ktor, so they are tested on their own.
 */
object WebRules {
    const val COOKIE = "trainable_session"
    /** Header every write must carry: a page on another site cannot add it without a preflight we never allow. */
    const val CSRF_HEADER = "X-Trainable"

    private val IPV4 = Regex("""^(25[0-5]|2[0-4]\d|1\d\d|[1-9]?\d)(\.(25[0-5]|2[0-4]\d|1\d\d|[1-9]?\d)){3}$""")
    private val IPV6 = Regex("""^\[[0-9a-fA-F:.]+]$""")

    /**
     * The Host the browser used must be an IP address or localhost. A site that points its own name at the phone
     * (DNS rebinding) sends that name, and is refused.
     */
    fun isAllowedHost(host: String?): Boolean {
        if (host.isNullOrBlank()) return false
        val name = when {
            host.startsWith("[") -> host.substringBefore("]") + "]"
            else -> host.substringBefore(":")
        }
        val port = host.removePrefix(name).removePrefix(":")
        if (port.isNotEmpty() && port.toIntOrNull() == null) return false
        return name.equals("localhost", ignoreCase = true) || IPV4.matches(name) || IPV6.matches(name)
    }

    /** A write comes from our own page: same origin as the Host it was sent to, and our header. */
    fun isOwnWrite(origin: String?, host: String?, csrfHeader: String?): Boolean =
        csrfHeader == "1" && host != null && origin != null && origin.equals("http://$host", ignoreCase = true)

    fun isWrite(method: String): Boolean = method.uppercase() !in setOf("GET", "HEAD", "OPTIONS")

    /** Paths of the API that answer without a paired browser. */
    fun isPublicApi(path: String): Boolean = path in setOf("/api/v2/pair", "/api/v2/session", "/api/v2/theme")

    /**
     * The asset file for a page path, or null when the path is a route of the single page (served index.html).
     * Returns [INVALID] for paths that try to leave the web folder.
     */
    fun assetFor(path: String): String? {
        val clean = path.trimStart('/')
        if (clean.isEmpty()) return null
        val parts = clean.split('/')
        if (parts.any { it == ".." || it == "." || it.isEmpty() || '\\' in it }) return INVALID
        return if ('.' in parts.last()) clean else null
    }

    const val INVALID = "\u0000"

    /**
     * The bytes a `Range: bytes=a-b` header asks of a file of [size] (Safari asks videos in parts), or null when there
     * is no such header or it cannot be served (the whole file goes then).
     */
    fun range(header: String?, size: Int): IntRange? {
        val m = header?.let { Regex("""^bytes=(\d*)-(\d*)$""").matchEntire(it.trim()) } ?: return null
        val (a, b) = m.destructured
        if (size == 0 || (a.isEmpty() && b.isEmpty())) return null
        val range = if (a.isEmpty()) (size - b.toInt().coerceAtMost(size))..(size - 1)
        else a.toLong().takeIf { it < size }?.toInt()?.let { start -> start..(b.toLongOrNull()?.coerceAtMost(size - 1L)?.toInt() ?: (size - 1)) }
        return range?.takeIf { !it.isEmpty() }
    }

    fun contentType(file: String): String = when (file.substringAfterLast('.').lowercase()) {
        "html" -> "text/html; charset=utf-8"
        "js", "mjs" -> "text/javascript; charset=utf-8"
        "css" -> "text/css; charset=utf-8"
        "json" -> "application/json; charset=utf-8"
        "svg" -> "image/svg+xml"
        "png" -> "image/png"
        "ico" -> "image/x-icon"
        "woff2" -> "font/woff2"
        "mp4" -> "video/mp4"
        "webmanifest" -> "application/manifest+json"
        else -> "application/octet-stream"
    }

    const val CSP = "default-src 'self'; img-src 'self' data: blob:; style-src 'self' 'unsafe-inline'; font-src 'self'; " +
        "connect-src 'self'; frame-ancestors 'none'; base-uri 'none'; form-action 'self'; object-src 'none'"
}
