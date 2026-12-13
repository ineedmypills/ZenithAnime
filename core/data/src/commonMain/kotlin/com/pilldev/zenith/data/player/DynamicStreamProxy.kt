package com.pilldev.zenith.data.player

import co.touchlab.kermit.Logger
import com.pilldev.zenith.di.AppScope
import com.pilldev.zenith.domain.repository.AppDispatchers
import com.pilldev.zenith.provider.model.StreamSessionConfig
import io.ktor.client.HttpClient
import io.ktor.client.plugins.websocket.WebSockets
import io.ktor.client.plugins.websocket.webSocket
import io.ktor.client.request.header
import io.ktor.client.request.prepareGet
import io.ktor.client.statement.bodyAsChannel
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.URLBuilder
import io.ktor.http.Url
import io.ktor.http.encodedPath
import io.ktor.http.takeFrom
import io.ktor.server.cio.CIO
import io.ktor.server.engine.EmbeddedServer
import io.ktor.server.engine.embeddedServer
import io.ktor.server.response.header
import io.ktor.server.response.respond
import io.ktor.server.response.respondBytesWriter
import io.ktor.server.response.respondText
import io.ktor.server.routing.get
import io.ktor.server.routing.routing
import io.ktor.utils.io.copyTo
import io.ktor.websocket.Frame
import io.ktor.websocket.readText
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import me.tatarka.inject.annotations.Inject
import java.util.Base64
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong
import kotlin.jvm.Synchronized
import kotlin.random.Random

private const val LOG_TAG = "DynamicStreamProxy"
private const val MIN_HEARTBEAT_MS = 1_000L
private const val WS_RECONNECT_DELAY_MS = 2_000L
private const val MAX_WS_RECONNECTS = 5
private val URI_ATTR_REGEX = Regex("""URI="([^"]+)"""")
private val JSON_PARSER = Json {
    ignoreUnknownKeys = true
    isLenient = true
}
private val HOP_BY_HOP_REQUEST_HEADERS = setOf("host", "connection", "content-length", "transfer-encoding")

/**
 * Host-managed loopback HLS/media proxy with optional WebSocket session support.
 *
 * Allows stateless provider plugins to declare [StreamSessionConfig] for streams that require
 * live WebSocket keepalive / dynamic per-segment HTTP headers without running persistent loops
 * inside QuickJS.
 */
@AppScope
public class DynamicStreamProxy
    @Inject
    constructor(
        private val httpClient: HttpClient,
        private val appDispatchers: AppDispatchers,
    ) {
        private val logger = Logger.withTag(LOG_TAG)
        private var activeSession: ActiveProxySession? = null

        private class ActiveProxySession(
            val token: String,
            val staticHeaders: Map<String, String>,
            val dynamicHeaders: ConcurrentHashMap<String, String>,
            val bytesLoaded: AtomicLong,
            val scope: CoroutineScope,
            val wsClient: HttpClient?,
            var server: EmbeddedServer<*, *>?,
        )

        @Synchronized
        public fun start(
            streamUrl: String,
            staticHeaders: Map<String, String>,
            session: StreamSessionConfig,
        ): String {
            stop()

            validateHttpUrl(streamUrl)
            session.wsUrl?.takeIf { it.isNotBlank() }?.let(::validateWsUrl)

            val token = generateSessionToken()
            val dynamicHeaders = ConcurrentHashMap<String, String>()
            val bytesLoaded = AtomicLong(0L)
            val scope = CoroutineScope(SupervisorJob() + appDispatchers.io)
            val wsClient =
                if (!session.wsUrl.isNullOrBlank()) {
                    httpClient.config { install(WebSockets) }
                } else {
                    null
                }

            val proxySession =
                ActiveProxySession(
                    token = token,
                    staticHeaders = staticHeaders,
                    dynamicHeaders = dynamicHeaders,
                    bytesLoaded = bytesLoaded,
                    scope = scope,
                    wsClient = wsClient,
                    server = null,
                )
            activeSession = proxySession

            var boundPort = 0
            val server =
                embeddedServer(
                    factory = CIO,
                    port = 0,
                    host = "127.0.0.1",
                ) {
                    routing {
                        get("/s/$token/p") {
                            val encoded = call.request.queryParameters["u"]
                            if (encoded.isNullOrBlank()) {
                                call.respond(HttpStatusCode.BadRequest, "Missing target URL")
                                return@get
                            }
                            val targetUrl =
                                runCatching { decodeBase64Url(encoded) }.getOrNull()?.takeIf {
                                    runCatching { validateHttpUrl(it) }.isSuccess
                                }
                            if (targetUrl == null) {
                                call.respond(HttpStatusCode.BadRequest, "Invalid target URL")
                                return@get
                            }

                            val rangeHeader = call.request.headers[HttpHeaders.Range]
                            val mergedHeaders = LinkedHashMap<String, String>(proxySession.staticHeaders)
                            mergedHeaders.putAll(proxySession.dynamicHeaders)

                            try {
                                httpClient
                                    .prepareGet(targetUrl) {
                                        mergedHeaders.forEach { (k, v) ->
                                            if (k.lowercase() !in HOP_BY_HOP_REQUEST_HEADERS) {
                                                header(k, v)
                                            }
                                        }
                                        if (!rangeHeader.isNullOrBlank()) {
                                            header(HttpHeaders.Range, rangeHeader)
                                        }
                                    }.execute { upstream ->
                                        val contentType = upstream.headers[HttpHeaders.ContentType]
                                        val isM3u8 =
                                            isHlsManifest(targetUrl, contentType) &&
                                                upstream.status.value in 200..299
                                        if (isM3u8) {
                                            val rawManifest = upstream.bodyAsText()
                                            proxySession.bytesLoaded.addAndGet(rawManifest.length.toLong())
                                            val proxyPrefix = "http://127.0.0.1:$boundPort/s/$token/p?u="
                                            val rewritten = rewriteHlsManifest(rawManifest, targetUrl, proxyPrefix)
                                            call.respondText(
                                                text = rewritten,
                                                contentType = ContentType.parse("application/vnd.apple.mpegurl"),
                                                status = upstream.status,
                                            )
                                        } else {
                                            upstream.headers[HttpHeaders.ContentLength]?.let {
                                                call.response.header(HttpHeaders.ContentLength, it)
                                            }
                                            upstream.headers[HttpHeaders.ContentRange]?.let {
                                                call.response.header(HttpHeaders.ContentRange, it)
                                            }
                                            upstream.headers[HttpHeaders.AcceptRanges]?.let {
                                                call.response.header(HttpHeaders.AcceptRanges, it)
                                            }
                                            val respContentType =
                                                contentType?.let { runCatching { ContentType.parse(it) }.getOrNull() }
                                                    ?: ContentType.Application.OctetStream
                                            call.respondBytesWriter(
                                                contentType = respContentType,
                                                status = upstream.status,
                                            ) {
                                                val copied = upstream.bodyAsChannel().copyTo(this)
                                                proxySession.bytesLoaded.addAndGet(copied)
                                            }
                                        }
                                    }
                            } catch (e: CancellationException) {
                                throw e
                            } catch (e: Exception) {
                                logger.w(e) { "Upstream proxy fetch failed for $targetUrl" }
                                call.respond(HttpStatusCode.BadGateway, "Upstream fetch failed")
                            }
                        }
                    }
                }

            proxySession.server = server
            server.start(wait = false)
            boundPort = runBlocking {
                server.engine
                    .resolvedConnectors()
                    .first()
                    .port
            }

            val wsUrl = session.wsUrl?.takeIf { it.isNotBlank() }
            if (wsUrl != null && wsClient != null) {
                val initialHeaderReady =
                    if (session.wsHeaderUpdates.isNotEmpty()) CompletableDeferred<Unit>() else null
                launchWebSocketSession(proxySession, wsClient, wsUrl, session, initialHeaderReady)
                if (initialHeaderReady != null) {
                    runBlocking { withTimeoutOrNull(1_500L) { initialHeaderReady.await() } }
                }
            }

            val entryUrl = "http://127.0.0.1:$boundPort/s/$token/p?u=${encodeBase64Url(streamUrl)}"
            logger.i { "Started DynamicStreamProxy session on 127.0.0.1:$boundPort (ws=${wsUrl != null})" }
            return entryUrl
        }

        private fun launchWebSocketSession(
            proxySession: ActiveProxySession,
            wsClient: HttpClient,
            wsUrl: String,
            config: StreamSessionConfig,
            initialHeaderReady: CompletableDeferred<Unit>?,
        ) {
            proxySession.scope.launch {
                var attempts = 0
                while (isActive && attempts <= MAX_WS_RECONNECTS) {
                    try {
                        wsClient.webSocket(
                            urlString = wsUrl,
                            request = {
                                config.wsHeaders.forEach { (k, v) -> header(k, v) }
                            },
                        ) {
                            attempts = 0
                            config.wsInitMessages.forEach { msg ->
                                send(Frame.Text(msg))
                            }

                            val heartbeatJob =
                                config.wsHeartbeatMs?.let { intervalMs ->
                                    val template = config.wsHeartbeatTemplate
                                    if (!template.isNullOrBlank()) {
                                        val safeInterval = intervalMs.coerceAtLeast(MIN_HEARTBEAT_MS)
                                        launch {
                                            while (isActive) {
                                                delay(safeInterval)
                                                val payload =
                                                    template.replace(
                                                        "{{bytesLoaded}}",
                                                        proxySession.bytesLoaded.get().toString(),
                                                    )
                                                send(Frame.Text(payload))
                                            }
                                        }
                                    } else {
                                        null
                                    }
                                }

                            try {
                                for (frame in incoming) {
                                    if (frame is Frame.Text) {
                                        val text = frame.readText()
                                        if (applyHeaderUpdateRules(text, config, proxySession.dynamicHeaders)) {
                                            initialHeaderReady?.complete(Unit)
                                        }
                                    }
                                }
                            } finally {
                                heartbeatJob?.cancel()
                            }
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        attempts++
                        logger.w(e) { "WebSocket session error (attempt $attempts/$MAX_WS_RECONNECTS)" }
                        if (attempts <= MAX_WS_RECONNECTS) {
                            delay(WS_RECONNECT_DELAY_MS)
                        }
                    }
                }
            }
        }

        @Synchronized
        public fun stop() {
            val session = activeSession ?: return
            activeSession = null
            runCatching { session.scope.cancel() }.let { }
            runCatching { session.wsClient?.close() }.let { }
            runCatching { session.server?.stop(gracePeriodMillis = 100, timeoutMillis = 500) }.let { }
        }

        internal companion object {
            fun encodeBase64Url(value: String): String = Base64.getUrlEncoder().withoutPadding().encodeToString(value.toByteArray(Charsets.UTF_8))

            fun decodeBase64Url(encoded: String): String = String(Base64.getUrlDecoder().decode(encoded), Charsets.UTF_8)

            fun isHlsManifest(
                url: String,
                contentType: String?,
            ): Boolean {
                val ct = contentType?.lowercase().orEmpty()
                if (ct.contains("mpegurl")) return true
                val cleanPath = url.substringBefore("?").substringBefore("#").lowercase()
                return cleanPath.endsWith(".m3u8") || cleanPath.endsWith(".m3u")
            }

            fun resolveRelativeUrl(
                baseUrl: String,
                reference: String,
            ): String {
                val trimmed = reference.trim()
                if (trimmed.startsWith("http://", ignoreCase = true) || trimmed.startsWith("https://", ignoreCase = true)) {
                    return trimmed
                }
                if (trimmed.startsWith("//")) {
                    val scheme = Url(baseUrl).protocol.name
                    return "$scheme:$trimmed"
                }
                val base = Url(baseUrl)
                return if (trimmed.startsWith("/")) {
                    URLBuilder(base)
                        .apply {
                            encodedPath = ""
                            encodedParameters.clear()
                            fragment = ""
                            takeFrom(trimmed)
                        }.buildString()
                } else {
                    val parentDir = base.encodedPath.substringBeforeLast('/', "") + "/"
                    URLBuilder(base)
                        .apply {
                            encodedParameters.clear()
                            fragment = ""
                            takeFrom(parentDir + trimmed)
                        }.buildString()
                }
            }

            fun rewriteHlsManifest(
                manifest: String,
                baseUrl: String,
                proxyPrefix: String,
            ): String =
                manifest.lineSequence().joinToString("\n") { line ->
                    val trimmed = line.trim()
                    when {
                        trimmed.isEmpty() -> line
                        trimmed.startsWith("#") ->
                            URI_ATTR_REGEX.replace(line) { match ->
                                val resolved = resolveRelativeUrl(baseUrl, match.groupValues[1])
                                """URI="$proxyPrefix${encodeBase64Url(resolved)}""""
                            }
                        else -> {
                            val resolved = resolveRelativeUrl(baseUrl, trimmed)
                            "$proxyPrefix${encodeBase64Url(resolved)}"
                        }
                    }
                }

            fun extractJsonPath(
                jsonText: String,
                dotPath: String,
            ): String? {
                val root = runCatching { JSON_PARSER.parseToJsonElement(jsonText) }.getOrNull() ?: return null
                var current: JsonElement = root
                for (segment in dotPath.split('.')) {
                    if (segment.isBlank()) return null
                    current = (current as? JsonObject)?.get(segment) ?: return null
                }
                return (current as? JsonPrimitive)?.contentOrNull
            }

            fun applyHeaderUpdateRules(
                jsonText: String,
                config: StreamSessionConfig,
                targetHeaders: MutableMap<String, String>,
            ): Boolean {
                var updated = false
                for (rule in config.wsHeaderUpdates) {
                    val extracted = extractJsonPath(jsonText, rule.jsonPath)
                    if (!extracted.isNullOrBlank()) {
                        val prefix = rule.headerPrefix.orEmpty()
                        targetHeaders[rule.headerName] = "$prefix$extracted"
                        updated = true
                    }
                }
                return updated
            }

            private fun validateHttpUrl(value: String) {
                val parsed = Url(value)
                require(parsed.protocol.name == "http" || parsed.protocol.name == "https") {
                    "DynamicStreamProxy only supports http/https stream URLs"
                }
                require(parsed.user == null && parsed.password == null) {
                    "Stream URL cannot include credentials"
                }
            }

            private fun validateWsUrl(value: String) {
                val parsed = Url(value)
                require(parsed.protocol.name == "ws" || parsed.protocol.name == "wss") {
                    "DynamicStreamProxy only supports ws/wss session URLs"
                }
                require(parsed.user == null && parsed.password == null) {
                    "WebSocket URL cannot include credentials"
                }
            }

            private fun generateSessionToken(): String =
                Random.nextBytes(16).joinToString("") { byte ->
                    val v = byte.toInt() and 0xFF
                    v.toString(16).padStart(2, '0')
                }
        }
    }
