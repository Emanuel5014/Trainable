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
import io.ktor.server.response.respondBytesWriter
import io.ktor.utils.io.writeStringUtf8
import io.ktor.server.response.respondFile
import io.ktor.server.response.respondText
import io.ktor.server.request.receiveStream
import io.ktor.server.request.receiveText
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.put
import io.ktor.server.routing.route
import io.ktor.server.routing.routing
import io.ktor.util.AttributeKey
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.put
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import java.io.File
import java.io.InputStream
import java.net.URLDecoder
import java.net.URLEncoder
import java.security.MessageDigest
import java.util.Base64

/** Files of the web page: `web/` in the app's assets, plus the app font. Null when there is no such file. */
fun interface WebAssets {
    fun read(path: String): ByteArray?
}

/**
 * The app's colours for the page: every Material role, light and dark, as `#rrggbb`, and the colours of the app's own
 * cards, tiles and buttons in the style in use (`#rrggbb`, or `#rrggbbaa` for the see-through ones).
 */
@Serializable
data class WebTheme(
    /** "auto" (follow the device that opens the page), "light" or "dark": the app's own setting. */
    val mode: String,
    val light: Map<String, String>,
    val dark: Map<String, String>,
    /** "ritmo" or "material": the app's style. */
    val style: String = "material",
    /** The theme has one ink and no accent (Ritmo's Monochrome). */
    val mono: Boolean = false,
    val lightLook: Map<String, String> = emptyMap(),
    val darkLook: Map<String, String> = emptyMap()
)

/** What the page needs to know about the app before it draws anything. */
@Serializable
data class WebAppInfo(val language: String, val weightUnit: String, val appVersion: String)

/** Everything the server reads from the app, passed in so tests can run it without Android. */
class WebServerDeps(
    val access: WebAccess,
    val data: WebDataSource,
    val dataOps: WebDataOps,
    val edits: WebEditOps,
    val workoutEdits: WebWorkoutEdits,
    val exerciseEdits: WebExerciseEdits,
    val live: WebLiveSource,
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

private const val LIVE_PING_MS = 15_000L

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

/** The largest CSV the import reads, as the app's own import. */
private const val MAX_CSV_BYTES = 20L * 1024 * 1024

/** The largest backup a browser may upload (photos included). */
private const val MAX_BACKUP_BYTES = 2L * 1024 * 1024 * 1024

private fun bad(code: String, message: String) = WebHttpException(HttpStatusCode.BadRequest, code, message)

private fun io.ktor.http.Parameters.ids(name: String): List<Int> =
    get(name).orEmpty().split(',').mapNotNull { it.trim().toIntOrNull() }.distinct()

/** `attachment` with the name in ASCII and in UTF-8, so every browser saves it with its name. */
private fun ApplicationCall.attachment(fileName: String) {
    val ascii = fileName.replace(Regex("[^A-Za-z0-9._ -]"), "_")
    val utf8 = URLEncoder.encode(fileName, "UTF-8").replace("+", "%20")
    response.header(HttpHeaders.ContentDisposition, "attachment; filename=\"$ascii\"; filename*=UTF-8''$utf8")
}

private suspend fun ApplicationCall.download(file: WebDownload) {
    attachment(file.fileName)
    respondBytes(file.bytes, ContentType.parse(file.contentType))
}

/** Copies the request body to [target], refusing it past [limit] bytes. */
private suspend fun ApplicationCall.receiveTo(target: File, limit: Long) = withContext(Dispatchers.IO) {
    receiveStream().use { input -> copyLimited(input, target, limit) }
}

private fun copyLimited(input: InputStream, target: File, limit: Long) {
    var total = 0L
    target.outputStream().use { out ->
        val buffer = ByteArray(64 * 1024)
        while (true) {
            val n = input.read(buffer)
            if (n < 0) break
            total += n
            if (total > limit) {
                out.close()
                target.delete()
                throw WebHttpException(HttpStatusCode.PayloadTooLarge, "too_large", "File too large")
            }
            out.write(buffer, 0, n)
        }
    }
}

private suspend fun ApplicationCall.receiveBytes(limit: Long): ByteArray = withContext(Dispatchers.IO) {
    receiveStream().use { input ->
        val bytes = input.readNBytes((limit + 1).toInt())
        if (bytes.size > limit) throw WebHttpException(HttpStatusCode.PayloadTooLarge, "too_large", "File too large")
        bytes
    }
}

private fun ApplicationCall.csvSelection(): WebCsvSelection {
    val q = request.queryParameters
    return WebCsvSelection(
        planIds = q.ids("plans").toSet(),
        groupIds = q.ids("groups").toSet(),
        noRoutine = q["noRoutine"] == "1",
        from = q["from"]?.toLongOrNull(),
        to = q["to"]?.toLongOrNull(),
        kinds = q["kinds"]?.uppercase()?.takeIf { it in setOf("ALL", "STRENGTH", "CARDIO") } ?: "ALL",
        exerciseIds = q.ids("exercises").toSet(),
        includeWarmup = q["warmup"] != "0",
        includeDeload = q["deload"] != "0"
    )
}

/**
 * The report's own policy: nothing from outside, its styles and fonts inline, and of scripts only the ones it was
 * generated with (by their SHA-256), so a name in it can never run code with the dashboard's cookie.
 */
fun reportCsp(html: String): String {
    val hashes = Regex("<script>(.*?)</script>", RegexOption.DOT_MATCHES_ALL).findAll(html).map { match ->
        val digest = MessageDigest.getInstance("SHA-256").digest(match.groupValues[1].toByteArray(Charsets.UTF_8))
        "'sha256-${Base64.getEncoder().encodeToString(digest)}'"
    }.toList()
    val scripts = if (hashes.isEmpty()) "'none'" else hashes.joinToString(" ")
    return "default-src 'none'; style-src 'unsafe-inline'; font-src data:; img-src data:; script-src $scripts; " +
        "base-uri 'none'; form-action 'none'; frame-ancestors 'none'"
}

/** The Dati page: downloads for every paired browser (the full backup only with the body permission), writes with edit. */
private fun io.ktor.server.routing.Route.dataRoutes(ops: WebDataOps) {
    get { call.respondData(ops.summary()) }

    get("/backup") {
        call.requireBody()
        val file = ops.backup(includeImages = call.request.queryParameters["images"] == "1")
            ?: throw WebHttpException(HttpStatusCode.InternalServerError, "backup_failed", "The backup could not be made")
        try {
            call.attachment(ops.backupName())
            call.respondFile(file)
        } finally {
            withContext(Dispatchers.IO) { file.delete() }
        }
    }

    get("/csv/preview") { call.respondData(ops.csvPreview(call.csvSelection())) }

    get("/csv") { call.download(ops.csv(call.csvSelection())) }

    get("/report") {
        val html = ops.report(call.request.queryParameters.ids("plans")) ?: throw notFound()
        call.response.header("Content-Security-Policy", reportCsp(html))
        call.respondText(html, ContentType.Text.Html.withParameter("charset", "utf-8"))
    }

    get("/routines/export") {
        val q = call.request.queryParameters
        call.download(ops.exportRoutines(q.ids("plans"), q["images"] == "1", q["maxes"] == "1") ?: throw notFound())
    }

    post("/routines/import") {
        call.requireEdit()
        val text = call.receiveText()
        val names = try {
            ops.importRoutines(text)
        } catch (e: IllegalArgumentException) {
            throw bad("bad_file", "Not a routines file")
        }
        call.respondData(names)
    }

    route("/csv/import") {
        get { call.respondData(ops.csvImport(call.browser.id)) }
        post {
            call.requireEdit()
            val name = call.request.headers["X-File-Name"]?.let { URLDecoder.decode(it, "UTF-8") }?.take(200) ?: "history.csv"
            val bytes = call.receiveBytes(MAX_CSV_BYTES)
            call.respondData(ops.csvImportLoad(call.browser.id, name, bytes))
        }
        post("/options") {
            call.requireEdit()
            val options = runCatching { call.receive<WebImportOptions>() }.getOrNull() ?: throw bad("bad_request", "Bad options")
            call.respondData(ops.csvImportOptions(call.browser.id, options))
        }
        post("/apply") {
            call.requireEdit()
            call.respondData(ops.csvImportApply(call.browser.id))
        }
        post("/undo") {
            call.requireEdit()
            call.respondData(ops.csvImportUndo(call.browser.id))
        }
        post("/reset") {
            call.requireEdit()
            ops.csvImportReset(call.browser.id)
            call.respondData(ops.csvImport(call.browser.id))
        }
    }

    route("/restore") {
        get { call.respondData(ops.restoreStatus()) }
        post {
            call.requireEdit()
            val file = ops.uploadFile()
            call.receiveTo(file, MAX_BACKUP_BYTES)
            val status = try {
                ops.restoreRequest(call.browser, file)
            } catch (e: IllegalArgumentException) {
                withContext(Dispatchers.IO) { file.delete() }
                throw bad("not_a_backup", "Not a Trainable backup")
            }
            call.respondData(status)
        }
        post("/cancel") {
            call.requireEdit()
            ops.restoreCancel()
            call.respondData(ops.restoreStatus())
        }
    }
}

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

private suspend inline fun <reified T> ApplicationCall.respondData(value: T, status: HttpStatusCode = HttpStatusCode.OK) {
    respond(status, TextContent(json.encodeToString(buildJsonObject { put("data", json.encodeToJsonElement(value)) }), ContentType.Application.Json))
}

@Serializable
private data class NewRoutine(val name: String)

@Serializable
private data class ArchiveRequest(val archived: Boolean)

/** The status a save answers with; the body always says what happened. */
private fun WebSaveResult.status(): HttpStatusCode = when (state) {
    "saved" -> HttpStatusCode.OK
    "conflict", "running" -> HttpStatusCode.Conflict
    "invalid" -> HttpStatusCode.UnprocessableEntity
    else -> HttpStatusCode.NotFound
}

/** The status an exercise edit answers with; the body always says what happened. */
private fun WebExerciseResult.status(): HttpStatusCode = when (state) {
    "saved" -> HttpStatusCode.OK
    "not_found" -> HttpStatusCode.NotFound
    "not_allowed" -> HttpStatusCode.Forbidden
    "taken", "has_cardio", "has_sets" -> HttpStatusCode.Conflict
    else -> HttpStatusCode.UnprocessableEntity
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

            get("/routines/{id}/photos/{index}") {
                val id = call.parameters["id"]?.toIntOrNull() ?: throw notFound()
                val index = call.parameters["index"]?.toIntOrNull()?.takeIf { it >= 0 } ?: throw notFound()
                val bytes = deps.data.routinePhoto(id, index) ?: throw notFound()
                call.respondBytes(bytes, imageType(bytes))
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

            route("/data") { dataRoutes(deps.dataOps) }

            // The routine editor: reading for it needs pairing, every write a browser that can edit
            post("/routines") {
                call.requireEdit()
                val body = runCatching { call.receive<NewRoutine>() }.getOrNull()?.takeIf { it.name.isNotBlank() }
                    ?: throw bad("bad_request", "A routine needs a name")
                call.respondData(deps.edits.create(body.name))
            }

            get("/routines/{id}/edit") {
                val id = call.parameters["id"]?.toIntOrNull() ?: throw notFound()
                call.respondData(deps.edits.routine(id) ?: throw notFound())
            }

            put("/routines/{id}") {
                call.requireEdit()
                val id = call.parameters["id"]?.toIntOrNull() ?: throw notFound()
                val body = runCatching { call.receive<WebRoutineSave>() }.getOrNull() ?: throw bad("bad_request", "Bad routine")
                val result = deps.edits.save(id, body)
                call.respondData(result, result.status())
            }

            post("/routines/{id}/undo") {
                call.requireEdit()
                val id = call.parameters["id"]?.toIntOrNull() ?: throw notFound()
                val result = deps.edits.undo(id)
                call.respondData(result, result.status())
            }

            post("/routines/{id}/archive") {
                call.requireEdit()
                val id = call.parameters["id"]?.toIntOrNull() ?: throw notFound()
                val body = runCatching { call.receive<ArchiveRequest>() }.getOrNull() ?: throw bad("bad_request", "Bad request")
                if (!deps.edits.setArchived(id, body.archived)) throw notFound()
                call.respondData(true)
            }

            // The past-workout editor: reading for it needs pairing, every write a browser that can edit. A whole
            // workout is deleted only on the phone.
            get("/workouts/{id}/edit") {
                val id = call.parameters["id"]?.toIntOrNull() ?: throw notFound()
                call.respondData(deps.workoutEdits.workout(id) ?: throw notFound())
            }

            put("/workouts/{id}") {
                call.requireEdit()
                val id = call.parameters["id"]?.toIntOrNull() ?: throw notFound()
                val body = runCatching { call.receive<WebWorkoutSave>() }.getOrNull() ?: throw bad("bad_request", "Bad workout")
                val result = deps.workoutEdits.save(id, body)
                call.respondData(result, result.status())
            }

            post("/workouts/{id}/undo") {
                call.requireEdit()
                val id = call.parameters["id"]?.toIntOrNull() ?: throw notFound()
                val result = deps.workoutEdits.undo(id)
                call.respondData(result, result.status())
            }

            // Exercises: the form options for every paired browser, the changes for one that can edit
            get("/exercise-form") { call.respondData(deps.exerciseEdits.formOptions()) }

            post("/exercises") {
                call.requireEdit()
                val body = runCatching { call.receive<WebExerciseForm>() }.getOrNull() ?: throw bad("bad_request", "Bad exercise")
                val result = deps.exerciseEdits.create(body)
                call.respondData(result, result.status())
            }

            put("/exercises/{id}") {
                call.requireEdit()
                val id = call.parameters["id"]?.toIntOrNull() ?: throw notFound()
                val body = runCatching { call.receive<WebExerciseForm>() }.getOrNull() ?: throw bad("bad_request", "Bad exercise")
                val result = deps.exerciseEdits.update(id, body)
                call.respondData(result, result.status())
            }

            post("/exercises/{id}/favorite") {
                call.requireEdit()
                val id = call.parameters["id"]?.toIntOrNull() ?: throw notFound()
                val body = runCatching { call.receive<WebFavoriteRequest>() }.getOrNull() ?: throw bad("bad_request", "Bad request")
                val result = deps.exerciseEdits.setFavorite(id, body.favorite)
                call.respondData(result, result.status())
            }

            put("/exercises/{id}/setup") {
                call.requireEdit()
                val id = call.parameters["id"]?.toIntOrNull() ?: throw notFound()
                val body = runCatching { call.receive<WebSetupRequest>() }.getOrNull() ?: throw bad("bad_request", "Bad request")
                val result = deps.exerciseEdits.setSetup(id, body)
                call.respondData(result, result.status())
            }

            // The live screen: the state now, and a stream of Server-Sent Events with each change and a comment every
            // 15 s, so a connection that died is noticed (the page counts the timers down itself from serverNow)
            get("/live") { call.respondData(deps.live.states().first().copy(serverNow = System.currentTimeMillis())) }

            get("/live/stream") {
                call.response.header("X-Accel-Buffering", "no")
                call.respondBytesWriter(contentType = ContentType.Text.EventStream) {
                    writeStringUtf8("retry: 3000\n\n")
                    flush()
                    merge(
                        deps.live.states().map { "data: " + json.encodeToString(WebLiveScreen.serializer(), it.copy(serverNow = System.currentTimeMillis())) + "\n\n" },
                        flow { while (true) { delay(LIVE_PING_MS); emit(": ping\n\n") } }
                    ).collect { event ->
                        writeStringUtf8(event)
                        flush()
                    }
                }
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
            call.response.header(HttpHeaders.AcceptRanges, "bytes")
            val part = WebRules.range(call.request.headers[HttpHeaders.Range], bytes.size)
            if (part != null) {
                call.response.header(HttpHeaders.ContentRange, "bytes ${part.first}-${part.last}/${bytes.size}")
                call.respondBytes(bytes.copyOfRange(part.first, part.last + 1), ContentType.parse(WebRules.contentType(file)), HttpStatusCode.PartialContent)
            } else {
                call.respondBytes(bytes, ContentType.parse(WebRules.contentType(file)))
            }
        }
    }
}
