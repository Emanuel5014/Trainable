package com.emanuel5014.trainable.webserver

import io.ktor.http.ContentType
import io.ktor.http.Cookie
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.application.Application
import io.ktor.server.application.ApplicationCall
import io.ktor.server.application.ApplicationCallPipeline
import io.ktor.server.application.call
import io.ktor.server.application.install
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.server.plugins.statuspages.StatusPages
import io.ktor.server.request.httpMethod
import io.ktor.server.request.path
import io.ktor.server.request.receive
import io.ktor.server.response.header
import io.ktor.server.response.respond
import io.ktor.server.response.respondBytes
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.route
import io.ktor.server.routing.routing
import io.ktor.util.AttributeKey
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.put

/** Files of the web page: `web/` in the app's assets, plus the app font. Null when there is no such file. */
fun interface WebAssets {
    fun read(path: String): ByteArray?
}

/** The app's colours for the page: every Material role, light and dark, as `#rrggbb`. */
@Serializable
data class WebTheme(
    /** "auto" (follow the device that opens the page), "light" or "dark": the app's own setting. */
    val mode: String,
    val light: Map<String, String>,
    val dark: Map<String, String>
)

/** What the page needs to know about the app before it draws anything. */
@Serializable
data class WebAppInfo(val language: String, val weightUnit: String, val appVersion: String)

/** Everything the server reads from the app, passed in so tests can run it without Android. */
class WebServerDeps(
    val access: WebAccess,
    val data: WebDataSource,
    val assets: WebAssets,
    val theme: suspend () -> WebTheme,
    val info: suspend () -> WebAppInfo,
    /** Told when a browser has just paired, so the phone can say so. */
    val onPaired: (WebBrowser) -> Unit = {},
    val logError: (String, Throwable) -> Unit = { _, _ -> }
)

/** An answer with a status and a code the page can show; thrown from routes, turned into JSON by StatusPages. */
class WebHttpException(val status: HttpStatusCode, val code: String, message: String) : RuntimeException(message)

@Serializable
private data class PairRequest(val pin: String, val canEdit: Boolean = false, val remember: Boolean = true)

@Serializable
data class WebBrowserJson(val id: String, val name: String, val canEdit: Boolean, val canSeeBody: Boolean)

@Serializable
private data class SessionJson(val paired: Boolean, val browser: WebBrowserJson? = null, val app: WebAppInfo)

private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

private val BrowserKey = AttributeKey<WebBrowser>("trainable.browser")

/** The paired browser making this call; set by the guard for every API call but the public ones. */
val ApplicationCall.browser: WebBrowser
    get() = attributes.getOrNull(BrowserKey) ?: throw WebHttpException(HttpStatusCode.Unauthorized, "not_paired", "Pair this browser first")

fun ApplicationCall.requireEdit() {
    if (!browser.canEdit) throw WebHttpException(HttpStatusCode.Forbidden, "read_only", "This browser can only read")
}

fun ApplicationCall.requireBody() {
    if (!browser.canSeeBody) throw WebHttpException(HttpStatusCode.Forbidden, "no_body_access", "Body data is off for this browser")
}

private fun notFound() = WebHttpException(HttpStatusCode.NotFound, "not_found", "Not found")

private val PERIODS = setOf("1m", "3m", "6m", "1y", "all")

/** The history filters of the query: `plan`, `group`, `from`, `to`, `tags` (ids, comma separated), `allTags`, `ratings`, `note`. */
private fun ApplicationCall.workoutQuery(): WebWorkoutQuery {
    val q = request.queryParameters
    fun ids(name: String) = q[name].orEmpty().split(',').mapNotNull { it.trim().toIntOrNull() }.toSet()
    return WebWorkoutQuery(
        planId = q["plan"]?.toIntOrNull(),
        groupId = q["group"]?.toIntOrNull(),
        from = q["from"]?.toLongOrNull(),
        to = q["to"]?.toLongOrNull(),
        tagIds = ids("tags"),
        matchAllTags = q["allTags"] == "1",
        ratings = q["ratings"].orEmpty().split(',').map { it.trim().uppercase() }.filter { it.isNotEmpty() }.toSet(),
        onlyWithNote = q["note"] == "1"
    )
}

/** The type of a photo by its first bytes; the app stores JPEG, older photos may be PNG or WebP. */
private fun imageType(bytes: ByteArray): ContentType = when {
    bytes.size > 3 && bytes[0] == 0x89.toByte() && bytes[1] == 'P'.code.toByte() -> ContentType.Image.PNG
    bytes.size > 11 && bytes[8] == 'W'.code.toByte() && bytes[9] == 'E'.code.toByte() -> ContentType("image", "webp")
    else -> ContentType.Image.JPEG
}

private fun WebBrowser.toJson() = WebBrowserJson(id, name, canEdit, canSeeBody)

private suspend inline fun <reified T> ApplicationCall.respondData(value: T) {
    respond(TextContent(json.encodeToString(buildJsonObject { put("data", json.encodeToJsonElement(value)) }), ContentType.Application.Json))
}

private suspend fun ApplicationCall.respondError(status: HttpStatusCode, code: String, message: String, extra: JsonElement? = null) {
    val body = buildJsonObject {
        put("error", buildJsonObject {
            put("code", code)
            put("message", message)
            if (extra != null) put("detail", extra)
        })
    }
    respond(status, TextContent(json.encodeToString(body), ContentType.Application.Json))
}

/** The web dashboard server: guard, API v2 and the single page. */
fun Application.trainableWeb(deps: WebServerDeps) {
    install(ContentNegotiation) { json(json) }

    install(StatusPages) {
        exception<WebHttpException> { call, e -> call.respondError(e.status, e.code, e.message ?: e.code) }
        exception<Throwable> { call, e ->
            deps.logError("Server error on ${call.request.path()}", e)
            call.respondError(HttpStatusCode.InternalServerError, "internal", "Something went wrong on the phone")
        }
    }

    // The guard: runs before routing on every call.
    intercept(ApplicationCallPipeline.Plugins) {
        val request = call.request
        call.response.header("X-Content-Type-Options", "nosniff")
        call.response.header("Referrer-Policy", "no-referrer")
        call.response.header("X-Frame-Options", "DENY")
        val path = request.path()
        // The phone's data (body photos included) is never kept by the browser or anything in between
        call.response.header(HttpHeaders.CacheControl, if (path.startsWith("/api/")) "no-store" else "no-cache")

        if (!WebRules.isAllowedHost(request.headers[HttpHeaders.Host])) {
            call.respondError(HttpStatusCode.Forbidden, "bad_host", "Open the dashboard with the phone's IP address")
            return@intercept finish()
        }
        if (!path.startsWith("/api/")) return@intercept

        if (WebRules.isWrite(request.httpMethod.value) &&
            !WebRules.isOwnWrite(request.headers[HttpHeaders.Origin], request.headers[HttpHeaders.Host], request.headers[WebRules.CSRF_HEADER])
        ) {
            call.respondError(HttpStatusCode.Forbidden, "bad_origin", "Request refused")
            return@intercept finish()
        }
        val browser = deps.access.authenticate(request.cookies[WebRules.COOKIE])
        if (browser != null) call.attributes.put(BrowserKey, browser)
        if (browser == null && !WebRules.isPublicApi(path)) {
            call.respondError(HttpStatusCode.Unauthorized, "not_paired", "Pair this browser first")
            return@intercept finish()
        }
    }

    routing {
        route("/api/v2") {
            get("/session") {
                val browser = call.attributes.getOrNull(BrowserKey)
                call.respondData(SessionJson(paired = browser != null, browser = browser?.toJson(), app = deps.info()))
            }

            get("/theme") { call.respondData(deps.theme()) }

            post("/pair") {
                val body = runCatching { call.receive<PairRequest>() }.getOrNull()
                    ?: throw WebHttpException(HttpStatusCode.BadRequest, "bad_request", "Missing code")
                when (val result = deps.access.pair(body.pin, body.canEdit, body.remember, call.request.headers[HttpHeaders.UserAgent])) {
                    is PairResult.Paired -> {
                        call.response.cookies.append(
                            Cookie(
                                name = WebRules.COOKIE,
                                value = result.token,
                                maxAge = if (body.remember) (WebAccess.REMEMBER_MS / 1000).toInt() else null,
                                path = "/",
                                httpOnly = true,
                                extensions = mapOf("SameSite" to "Strict")
                            )
                        )
                        deps.onPaired(result.browser)
                        call.respondData(result.browser.toJson())
                    }
                    is PairResult.WrongPin -> call.respondError(
                        HttpStatusCode.Unauthorized, "wrong_pin", "Wrong code",
                        buildJsonObject { put("attemptsLeft", result.attemptsLeft) }
                    )
                    is PairResult.Locked -> call.respondError(
                        HttpStatusCode.TooManyRequests, "locked", "Too many wrong codes",
                        buildJsonObject { put("until", result.until) }
                    )
                    PairResult.NoPin -> call.respondError(HttpStatusCode.ServiceUnavailable, "no_pin", "The server is off")
                }
            }

            get("/overview") { call.respondData(deps.data.overview()) }

            get("/exercises") { call.respondData(deps.data.exercises()) }

            get("/exercises/{id}") {
                val id = call.parameters["id"]?.toIntOrNull() ?: throw notFound()
                call.respondData(deps.data.exercise(id) ?: throw notFound())
            }

            get("/routines") { call.respondData(deps.data.routines()) }

            get("/routines/{id}") {
                val id = call.parameters["id"]?.toIntOrNull() ?: throw notFound()
                call.respondData(deps.data.routine(id) ?: throw notFound())
            }

            get("/workouts") {
                call.respondData(deps.data.workouts(call.workoutQuery()))
            }

            get("/workouts/{id}") {
                val id = call.parameters["id"]?.toIntOrNull() ?: throw notFound()
                call.respondData(deps.data.workout(id) ?: throw notFound())
            }

            get("/analytics") {
                val period = call.request.queryParameters["period"]?.takeIf { it in PERIODS } ?: "3m"
                call.respondData(deps.data.analytics(period, withBody = call.browser.canSeeBody))
            }

            get("/body") {
                call.requireBody()
                call.respondData(deps.data.body())
            }

            get("/body/checks/{id}/photos/{index}") {
                call.requireBody()
                val id = call.parameters["id"]?.toIntOrNull() ?: throw notFound()
                val index = call.parameters["index"]?.toIntOrNull()?.takeIf { it >= 0 } ?: throw notFound()
                val bytes = deps.data.bodyPhoto(id, index) ?: throw notFound()
                call.respondBytes(bytes, imageType(bytes))
            }

            post("/logout") {
                deps.access.revoke(call.browser.id)
                call.response.cookies.append(Cookie(WebRules.COOKIE, "", maxAge = 0, path = "/", httpOnly = true, extensions = mapOf("SameSite" to "Strict")))
                call.respondData(true)
            }
        }

        route("/api/{rest...}") {
            handle { throw WebHttpException(HttpStatusCode.NotFound, "not_found", "No such API") }
        }

        // The single page: real files by extension, every other path is a route of the page.
        get("/{path...}") {
            val asset = WebRules.assetFor(call.request.path())
            if (asset == WebRules.INVALID) throw WebHttpException(HttpStatusCode.NotFound, "not_found", "Not found")
            val file = asset ?: "index.html"
            val bytes = deps.assets.read(file) ?: throw WebHttpException(HttpStatusCode.NotFound, "not_found", "Not found")
            if (file.endsWith(".html")) call.response.header("Content-Security-Policy", WebRules.CSP)
            call.respondBytes(bytes, ContentType.parse(WebRules.contentType(file)))
        }
    }
}
