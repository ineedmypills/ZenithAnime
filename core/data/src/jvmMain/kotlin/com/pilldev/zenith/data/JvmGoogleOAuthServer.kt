package com.pilldev.zenith.data

import co.touchlab.kermit.Logger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.ServerSocket

internal class JvmGoogleOAuthServer(
    private val port: Int = 8989,
    private val scope: CoroutineScope,
) {
    private var activeServerSocket: ServerSocket? = null
    private var serverJob: Job? = null

    fun start(onExchangeCode: suspend (String) -> Boolean) {
        stop()
        serverJob =
            scope.launch {
                try {
                    val server = ServerSocket(port)
                    activeServerSocket = server
                    server.soTimeout = 120_000
                    server.use { s ->
                        val clientSocket = s.accept()
                        val reader = BufferedReader(InputStreamReader(clientSocket.getInputStream()))
                        val firstLine = reader.readLine() ?: ""

                        val isError = firstLine.contains("error=")
                        val code =
                            if (!isError && firstLine.contains("code=")) {
                                firstLine.substringAfter("code=").substringBefore(" ").substringBefore("&")
                            } else {
                                null
                            }

                        val success =
                            if (!code.isNullOrBlank()) {
                                onExchangeCode(code)
                            } else {
                                false
                            }

                        val errorMessage =
                            when {
                                success -> null
                                isError -> {
                                    val err = firstLine.substringAfter("error=").substringBefore(" ").substringBefore("&")
                                    "Авторизация отменена пользователем ($err)"
                                }
                                code == null -> "Код авторизации не получен от Google"
                                else -> "Не удалось обменять код авторизации на токен доступа Google Drive"
                            }

                        val html = generateOAuthFeedbackHtml(success = success, errorMessage = errorMessage)
                        val responseBytes = html.toByteArray(Charsets.UTF_8)
                        val headers =
                            "HTTP/1.1 200 OK\r\n" +
                                "Content-Type: text/html; charset=utf-8\r\n" +
                                "Content-Length: ${responseBytes.size}\r\n" +
                                "Connection: close\r\n\r\n"

                        clientSocket.getOutputStream().write(headers.toByteArray(Charsets.US_ASCII))
                        clientSocket.getOutputStream().write(responseBytes)
                        clientSocket.getOutputStream().flush()
                        clientSocket.close()
                    }
                } catch (e: Exception) {
                    Logger.withTag("GoogleOAuthServer").d { "Loopback server finished: ${e.message}" }
                } finally {
                    activeServerSocket = null
                }
            }
    }

    fun stop() {
        try {
            activeServerSocket?.close()
        } catch (_: Exception) {
        }
        activeServerSocket = null
        serverJob?.cancel()
        serverJob = null
    }
}
