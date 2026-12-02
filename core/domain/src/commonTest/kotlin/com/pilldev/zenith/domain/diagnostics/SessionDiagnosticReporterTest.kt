package com.pilldev.zenith.domain.diagnostics

import co.touchlab.kermit.Severity
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SessionDiagnosticReporterTest {
    @Test
    fun sanitizer_redacts_tokens_headers_params_and_user_paths() {
        val raw =
            "GET https://example.com/oauth?access_token=secret123&code=abc999 " +
                "Bearer eyJhbGciOiJIUzI1NiJ9.payload.sig " +
                "Authorization: Basic dXNlcjpwYXNz " +
                "Cookie: session=xyz123; client_secret=topsecret " +
                "path=/home/alice/.zenith/providers/test.zpk"

        val sanitized = DiagnosticLogSanitizer.sanitize(raw)

        assertFalse(sanitized.contains("secret123"))
        assertFalse(sanitized.contains("abc999"))
        assertFalse(sanitized.contains("eyJhbGciOiJIUzI1NiJ9"))
        assertFalse(sanitized.contains("dXNlcjpwYXNz"))
        assertFalse(sanitized.contains("xyz123"))
        assertFalse(sanitized.contains("topsecret"))
        assertFalse(sanitized.contains("pilldev"))
        assertTrue(sanitized.contains("Bearer [REDACTED]"))
        assertTrue(sanitized.contains("Authorization: [REDACTED]"))
        assertTrue(sanitized.contains("access_token=[REDACTED]"))
        assertTrue(sanitized.contains("code=[REDACTED]"))
        assertTrue(sanitized.contains("client_secret=[REDACTED]"))
        assertTrue(sanitized.contains("/home/[USER]/.zenith/providers/test.zpk"))
    }

    @Test
    fun buffer_filters_debug_and_enforces_fifo_capacity() {
        val buffer = SessionLogBuffer(maxCapacity = 3)

        assertFalse(buffer.isLoggable("Tag", Severity.Debug))
        assertFalse(buffer.isLoggable("Tag", Severity.Verbose))
        assertTrue(buffer.isLoggable("Tag", Severity.Info))
        assertTrue(buffer.isLoggable("Tag", Severity.Error))

        buffer.log(Severity.Info, "first Bearer tok1", "Net", null)
        buffer.log(Severity.Warn, "second", "Net", null)
        buffer.log(Severity.Error, "third", "Player", IllegalStateException("boom access_token=abc"))
        buffer.log(Severity.Info, "fourth", "App", null)

        val entries = buffer.snapshot(limit = 10)
        assertEquals(3, entries.size)
        assertEquals("second", entries[0].message)
        assertEquals("third", entries[1].message)
        assertEquals("fourth", entries[2].message)
        assertTrue(entries[1].throwableSummary.orEmpty().contains("access_token=[REDACTED]"))
    }

    @Test
    fun formatter_renders_markdown_sections_and_logs() {
        val report =
            SessionDiagnosticReportFormatter.format(
                SessionDiagnosticSnapshot(
                    platformName = "Linux (Desktop)",
                    isDebug = false,
                    metadataProviderId = "catalog",
                    activeStreamingProviders = listOf("provider_c", "provider_a"),
                    activeTorrentProviders = listOf("tracker_c"),
                    registeredProviderIds = listOf("catalog", "provider_c"),
                    hwdecMode = "HW_PLUS",
                    gpuNext = true,
                    useVulkan = true,
                    upscaleShader = "ANIME4K_MODE_A",
                    debandEnabled = true,
                    audioNormEnabled = false,
                    logs =
                        listOf(
                            SessionLogEntry(
                                timestampMs = 1_000L,
                                severity = Severity.Warn,
                                tag = "Mpv",
                                message = "Cache underrun",
                            ),
                        ),
                ),
            )

        assertTrue(report.contains("# Zenith Diagnostic Report"))
        assertTrue(report.contains("0.1.0-alpha.1 (KMP)"))
        assertTrue(report.contains("- Build type: release"))
        assertTrue(report.contains("provider_c, provider_a"))
        assertTrue(report.contains("[Warn] [Mpv] Cache underrun"))
    }
}
