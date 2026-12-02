package com.pilldev.zenith.data.network

import io.ktor.http.Headers
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode

public object AntiBotDetector {
    /**
     * Determines whether an HTTP response indicates an anti-bot challenge (such as Cloudflare Turnstile,
     * Cloudflare Managed Challenge, DDoS-Guard verification, or captcha walls).
     */
    public fun isChallenge(
        statusCode: HttpStatusCode,
        headers: Headers,
        bodyPreview: String? = null,
    ): Boolean {
        // Explicit challenge headers
        if (headers["cf-mitigated"] != null || headers["cf-chl-bypass"] != null) {
            return true
        }
        if (headers["x-ddos-guard"] != null || headers["ddos-guard"] != null) {
            return true
        }

        val server = headers[HttpHeaders.Server]?.lowercase() ?: ""
        val isCloudflare = server.contains("cloudflare")
        val isDDoSGuard = server.contains("ddos-guard")

        // 403 or 503 from anti-bot CDNs
        if (statusCode == HttpStatusCode.Forbidden || statusCode == HttpStatusCode.ServiceUnavailable) {
            if (isCloudflare && headers["cf-ray"] != null) {
                return true
            }
            if (isDDoSGuard) {
                return true
            }
        }

        // Body signature checks for challenge HTML
        if (!bodyPreview.isNullOrBlank()) {
            val lower = bodyPreview.lowercase()
            if (lower.contains("just a moment...") ||
                lower.contains("attention required! | cloudflare") ||
                lower.contains("challenges.cloudflare.com") ||
                lower.contains("cf-browser-verification") ||
                lower.contains("ddos-guard") ||
                lower.contains("checking your browser before accessing")
            ) {
                return true
            }
        }

        return false
    }
}
