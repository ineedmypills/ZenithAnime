package com.pilldev.zenith.desktop.control

import androidx.compose.ui.awt.ComposeWindow
import com.pilldev.zenith.desktop.di.DesktopApplicationComponent
import com.pilldev.zenith.domain.repository.AppDispatchers
import com.pilldev.zenith.domain.repository.ProviderRegistry
import com.pilldev.zenith.navigation.RootComponent
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonObjectBuilder
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import javax.swing.SwingUtilities

/**
 * Handles incoming RPC method calls for the Zenith Control Protocol.
 */
public class ControlMethodHandler internal constructor(
    providerRegistry: ProviderRegistry,
    private val providerManager: ControlProviderManager,
    dispatchers: AppDispatchers,
    private val getThemeModeName: () -> String,
    private val logBuffer: ControlLogBuffer = ControlLogBuffer(),
    private val getRootComponent: () -> RootComponent?,
    private val getWindow: () -> ComposeWindow?,
) {
    public constructor(
        component: DesktopApplicationComponent,
        logBuffer: ControlLogBuffer = ControlLogBuffer(),
        getRootComponent: () -> RootComponent?,
        getWindow: () -> ComposeWindow?,
    ) : this(
        providerRegistry = component.providerRegistry,
        providerManager = ControlProviderManager(component),
        dispatchers = component.appDispatchers,
        getThemeModeName = { component.themeManager.themeMode.value.name },
        logBuffer = logBuffer,
        getRootComponent = getRootComponent,
        getWindow = getWindow,
    )

    private val providerResolver = ControlProviderResolver(providerRegistry)
    private val navigationHandler = ControlNavigationHandler(getRootComponent, dispatchers)
    private val visualHandler = ControlVisualMethodHandler(getWindow)
    private val uiHandler = ControlUiMethodHandler(getWindow)
    private val playerHandler = ControlPlayerMethodHandler(getRootComponent)

    public suspend fun handle(request: ControlRequest): ControlResponse =
        try {
            when (request.method) {
                "app.ping" -> ControlResponse.success(request.id, handlePing())
                "app.status" -> ControlResponse.success(request.id, handleStatus())
                "app.logs" -> ControlResponse.success(request.id, handleLogs(request.params))
                "app.navigate" -> ControlResponse.success(request.id, navigationHandler.handle(request.params))
                "ui.dump_tree" -> ControlResponse.success(request.id, uiHandler.handleDumpTree(request.params))
                "ui.click" -> ControlResponse.success(request.id, uiHandler.handleClick(request.params))
                "ui.key_press" -> ControlResponse.success(request.id, uiHandler.handleKeyPress(request.params))
                "ui.type_text" -> ControlResponse.success(request.id, uiHandler.handleTypeText(request.params))
                "ui.screenshot" -> ControlResponse.success(request.id, visualHandler.handleScreenshot(request.params))
                "ui.assert_visual" -> ControlResponse.success(request.id, visualHandler.handleAssertVisual(request.params))
                "ui.record_golden" -> ControlResponse.success(request.id, visualHandler.handleRecordGolden(request.params))
                "window.resize" -> ControlResponse.success(request.id, handleWindowResize(request.params))
                "player.status" -> ControlResponse.success(request.id, playerHandler.handlePlayerStatus())
                "player.command" -> ControlResponse.success(request.id, playerHandler.handlePlayerCommand(request.params))
                "player.select_translation" -> ControlResponse.success(request.id, playerHandler.handleSelectTranslation(request.params))
                "player.set_quality" -> ControlResponse.success(request.id, playerHandler.handleSetQuality(request.params))
                "player.set_shader" -> ControlResponse.success(request.id, playerHandler.handleSetShader(request.params))
                "player.skip" -> ControlResponse.success(request.id, playerHandler.handleSkip(request.params))
                "provider.list" -> ControlResponse.success(request.id, providerManager.list())
                "provider.test" -> ControlResponse.success(request.id, providerManager.test(request.params))
                "provider.install" -> ControlResponse.success(request.id, providerManager.install(request.params))
                "provider.list_repos", "repo.list" -> ControlResponse.success(request.id, providerManager.listRepos())
                "provider.add_repo", "repo.add" -> ControlResponse.success(request.id, providerManager.addRepo(request.params))
                "provider.fetch_catalog", "repo.fetch" -> ControlResponse.success(request.id, providerManager.fetchCatalog(request.params))
                "provider.resolve" -> ControlResponse.success(request.id, providerResolver.resolve(request.params))
                else -> ControlResponse.error(request.id, "Unknown method: '${request.method}'")
            }
        } catch (e: CancellationException) {
            throw e
        } catch (rpcException: Exception) {
            co.touchlab.kermit.Logger
                .withTag("ControlMethodHandler")
                .e(rpcException) { "Error executing ${request.method}" }
            ControlResponse.error(request.id, rpcException.message ?: "Internal execution error")
        }

    private fun handlePing(): JsonObject = buildJsonObject { put("pong", JsonPrimitive(true)) }

    private fun handleStatus(): JsonObject {
        val screenState = resolveActiveScreenState(getRootComponent())
        val window = getWindow()
        return buildJsonObject {
            put("version", JsonPrimitive("0.1.0"))
            put("platform", JsonPrimitive("JVM Desktop"))
            put("activeScreen", JsonPrimitive(screenState.screenName))
            screenState.activeTab?.let { put("activeTab", JsonPrimitive(it)) }
            screenState.activeOverlay?.let { put("activeOverlay", JsonPrimitive(it)) }
            put("themeMode", JsonPrimitive(getThemeModeName()))
            appendWindowStatus(window)
            buildActiveAnimeJson(screenState.activeChild)?.let {
                put("currentAnime", it)
                put("activeAnime", it)
            }
            screenState.activeChild?.let { child ->
                put("activeChild", buildActiveChildJson(child, screenState.activeTab))
            }
        }
    }

    private fun resolveActiveScreenState(root: RootComponent?): ActiveScreenState {
        val activeChild = root
            ?.childStack
            ?.value
            ?.active
            ?.instance
        val screenName = activeChild?.let { it::class.simpleName } ?: "Unknown"
        val activeTab =
            (activeChild as? RootComponent.Child.Main)
                ?.component
                ?.childStack
                ?.value
                ?.active
                ?.instance
                ?.let { it::class.simpleName }
        val activeOverlay = root
            ?.overlaySlot
            ?.value
            ?.child
            ?.instance
            ?.let { it::class.simpleName }
        return ActiveScreenState(
            activeChild = activeChild,
            screenName = screenName,
            activeTab = activeTab,
            activeOverlay = activeOverlay,
        )
    }

    private fun JsonObjectBuilder.appendWindowStatus(window: ComposeWindow?) {
        put("windowVisible", JsonPrimitive(window?.isVisible == true))
        if (window != null) {
            appendWindowBounds(
                x = window.x,
                y = window.y,
                width = window.width,
                height = window.height,
            )
        }
    }

    private suspend fun handleWindowResize(params: JsonObject): JsonObject {
        val width = requireDimensionParam(params, "width")
        val height = requireDimensionParam(params, "height")
        val window = checkNotNull(getWindow()) { "ComposeWindow is not attached" }
        val bounds = resizeWindowOnEdt(window, width, height)
        return buildJsonObject {
            put("resized", JsonPrimitive(true))
            appendWindowBounds(
                x = bounds.x,
                y = bounds.y,
                width = bounds.width,
                height = bounds.height,
            )
        }
    }

    private fun requireDimensionParam(
        params: JsonObject,
        key: String,
    ): Int {
        val value = requireIntParam(params, key)
        require(value in MIN_WINDOW_SIZE..MAX_WINDOW_SIZE) {
            "Invalid '$key': $value (expected $MIN_WINDOW_SIZE..$MAX_WINDOW_SIZE)"
        }
        return value
    }

    private suspend fun resizeWindowOnEdt(
        window: ComposeWindow,
        width: Int,
        height: Int,
    ): WindowBounds {
        if (SwingUtilities.isEventDispatchThread()) {
            return applyWindowResize(window, width, height)
        }
        val deferred = CompletableDeferred<WindowBounds>()
        SwingUtilities.invokeLater {
            try {
                deferred.complete(applyWindowResize(window, width, height))
            } catch (e: CancellationException) {
                deferred.cancel(e)
            } catch (e: IllegalArgumentException) {
                deferred.completeExceptionally(e)
            } catch (e: IllegalStateException) {
                deferred.completeExceptionally(e)
            } catch (e: SecurityException) {
                deferred.completeExceptionally(e)
            }
        }
        return deferred.await()
    }

    private fun applyWindowResize(
        window: ComposeWindow,
        width: Int,
        height: Int,
    ): WindowBounds {
        window.setSize(width, height)
        window.validate()
        return WindowBounds(
            x = window.x,
            y = window.y,
            width = window.width,
            height = window.height,
        )
    }

    private fun requireIntParam(
        params: JsonObject,
        key: String,
    ): Int =
        requireNotNull((params[key] as? JsonPrimitive)?.takeIf { !it.isString }?.intOrNull) {
            "Missing or invalid '$key'"
        }

    private fun JsonObjectBuilder.appendWindowBounds(
        x: Int,
        y: Int,
        width: Int,
        height: Int,
    ) {
        put("windowWidth", JsonPrimitive(width))
        put("windowHeight", JsonPrimitive(height))
        put("windowX", JsonPrimitive(x))
        put("windowY", JsonPrimitive(y))
        put(
            "windowBounds",
            buildJsonObject {
                put("x", JsonPrimitive(x))
                put("y", JsonPrimitive(y))
                put("width", JsonPrimitive(width))
                put("height", JsonPrimitive(height))
            },
        )
    }

    private fun buildActiveChildJson(
        activeChild: RootComponent.Child,
        activeTab: String?,
    ): JsonObject =
        buildJsonObject {
            put("type", JsonPrimitive(activeChild::class.simpleName ?: "Unknown"))
            when (activeChild) {
                is RootComponent.Child.Main -> {
                    if (activeTab != null) {
                        put("tab", JsonPrimitive(activeTab))
                    }
                }
                is RootComponent.Child.Details -> {
                    put("id", JsonPrimitive(activeChild.anime.id))
                    put("name", JsonPrimitive(activeChild.anime.name))
                }
                is RootComponent.Child.Player -> {
                    put("id", JsonPrimitive(activeChild.anime.id))
                    put("name", JsonPrimitive(activeChild.anime.name))
                    put("episode", JsonPrimitive(activeChild.episodeNumber))
                    put("isTestMode", JsonPrimitive(activeChild.isTestMode))
                }
                is RootComponent.Child.ProviderSettings -> {
                    put("providerId", JsonPrimitive(activeChild.providerId))
                }
                is RootComponent.Child.Character -> {
                    put("characterId", JsonPrimitive(activeChild.characterId))
                }
                is RootComponent.Child.Person -> {
                    put("personId", JsonPrimitive(activeChild.personId))
                }
                is RootComponent.Child.Manga -> {
                    put("mangaId", JsonPrimitive(activeChild.mangaId))
                }
                else -> Unit
            }
        }

    private fun buildActiveAnimeJson(activeChild: RootComponent.Child?): JsonObject? =
        when (activeChild) {
            is RootComponent.Child.Details ->
                buildJsonObject {
                    put("id", JsonPrimitive(activeChild.anime.id))
                    put("name", JsonPrimitive(activeChild.anime.name))
                }
            is RootComponent.Child.Player ->
                buildJsonObject {
                    put("id", JsonPrimitive(activeChild.anime.id))
                    put("name", JsonPrimitive(activeChild.anime.name))
                    put("episode", JsonPrimitive(activeChild.episodeNumber))
                    put("isTestMode", JsonPrimitive(activeChild.isTestMode))
                }
            else -> null
        }

    private fun handleLogs(params: JsonObject): JsonObject {
        val tag = params["tag"]?.jsonPrimitive?.content
        val minSeverity = params["minSeverity"]?.jsonPrimitive?.content
        val limit = params["limit"]?.jsonPrimitive?.intOrNull ?: 100
        val sinceMs = params["since"]?.jsonPrimitive?.longOrNull ?: 0L
        val logs = logBuffer.query(tag = tag, minSeverityName = minSeverity, limit = limit, sinceMs = sinceMs)
        return buildJsonObject {
            put("count", JsonPrimitive(logs.size))
            put("logs", logs)
        }
    }
}

private data class ActiveScreenState(
    val activeChild: RootComponent.Child?,
    val screenName: String,
    val activeTab: String?,
    val activeOverlay: String?,
)

private data class WindowBounds(
    val x: Int,
    val y: Int,
    val width: Int,
    val height: Int,
)

private const val MIN_WINDOW_SIZE = 320
private const val MAX_WINDOW_SIZE = 3840
