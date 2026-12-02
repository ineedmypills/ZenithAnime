package com.pilldev.zenith.desktop.control

import com.arkivanov.decompose.DefaultComponentContext
import com.arkivanov.essenty.lifecycle.LifecycleRegistry
import com.arkivanov.essenty.lifecycle.resume
import com.pilldev.zenith.desktop.di.DesktopApplicationComponent
import com.pilldev.zenith.desktop.di.create
import com.pilldev.zenith.navigation.RootComponent
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.Socket
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ZenithControlServerTest {
    private lateinit var component: DesktopApplicationComponent
    private lateinit var rootComponent: RootComponent
    private lateinit var lifecycle: LifecycleRegistry
    private lateinit var server: ZenithControlServer
    private var port: Int = 0

    @BeforeTest
    fun setUp() {
        component = DesktopApplicationComponent::class.create()
        lifecycle = LifecycleRegistry()
        val context = DefaultComponentContext(lifecycle)
        lifecycle.resume()
        rootComponent = component.rootComponentFactory(context) {}
        // Request port 0 to bind to an ephemeral port
        server =
            ZenithControlServer(
                requestedPort = 0,
                component = component,
                dispatchers = component.appDispatchers,
            )
        port = server.start()
        server.attach(rootComponent)
    }

    @AfterTest
    fun tearDown() {
        server.stop()
    }

    private fun sendRpc(requestJson: String): ControlResponse {
        val socket = Socket("127.0.0.1", port)
        socket.use {
            val writer = BufferedWriter(OutputStreamWriter(it.getOutputStream(), Charsets.UTF_8))
            val reader = BufferedReader(InputStreamReader(it.getInputStream(), Charsets.UTF_8))

            writer.write(requestJson)
            writer.newLine()
            writer.flush()

            val responseLine = reader.readLine()
            assertNotNull(responseLine, "Server closed socket without responding")
            val resp = ControlProtocolJson.parseResponse(responseLine)
            assertNotNull(resp, "Failed to parse ControlResponse from $responseLine")
            return resp
        }
    }

    @Test
    fun testPingMethodReturnsPong() {
        val request = """{"id": 1, "method": "app.ping", "params": {}}"""
        val response = sendRpc(request)

        assertEquals(1L, response.id)
        assertNull(response.error)
        assertNotNull(response.result)

        val resultObj = response.result.jsonObject
        assertEquals("ok", resultObj["status"]?.jsonPrimitive?.content)

        val dataObj = resultObj["data"]?.jsonObject
        assertNotNull(dataObj)
        assertEquals(true, dataObj["pong"]?.jsonPrimitive?.booleanOrNull)
    }

    @Test
    fun testStatusMethodReturnsActiveScreenAndTheme() {
        val request = """{"id": 2, "method": "app.status", "params": {}}"""
        val response = sendRpc(request)

        assertEquals(2L, response.id)
        assertNull(response.error)

        val dataObj = response.result
            ?.jsonObject
            ?.get("data")
            ?.jsonObject
        assertNotNull(dataObj)
        assertEquals("Main", dataObj["activeScreen"]?.jsonPrimitive?.content)
        assertEquals("Home", dataObj["activeTab"]?.jsonPrimitive?.content)
        assertNotNull(dataObj["themeMode"]?.jsonPrimitive?.content)
        val activeChild = dataObj["activeChild"]?.jsonObject
        assertNotNull(activeChild)
        assertEquals("Main", activeChild["type"]?.jsonPrimitive?.content)
    }

    @Test
    fun testNavigationLifecycleAcrossRoutes() {
        // Navigate to search tab and verify activeTab
        val searchNav = sendRpc("""{"id": 200, "method": "app.navigate", "params": {"route": "search"}}""")
        assertNull(searchNav.error)
        val searchStatus = sendRpc("""{"id": 201, "method": "app.status", "params": {}}""")
        val searchData = searchStatus.result
            ?.jsonObject
            ?.get("data")
            ?.jsonObject
        assertEquals("Main", searchData?.get("activeScreen")?.jsonPrimitive?.content)
        assertEquals("Search", searchData?.get("activeTab")?.jsonPrimitive?.content)

        // Open and dismiss Command Palette overlay
        val paletteNav = sendRpc("""{"id": 202, "method": "app.navigate", "params": {"route": "commandpalette"}}""")
        assertNull(paletteNav.error)
        val paletteStatus = sendRpc("""{"id": 203, "method": "app.status", "params": {}}""")
        val paletteData = paletteStatus.result
            ?.jsonObject
            ?.get("data")
            ?.jsonObject
        assertEquals("CommandPalette", paletteData?.get("activeOverlay")?.jsonPrimitive?.content)

        val dismissNav = sendRpc("""{"id": 204, "method": "app.navigate", "params": {"route": "dismissoverlay"}}""")
        assertNull(dismissNav.error)
        val afterDismissStatus = sendRpc("""{"id": 205, "method": "app.status", "params": {}}""")
        val afterDismissData = afterDismissStatus.result
            ?.jsonObject
            ?.get("data")
            ?.jsonObject
        assertNull(afterDismissData?.get("activeOverlay"))

        // Navigate to details
        val navRequest = """{"id": 3, "method": "app.navigate", "params": {"route": "details", "args": {"animeId": 54856, "name": "Horimiya"}}}"""
        val navResponse = sendRpc(navRequest)

        assertEquals(3L, navResponse.id)
        assertNull(navResponse.error)

        // Inspect status: screen should now be Details
        val statusRequest = """{"id": 4, "method": "app.status", "params": {}}"""
        val statusResponse = sendRpc(statusRequest)
        val dataObj = statusResponse.result
            ?.jsonObject
            ?.get("data")
            ?.jsonObject
        assertNotNull(dataObj)
        assertEquals("Details", dataObj["activeScreen"]?.jsonPrimitive?.content)

        val animeObj = dataObj["currentAnime"]?.jsonObject
        assertNotNull(animeObj)
        assertEquals(54856, animeObj["id"]?.jsonPrimitive?.intOrNull)

        val detailsChild = dataObj["activeChild"]?.jsonObject
        assertNotNull(detailsChild)
        assertEquals("Details", detailsChild["type"]?.jsonPrimitive?.content)
        assertEquals(54856, detailsChild["id"]?.jsonPrimitive?.intOrNull)

        // Navigate back
        val backRequest = """{"id": 5, "method": "app.navigate", "params": {"route": "back"}}"""
        val backResponse = sendRpc(backRequest)
        assertEquals(5L, backResponse.id)
        assertNull(backResponse.error)

        // Status should be Main again
        val statusAfterBack = sendRpc("""{"id": 6, "method": "app.status", "params": {}}""")
        val afterBackData = statusAfterBack.result
            ?.jsonObject
            ?.get("data")
            ?.jsonObject
        assertEquals("Main", afterBackData?.get("activeScreen")?.jsonPrimitive?.content)
    }

    @Test
    fun testMalformedJsonHandlingDoesNotCrashServer() {
        val malformed = "not valid json at all"
        val response = sendRpc(malformed)

        assertNotNull(response.error)
        assertTrue(response.error.contains("Malformed"))

        // Next valid ping should still work flawlessly
        val pingResponse = sendRpc("""{"id": 99, "method": "app.ping", "params": {}}""")
        assertEquals(99L, pingResponse.id)
        assertNull(pingResponse.error)
    }

    @Test
    fun testUnknownMethodReturnsError() {
        val request = """{"id": 10, "method": "system.reboot", "params": {}}"""
        val response = sendRpc(request)

        assertEquals(10L, response.id)
        assertNotNull(response.error)
        assertTrue(response.error.contains("Unknown method"))
    }

    @Test
    fun testPlayerCommandDispatchesWhenPlayerActiveAndFailsWhenInactive() {
        // When on Main screen, player.command should fail gracefully
        val failResponse = sendRpc("""{"id": 20, "method": "player.command", "params": {"command": "pause"}}""")
        assertEquals(20L, failResponse.id)
        assertNotNull(failResponse.error)
        assertTrue(failResponse.error.contains("Player screen is not currently active"))

        // Navigate to player
        val navRequest = """{"id": 21, "method": "app.navigate", "params": {"route": "player", "args": {"animeId": 54856}}}"""
        val navResponse = sendRpc(navRequest)
        assertEquals(21L, navResponse.id)
        assertNull(navResponse.error)

        // Now player.command should succeed
        val successResponse = sendRpc("""{"id": 22, "method": "player.command", "params": {"command": "pause"}}""")
        assertEquals(22L, successResponse.id)
        assertNull(successResponse.error)
        val dataObj = successResponse.result
            ?.jsonObject
            ?.get("data")
            ?.jsonObject
        assertNotNull(dataObj)
        assertEquals("pause", dataObj["command"]?.jsonPrimitive?.content)

        // Pop back to Main
        sendRpc("""{"id": 23, "method": "app.navigate", "params": {"route": "back"}}""")
    }

    @Test
    fun testWindowNotAttachedReturnsGracefulErrors() {
        val dumpResp = sendRpc("""{"id": 30, "method": "ui.dump_tree", "params": {}}""")
        assertEquals(30L, dumpResp.id)
        assertNotNull(dumpResp.error)
        assertTrue(dumpResp.error.contains("ComposeWindow is not attached"))

        val screenResp = sendRpc("""{"id": 31, "method": "ui.screenshot", "params": {"path": "/tmp/test.png"}}""")
        assertEquals(31L, screenResp.id)
        assertNotNull(screenResp.error)
        assertTrue(screenResp.error.contains("ComposeWindow is not attached"))

        val visualResp =
            sendRpc("""{"id": 32, "method": "ui.assert_visual", "params": {"goldenPath": "/tmp/golden.png"}}""")
        assertEquals(32L, visualResp.id)
        assertNotNull(visualResp.error)
        assertTrue(visualResp.error.contains("ComposeWindow is not attached"))

        val recordResp =
            sendRpc("""{"id": 33, "method": "ui.record_golden", "params": {"goldenPath": "/tmp/golden.png"}}""")
        assertEquals(33L, recordResp.id)
        assertNotNull(recordResp.error)
        assertTrue(recordResp.error.contains("ComposeWindow is not attached"))

        val keyResp = sendRpc("""{"id": 34, "method": "ui.key_press", "params": {"key": "Enter"}}""")
        assertEquals(34L, keyResp.id)
        assertNotNull(keyResp.error)
        assertTrue(keyResp.error.contains("ComposeWindow is not attached"))

        val typeResp = sendRpc("""{"id": 35, "method": "ui.type_text", "params": {"text": "test"}}""")
        assertEquals(35L, typeResp.id)
        assertNotNull(typeResp.error)
        assertTrue(typeResp.error.contains("ComposeWindow is not attached"))

        val resizeResp = sendRpc("""{"id": 36, "method": "window.resize", "params": {"width": 720, "height": 900}}""")
        assertEquals(36L, resizeResp.id)
        assertNotNull(resizeResp.error)
        assertTrue(resizeResp.error.contains("ComposeWindow is not attached"))
    }

    @Test
    fun testRepoRpcMethodsValidateParametersInsteadOfReturningUnknownMethod() {
        val addMissingResp = sendRpc("""{"id": 50, "method": "repo.add", "params": {}}""")
        assertEquals(50L, addMissingResp.id)
        assertNotNull(addMissingResp.error)
        assertTrue(addMissingResp.error.contains("Missing 'url'"))

        val fetchMissingResp = sendRpc("""{"id": 51, "method": "repo.fetch", "params": {}}""")
        assertEquals(51L, fetchMissingResp.id)
        assertNotNull(fetchMissingResp.error)
        assertTrue(fetchMissingResp.error.contains("Missing 'url'"))

        val resizeInvalidJson = """{"id": 52, "method": "window.resize", "params": {"width": 100, "height": 900}}"""
        val resizeInvalidResp = sendRpc(resizeInvalidJson)
        assertEquals(52L, resizeInvalidResp.id)
        assertNotNull(resizeInvalidResp.error)
        assertTrue(resizeInvalidResp.error.contains("Invalid 'width'"))
    }

    @Test
    fun testLogsMethodCapturesAndReturnsLogs() {
        co.touchlab.kermit.Logger
            .withTag("TestTag")
            .i { "Sample log message for verification" }

        val resp = sendRpc("""{"id": 36, "method": "app.logs", "params": {"tag": "TestTag"}}""")
        assertEquals(36L, resp.id)
        assertNull(resp.error)
        val data = checkNotNull(
            resp.result
                ?.jsonObject
                ?.get("data")
                ?.jsonObject
        )
        val count = data["count"]?.jsonPrimitive?.intOrNull
        assertNotNull(count)
        assertTrue(count >= 1)
    }

    @Test
    fun testPlayerStatusReturnsErrorWhenPlayerInactiveAndStateWhenActive() {
        // When on main screen, player is inactive
        val inactiveResp = sendRpc("""{"id": 37, "method": "player.status", "params": {}}""")
        assertEquals(37L, inactiveResp.id)
        assertNotNull(inactiveResp.error)
        assertTrue(inactiveResp.error.contains("Player screen is not currently active"))

        // Navigate to player
        val navResp =
            sendRpc("""{"id": 38, "method": "app.navigate", "params": {"route": "player", "args": {"isTestMode": true}}}""")
        assertEquals(38L, navResp.id)
        assertNull(navResp.error)

        // Now player is active
        val activeResp = sendRpc("""{"id": 39, "method": "player.status", "params": {}}""")
        assertEquals(39L, activeResp.id)
        assertNull(activeResp.error)
        val data = checkNotNull(
            activeResp.result
                ?.jsonObject
                ?.get("data")
                ?.jsonObject
        )
        assertNotNull(data["playbackState"])
        assertNotNull(data["isPlaying"])
        assertNotNull(data["stats"])
    }

    @Test
    fun testProviderResolveWithUnregisteredProviderReturnsError() {
        val resolveRequest =
            """{"id": 40, "method": "provider.resolve", "params": {"providerId": "nonexistent_provider", "animeId": 54856}}"""
        val resolveResp = sendRpc(resolveRequest)
        assertEquals(40L, resolveResp.id)
        assertNotNull(resolveResp.error)
        assertTrue(resolveResp.error.contains("Media provider 'nonexistent_provider' not registered"))
    }

    @Test
    fun testPortConflictFallsBackGracefully() {
        // Create second server requesting the same already bound port
        val secondServer = ZenithControlServer(
            requestedPort = port,
            component = component,
            dispatchers = component.appDispatchers,
        )
        try {
            val secondPort = secondServer.start()
            assertTrue(secondPort > 0, "Second server should bind to ephemeral free port")
            assertTrue(secondPort != port, "Second server should get a distinct port")
        } finally {
            secondServer.stop()
        }
    }
}
