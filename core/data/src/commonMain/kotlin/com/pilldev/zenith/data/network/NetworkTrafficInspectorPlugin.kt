package com.pilldev.zenith.data.network

import co.touchlab.kermit.Logger
import io.ktor.client.plugins.api.ClientPlugin
import io.ktor.client.plugins.api.Send
import io.ktor.client.plugins.api.createClientPlugin
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders
import io.ktor.http.content.OutgoingContent
import io.ktor.http.content.TextContent
import kotlinx.coroutines.CancellationException
import kotlin.time.Clock

public data class NetworkTrafficEntry(
    val timestampMs: Long,
    val method: String,
    val url: String,
    val statusCode: Int?,
    val durationMs: Long,
    val curlSnippet: String,
    val errorMessage: String? = null,
)

public class NetworkTrafficInspectorConfig {
    public var tag: String = "NetworkInspector"
    public var maxPayloadBytes: Int = 2048
    public var clock: Clock = Clock.System
    public var isPayloadLoggingEnabled: Boolean = true
    public var onTrafficLogged: ((NetworkTrafficEntry) -> Unit)? = null
}

public val NetworkTrafficInspectorPlugin: ClientPlugin<NetworkTrafficInspectorConfig> =
    createClientPlugin("NetworkTrafficInspectorPlugin", ::NetworkTrafficInspectorConfig) {
        val logger = Logger.withTag(pluginConfig.tag)
        val maxPayloadBytes = pluginConfig.maxPayloadBytes
        val clock = pluginConfig.clock
        val onTrafficLogged = pluginConfig.onTrafficLogged

        on(Send) { request ->
            val method = request.method.value
            val url = request.url.buildString()
            val startMs = clock.now().toEpochMilliseconds()
            val curlSnippet = buildCurlSnippet(
                method = method,
                url = url,
                headers = request.headers.build(),
                body = request.body,
                maxPayloadBytes = maxPayloadBytes,
            )

            try {
                val call = proceed(request)
                val durationMs = clock.now().toEpochMilliseconds() - startMs
                val status = call.response.status
                val statusLine = "${status.value} ${status.description}"

                logger.i {
                    "[HTTP] $method $url -> $statusLine (${durationMs}ms)\n$curlSnippet"
                }

                val entry = NetworkTrafficEntry(
                    timestampMs = startMs,
                    method = method,
                    url = url,
                    statusCode = status.value,
                    durationMs = durationMs,
                    curlSnippet = curlSnippet,
                )
                onTrafficLogged?.invoke(entry)

                call
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                val durationMs = clock.now().toEpochMilliseconds() - startMs
                logger.w(e) {
                    "[HTTP] $method $url -> FAILED (${durationMs}ms): ${e.message}\n$curlSnippet"
                }

                val entry = NetworkTrafficEntry(
                    timestampMs = startMs,
                    method = method,
                    url = url,
                    statusCode = null,
                    durationMs = durationMs,
                    curlSnippet = curlSnippet,
                    errorMessage = e.message,
                )
                onTrafficLogged?.invoke(entry)

                throw e
            }
        }
    }

public fun buildCurlSnippet(
    method: String,
    url: String,
    headers: Headers,
    body: Any?,
    maxPayloadBytes: Int = 2048,
): String {
    val builder = StringBuilder("curl -X ")
        .append(method)
        .append(" \"")
        .append(url)
        .append("\"")

    headers.forEach { name, values ->
        if (!name.equals(HttpHeaders.ContentLength, ignoreCase = true)) {
            val isSensitive = name.equals(HttpHeaders.Authorization, ignoreCase = true) ||
                name.equals("Proxy-Authorization", ignoreCase = true) ||
                name.equals("Cookie", ignoreCase = true)
            for (value in values) {
                val formattedValue = if (isSensitive) {
                    if (name.equals(HttpHeaders.Authorization, ignoreCase = true) && value.startsWith("Bearer ", ignoreCase = true)) {
                        "Bearer [REDACTED]"
                    } else {
                        "[REDACTED]"
                    }
                } else {
                    value.replace("\"", "\\\"")
                }
                builder
                    .append(" -H \"")
                    .append(name)
                    .append(": ")
                    .append(formattedValue)
                    .append("\"")
            }
        }
    }

    when (body) {
        is TextContent -> {
            val text = body.text
            if (text.isNotBlank()) {
                val preview = if (text.length > maxPayloadBytes) text.take(maxPayloadBytes) + "..." else text
                val sanitized = preview.replace("\"", "\\\"")
                builder.append(" --data \"").append(sanitized).append("\"")
            }
        }
        is OutgoingContent.ByteArrayContent -> {
            val bytes = body.bytes()
            if (bytes.isNotEmpty()) {
                val text = runCatching { bytes.decodeToString() }.getOrNull()
                if (text != null && text.all { !it.isISOControl() || it == '\n' || it == '\r' || it == '\t' }) {
                    val preview = if (text.length > maxPayloadBytes) text.take(maxPayloadBytes) + "..." else text
                    val sanitized = preview.replace("\"", "\\\"")
                    builder.append(" --data \"").append(sanitized).append("\"")
                } else {
                    builder.append(" --data-binary \"[binary ${bytes.size} bytes]\"")
                }
            }
        }
        is String -> {
            if (body.isNotBlank()) {
                val preview = if (body.length > maxPayloadBytes) body.take(maxPayloadBytes) + "..." else body
                val sanitized = preview.replace("\"", "\\\"")
                builder.append(" --data \"").append(sanitized).append("\"")
            }
        }
        else -> Unit
    }

    return builder.toString()
}
