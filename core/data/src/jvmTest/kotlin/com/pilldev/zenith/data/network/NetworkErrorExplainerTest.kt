package com.pilldev.zenith.data.network

import io.ktor.client.network.sockets.ConnectTimeoutException
import io.ktor.client.network.sockets.SocketTimeoutException
import io.ktor.client.plugins.HttpRequestTimeoutException
import kotlinx.serialization.SerializationException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import java.net.ConnectException
import java.net.UnknownHostException
import javax.net.ssl.SSLHandshakeException

class NetworkErrorExplainerTest {
    @Test
    fun explainHttpStatus_allStandardStatuses_returnClearRussianDescriptions() {
        assertEquals("Не авторизован (HTTP 401: требуется или устарел API-токен)", NetworkErrorExplainer.explainHttpStatus(401))
        assertEquals("Доступ запрещен (HTTP 403: недействительный токен или блокировка)", NetworkErrorExplainer.explainHttpStatus(403))
        assertEquals("Ресурс не найден (HTTP 404 Not Found)", NetworkErrorExplainer.explainHttpStatus(404))
        assertEquals("Превышен лимит запросов (HTTP 429 Too Many Requests)", NetworkErrorExplainer.explainHttpStatus(429))
        assertEquals("Внутренняя ошибка сервера (HTTP 500 Internal Server Error)", NetworkErrorExplainer.explainHttpStatus(500))
        assertEquals("Ошибочный шлюз (HTTP 502 Bad Gateway / Cloudflare)", NetworkErrorExplainer.explainHttpStatus(502))
        assertEquals("Сервис временно недоступен (HTTP 503 Service Unavailable)", NetworkErrorExplainer.explainHttpStatus(503))
        assertEquals("Таймаут шлюза (HTTP 504 Gateway Timeout)", NetworkErrorExplainer.explainHttpStatus(504))
        assertEquals("HTTP 418 I'm a teapot", NetworkErrorExplainer.explainHttpStatus(418, "I'm a teapot"))
        assertEquals("HTTP 499", NetworkErrorExplainer.explainHttpStatus(499, null))
    }

    @Test
    fun explain_nullThrowable_returnsUnknownError() {
        assertEquals("Неизвестная ошибка", NetworkErrorExplainer.explain(null))
    }

    @Test
    fun explain_timeoutExceptions_returnTimeoutMessage() {
        val socketTimeout = SocketTimeoutException("Read timed out")
        val connectTimeout = ConnectTimeoutException("Connect timed out")
        val requestTimeout = HttpRequestTimeoutException("url", 5000L)

        assertEquals("Таймаут соединения (сервер не ответил вовремя)", NetworkErrorExplainer.explain(socketTimeout))
        assertEquals("Таймаут соединения (сервер не ответил вовремя)", NetworkErrorExplainer.explain(connectTimeout))
        assertEquals("Таймаут соединения (сервер не ответил вовремя)", NetworkErrorExplainer.explain(requestTimeout))
    }

    @Test
    fun explain_dnsAndHostExceptions_returnDnsMessage() {
        val unknownHost = UnknownHostException("api.example.com")
        assertEquals("Ошибка DNS (домен недоступен или заблокирован)", NetworkErrorExplainer.explain(unknownHost))
    }

    @Test
    fun explain_sslExceptions_returnSslMessage() {
        val sslException = SSLHandshakeException("Certificate validation failed")
        assertEquals("Ошибка SSL-сертификата (сбой защищенного соединения)", NetworkErrorExplainer.explain(sslException))
    }

    @Test
    fun explain_connectionRefusedAndReset_returnAppropriateMessage() {
        val connectException = ConnectException("Connection refused")
        assertEquals("Сервер недоступен (отказ в подключении)", NetworkErrorExplainer.explain(connectException))

        val resetIoException = IOException("Connection reset by peer")
        assertEquals("Блокировка провайдером (соединение сброшено)", NetworkErrorExplainer.explain(resetIoException))
    }

    @Test
    fun explain_serializationException_returnsFormatError() {
        val serializationException = SerializationException("Unexpected JSON token at offset 12")
        assertEquals("Некорректный формат ответа (ошибка десериализации JSON)", NetworkErrorExplainer.explain(serializationException))
    }

    @Test
    fun explain_cloudflareAndCaptchaKeywords_returnCloudflareMessage() {
        val cloudflareException = RuntimeException("Cloudflare challenge requested for this IP")
        assertEquals("Защита Cloudflare / требование проверки (DDoS challenge)", NetworkErrorExplainer.explain(cloudflareException))

        val captchaException = RuntimeException("recaptcha challenge verification required")
        assertEquals("Защита Cloudflare / требование проверки (DDoS challenge)", NetworkErrorExplainer.explain(captchaException))
    }

    @Test
    fun explain_cipherAndDecryptionFailure_returnsDecryptionMessage() {
        val cipherException = RuntimeException("ProviderA decipher failed to extract video url")
        assertEquals("Сбой расшифровки медиа-потока", NetworkErrorExplainer.explain(cipherException))
    }

    @Test
    fun explain_genericExceptionWithMessage_returnsPrefixedMessage() {
        val generic = IllegalStateException("Custom player error")
        assertEquals("Custom player error", NetworkErrorExplainer.explain(generic))
    }

    @Test
    fun booleanHelpers_correctlyClassifyErrors() {
        assertTrue(NetworkErrorExplainer.isRateLimit(RuntimeException("HTTP 429 Too Many Requests")))
        assertTrue(NetworkErrorExplainer.isRateLimit(RuntimeException("429 error")))
        assertFalse(NetworkErrorExplainer.isRateLimit(RuntimeException("Other error")))

        assertTrue(NetworkErrorExplainer.isAuthError(RuntimeException("401 Unauthorized")))
        assertTrue(NetworkErrorExplainer.isAuthError(RuntimeException("403 Forbidden")))
        assertTrue(NetworkErrorExplainer.isAuthError(RuntimeException("Invalid token or credentials")))
        assertFalse(NetworkErrorExplainer.isAuthError(RuntimeException("Timeout")))

        assertTrue(NetworkErrorExplainer.isConnectionError(UnknownHostException()))
        assertTrue(NetworkErrorExplainer.isConnectionError(SocketTimeoutException("timeout")))
        assertTrue(NetworkErrorExplainer.isConnectionError(ConnectException()))
        assertFalse(NetworkErrorExplainer.isConnectionError(SerializationException("json")))
    }
}
