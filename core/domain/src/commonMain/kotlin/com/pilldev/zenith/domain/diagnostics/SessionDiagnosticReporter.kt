package com.pilldev.zenith.domain.diagnostics

import co.touchlab.kermit.LogWriter
import co.touchlab.kermit.Logger
import co.touchlab.kermit.Severity
import com.pilldev.zenith.domain.model.AppBuildInfo
import kotlinx.collections.immutable.PersistentList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toPersistentList
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlin.concurrent.atomics.AtomicBoolean
import kotlin.concurrent.atomics.ExperimentalAtomicApi
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

public data class SessionLogEntry(
    val timestampMs: Long,
    val severity: Severity,
    val tag: String,
    val message: String,
    val throwableSummary: String? = null,
)

/**
 * Redacts credentials, tokens, cookies, and local user paths before sharing logs.
 */
public object DiagnosticLogSanitizer {
    private val bearerRegex = Regex("""(?i)\bBearer\s+[A-Za-z0-9._~+/=-]+""")
    private val headerRegex = Regex("""(?i)\b(Authorization|Set-Cookie|Cookie)\s*[:=]\s*[^\r\n;,]+""")
    private val paramRegex = Regex("""(?i)\b(access_token|refresh_token|client_secret|api_key|apikey|password|token|code)=([^&\s"']+)""")
    private val userHomeRegex = Regex("""(/home/|/Users/|C:\\Users\\)[^/\\\s]+""")

    public fun sanitize(input: String): String {
        if (input.isEmpty()) return input
        var result = bearerRegex.replace(input, "Bearer [REDACTED]")
        result = headerRegex.replace(result) { match ->
            val key = match.groupValues.getOrNull(1).orEmpty()
            "$key: [REDACTED]"
        }
        result = paramRegex.replace(result) { match ->
            val key = match.groupValues.getOrNull(1).orEmpty()
            "$key=[REDACTED]"
        }
        result = userHomeRegex.replace(result) { match ->
            val prefix = match.groupValues.getOrNull(1).orEmpty()
            "$prefix[USER]"
        }
        return result
    }
}

/**
 * Thread-safe KMP ring buffer capturing sanitized Info+ Kermit logs for alpha bug reports.
 */
@OptIn(ExperimentalAtomicApi::class, ExperimentalTime::class)
public class SessionLogBuffer(
    private val maxCapacity: Int = 200,
) : LogWriter() {
    private val entries = MutableStateFlow<PersistentList<SessionLogEntry>>(persistentListOf())

    override fun isLoggable(
        tag: String,
        severity: Severity,
    ): Boolean = severity >= Severity.Info

    override fun log(
        severity: Severity,
        message: String,
        tag: String,
        throwable: Throwable?,
    ) {
        val sanitizedMessage = DiagnosticLogSanitizer.sanitize(message)
        val throwableSummary =
            throwable
                ?.stackTraceToString()
                ?.lineSequence()
                ?.take(8)
                ?.joinToString("\n")
                ?.let(DiagnosticLogSanitizer::sanitize)

        val entry =
            SessionLogEntry(
                timestampMs = Clock.System.now().toEpochMilliseconds(),
                severity = severity,
                tag = tag,
                message = sanitizedMessage,
                throwableSummary = throwableSummary,
            )

        entries.update { current ->
            val trimmed =
                if (current.size >= maxCapacity) {
                    current.drop(current.size - maxCapacity + 1)
                } else {
                    current
                }
            (trimmed + entry).toPersistentList()
        }
    }

    public fun snapshot(limit: Int = 80): List<SessionLogEntry> = entries.value.takeLast(limit.coerceAtLeast(1))

    public fun clear() {
        entries.value = persistentListOf()
    }

    public companion object {
        private val installed = AtomicBoolean(false)

        public val shared: SessionLogBuffer = SessionLogBuffer()

        public fun installShared() {
            if (installed.compareAndSet(expectedValue = false, newValue = true)) {
                Logger.addLogWriter(shared)
            }
        }
    }
}

public data class SessionDiagnosticSnapshot(
    val platformName: String,
    val isDebug: Boolean,
    val metadataProviderId: String,
    val activeStreamingProviders: List<String>,
    val activeTorrentProviders: List<String>,
    val registeredProviderIds: List<String>,
    val hwdecMode: String,
    val gpuNext: Boolean,
    val useVulkan: Boolean,
    val upscaleShader: String,
    val debandEnabled: Boolean,
    val audioNormEnabled: Boolean,
    val logs: List<SessionLogEntry>,
)

/**
 * Formats a sanitized Markdown diagnostic report for GitHub Issues / Telegram bug reports.
 */
public object SessionDiagnosticReportFormatter {
    public fun format(snapshot: SessionDiagnosticSnapshot): String =
        buildString {
            appendLine("# Zenith Diagnostic Report")
            appendLine()
            appendLine("## Build & Runtime")
            appendLine("- Version: ${AppBuildInfo.DISPLAY_VERSION}")
            appendLine("- Build type: ${if (snapshot.isDebug) "debug" else "release"}")
            appendLine("- Platform: ${DiagnosticLogSanitizer.sanitize(snapshot.platformName)}")
            appendLine()
            appendLine("## Providers")
            appendLine("- Metadata: ${snapshot.metadataProviderId.ifBlank { "none" }}")
            appendLine("- Streaming chain: ${snapshot.activeStreamingProviders.joinToString(", ").ifBlank { "none" }}")
            appendLine("- Torrent chain: ${snapshot.activeTorrentProviders.joinToString(", ").ifBlank { "none" }}")
            appendLine("- Registered (.zpk): ${snapshot.registeredProviderIds.joinToString(", ").ifBlank { "none" }}")
            appendLine()
            appendLine("## Player & GPU")
            appendLine("- HWDEC: ${snapshot.hwdecMode}")
            appendLine("- gpu-next: ${snapshot.gpuNext} | Vulkan: ${snapshot.useVulkan}")
            appendLine(
                "- Upscale shader: ${snapshot.upscaleShader} | Deband: ${snapshot.debandEnabled} | Audio norm: ${snapshot.audioNormEnabled}",
            )
            appendLine()
            appendLine("## Recent Session Logs (${snapshot.logs.size})")
            appendLine("```text")
            if (snapshot.logs.isEmpty()) {
                appendLine("(no Info/Warn/Error logs captured in this session)")
            } else {
                snapshot.logs.forEach { entry ->
                    appendLine("[${entry.severity.name}] [${entry.tag}] ${entry.message}")
                    if (!entry.throwableSummary.isNullOrBlank()) {
                        appendLine(entry.throwableSummary)
                    }
                }
            }
            appendLine("```")
        }
}
