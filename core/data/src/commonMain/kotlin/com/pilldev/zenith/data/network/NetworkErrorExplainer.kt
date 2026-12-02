package com.pilldev.zenith.data.network

/**
 * Lightweight error diagnostic helper for classifying network, HTTP, scraper, and media resolution errors.
 * Provides clear human-readable explanations in Russian for debugging and UI diagnostics.
 */
public object NetworkErrorExplainer {
    public fun explain(throwable: Throwable?): String {
        if (throwable == null) return "Неизвестная ошибка"
        val msg = throwable.message.orEmpty()
        val className = throwable::class.simpleName.orEmpty()

        return when {
            // DNS errors
            className.contains("UnresolvedAddress") ||
                className.contains("UnknownHost") ||
                msg.contains("UnresolvedAddress", ignoreCase = true) ||
                msg.contains("UnknownHost", ignoreCase = true) ||
                msg.contains("No address associated with hostname", ignoreCase = true) ->
                "Ошибка DNS (домен недоступен или заблокирован)"

            // SSL/TLS errors
            className.contains("SSL") ||
                className.contains("CertPath") ||
                className.contains("Certificate") ||
                msg.contains("SSL", ignoreCase = true) ||
                msg.contains("CertPathValidator", ignoreCase = true) ||
                msg.contains("CertificateExpired", ignoreCase = true) ||
                msg.contains("Handshake", ignoreCase = true) ->
                "Ошибка SSL-сертификата (сбой защищенного соединения)"

            // Connection reset / ISP throttling / TCP RST
            msg.contains("Connection reset", ignoreCase = true) ||
                msg.contains("SocketException", ignoreCase = true) ||
                msg.contains("Broken pipe", ignoreCase = true) ||
                msg.contains("Software caused connection abort", ignoreCase = true) ->
                "Блокировка провайдером (соединение сброшено)"

            // Connection refused
            className.contains("ConnectException") ||
                msg.contains("Connection refused", ignoreCase = true) ||
                msg.contains("refused", ignoreCase = true) ||
                msg.contains("отказано", ignoreCase = true) ->
                "Сервер недоступен (отказ в подключении)"

            // Timeouts
            className.contains("Timeout") ||
                msg.contains("Timeout", ignoreCase = true) ||
                msg.contains("timed out", ignoreCase = true) ||
                msg.contains("HttpRequestTimeoutException", ignoreCase = true) ||
                msg.contains("SocketTimeoutException", ignoreCase = true) ->
                "Таймаут соединения (сервер не ответил вовремя)"

            // Cloudflare / Anti-bot
            msg.contains("cloudflare", ignoreCase = true) ||
                msg.contains("challenge", ignoreCase = true) ||
                msg.contains("cf-ray", ignoreCase = true) ||
                msg.contains("1020", ignoreCase = true) ||
                msg.contains("ddos", ignoreCase = true) ->
                "Защита Cloudflare / требование проверки (DDoS challenge)"

            // HTTP 401 / 403
            msg.contains("401") ||
                msg.contains("403") ||
                msg.contains("Unauthorized", ignoreCase = true) ||
                msg.contains("Forbidden", ignoreCase = true) ||
                (msg.contains("token", ignoreCase = true) && msg.contains("invalid", ignoreCase = true)) ->
                "Ошибка авторизации (недействительный или просроченный API-токен)"

            // HTTP 429
            msg.contains("429") || msg.contains("Too Many Requests", ignoreCase = true) ->
                "Превышен лимит запросов (Rate Limit 429)"

            // HTTP 404 / 410
            msg.contains("404") || msg.contains("410") || msg.contains("Not Found", ignoreCase = true) ->
                "Эндпоинт или видеопоток не найден (404)"

            // HTTP 5xx
            msg.contains("500") ||
                msg.contains("502") ||
                msg.contains("503") ||
                msg.contains("504") ||
                msg.contains("Bad Gateway", ignoreCase = true) ||
                msg.contains("Service Unavailable", ignoreCase = true) ||
                msg.contains("Gateway Timeout", ignoreCase = true) ->
                "Сбой на стороне сервера (HTTP 5xx)"

            // JSON / Serialization errors
            className.contains("Serialization") ||
                msg.contains("SerializationException", ignoreCase = true) ||
                msg.contains("NoTransformationFound", ignoreCase = true) ||
                msg.contains("JSON", ignoreCase = true) ||
                msg.contains("Field '", ignoreCase = true) ->
                "Некорректный формат ответа (ошибка десериализации JSON)"

            // Cipher / Decryption error
            msg.contains("cipher", ignoreCase = true) ||
                msg.contains("decrypt", ignoreCase = true) ||
                msg.contains("decode", ignoreCase = true) ->
                "Сбой расшифровки медиа-потока"

            // Fallback: first non-blank line of message capped to 60 chars
            else -> {
                val line = msg
                    .lines()
                    .firstOrNull { it.isNotBlank() }
                    ?.take(60)
                    ?.trim()
                if (!line.isNullOrBlank()) line else "Ошибка сетевого запроса (${className.ifBlank { "Exception" }})"
            }
        }
    }

    public fun explainHttpStatus(
        statusCode: Int,
        statusText: String? = null
    ): String =
        when (statusCode) {
            in 200..299 -> "Успешно (HTTP $statusCode)"
            in 300..399 -> "Перенаправление (HTTP $statusCode)"
            400 -> "Некорректный запрос (HTTP 400 Bad Request)"
            401 -> "Не авторизован (HTTP 401: требуется или устарел API-токен)"
            403 -> "Доступ запрещен (HTTP 403: недействительный токен или блокировка)"
            404 -> "Ресурс не найден (HTTP 404 Not Found)"
            408 -> "Таймаут запроса (HTTP 408 Request Timeout)"
            410 -> "Ресурс удален навсегда (HTTP 410 Gone)"
            429 -> "Превышен лимит запросов (HTTP 429 Too Many Requests)"
            500 -> "Внутренняя ошибка сервера (HTTP 500 Internal Server Error)"
            502 -> "Ошибочный шлюз (HTTP 502 Bad Gateway / Cloudflare)"
            503 -> "Сервис временно недоступен (HTTP 503 Service Unavailable)"
            504 -> "Таймаут шлюза (HTTP 504 Gateway Timeout)"
            else -> "HTTP $statusCode ${statusText.orEmpty()}".trim()
        }

    public fun isAuthError(throwable: Throwable?): Boolean {
        val msg = throwable?.message.orEmpty()
        return msg.contains("401") ||
            msg.contains("403") ||
            msg.contains("Unauthorized", ignoreCase = true) ||
            msg.contains("Forbidden", ignoreCase = true) ||
            msg.contains("token", ignoreCase = true)
    }

    public fun isRateLimit(throwable: Throwable?): Boolean {
        val msg = throwable?.message.orEmpty()
        return msg.contains("429") || msg.contains("Too Many Requests", ignoreCase = true)
    }

    public fun isConnectionError(throwable: Throwable?): Boolean {
        if (throwable == null) return false
        val msg = throwable.message.orEmpty()
        val className = throwable::class.simpleName.orEmpty()
        return className.contains("Connect") ||
            className.contains("UnknownHost") ||
            className.contains("Timeout") ||
            msg.contains("reset", ignoreCase = true) ||
            msg.contains("refused", ignoreCase = true)
    }
}
