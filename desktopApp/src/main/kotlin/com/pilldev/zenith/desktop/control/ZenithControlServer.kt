package com.pilldev.zenith.desktop.control

import androidx.compose.ui.awt.ComposeWindow
import co.touchlab.kermit.Logger
import com.pilldev.zenith.desktop.di.DesktopApplicationComponent
import com.pilldev.zenith.domain.repository.AppDispatchers
import com.pilldev.zenith.navigation.RootComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.IOException
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.BindException
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.net.SocketException

/**
 * Embedded local TCP server implementing the Zenith Control Protocol.
 * Binds exclusively to localhost (127.0.0.1) and processes JSON-Lines RPC requests.
 */
public class ZenithControlServer(
    public val requestedPort: Int,
    component: DesktopApplicationComponent,
    private val dispatchers: AppDispatchers,
) {
    private val logger = Logger.withTag("ZenithControlServer")
    private val scope = CoroutineScope(SupervisorJob() + dispatchers.io)

    @Volatile
    private var rootComponent: RootComponent? = null

    @Volatile
    private var window: ComposeWindow? = null

    @Volatile
    private var serverSocket: ServerSocket? = null

    @Volatile
    public var actualPort: Int = requestedPort
        private set

    public val logBuffer: ControlLogBuffer = ControlLogBuffer()

    private var serverJob: Job? = null
    private val methodHandler =
        ControlMethodHandler(
            component = component,
            logBuffer = logBuffer,
            getRootComponent = { rootComponent },
            getWindow = { window },
        )

    public fun attach(
        rootComponent: RootComponent,
        window: ComposeWindow? = null,
    ) {
        this.rootComponent = rootComponent
        this.window = window
        logger.i { "Attached RootComponent and ComposeWindow to Control Server" }
    }

    public fun detach() {
        this.rootComponent = null
        this.window = null
        logger.i { "Detached RootComponent and ComposeWindow from Control Server" }
    }

    public fun start(): Int {
        Logger.addLogWriter(logBuffer)
        val localhost = InetAddress.getByName("127.0.0.1")
        val socket =
            try {
                ServerSocket(requestedPort, 50, localhost)
            } catch (e: BindException) {
                logger.w(e) { "Port $requestedPort is already in use. Falling back to an ephemeral free port." }
                ServerSocket(0, 50, localhost)
            }

        serverSocket = socket
        actualPort = socket.localPort
        logger.i { "Zenith Control Protocol listening on 127.0.0.1:$actualPort" }

        serverJob =
            scope.launch {
                while (isActive) {
                    try {
                        val client = socket.accept()
                        launch { handleClient(client) }
                    } catch (e: SocketException) {
                        if (isActive) {
                            logger.w(e) { "Control Server socket closed" }
                        }
                        break
                    } catch (e: IOException) {
                        logger.e(e) { "Error accepting client connection" }
                    }
                }
            }

        return actualPort
    }

    private suspend fun handleClient(socket: Socket) {
        try {
            socket.use { client ->
                val reader = BufferedReader(InputStreamReader(client.getInputStream(), Charsets.UTF_8))
                val writer = BufferedWriter(OutputStreamWriter(client.getOutputStream(), Charsets.UTF_8))

                while (scope.isActive) {
                    val rawLine = reader.readLine() ?: break
                    if (rawLine.isBlank()) continue

                    val request = ControlProtocolJson.parseRequest(rawLine)
                    val response =
                        if (request != null) {
                            methodHandler.handle(request)
                        } else {
                            ControlResponse.error(0L, "Malformed JSON request frame")
                        }

                    val responseLine = ControlProtocolJson.formatResponse(response)
                    writer.write(responseLine)
                    writer.newLine()
                    writer.flush()
                }
            }
        } catch (e: SocketException) {
            logger.d(e) { "Client closed connection normally" }
        } catch (e: IOException) {
            logger.w(e) { "Client handler disconnected with exception" }
        }
    }

    public fun stop() {
        logger.i { "Stopping Zenith Control Server on port $actualPort" }
        serverJob?.cancel()
        serverJob = null
        runCatching { serverSocket?.close() }.let { }
        serverSocket = null
        scope.cancel()
    }
}
