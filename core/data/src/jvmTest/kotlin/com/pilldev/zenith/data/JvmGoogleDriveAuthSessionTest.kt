package com.pilldev.zenith.data

import com.pilldev.zenith.data.local.ZenithDatabase
import com.pilldev.zenith.data.local.createInMemoryTestDatabase
import com.pilldev.zenith.domain.repository.AppDispatchers
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class JvmGoogleDriveAuthSessionTest {
    private val json =
        Json {
            ignoreUnknownKeys = true
            isLenient = true
        }

    private val testAppDispatchers =
        object : AppDispatchers {
            override val main = Dispatchers.Unconfined
            override val io = Dispatchers.IO
            override val default = Dispatchers.Default
            override val unconfined = Dispatchers.Unconfined
        }

    private lateinit var authManager: AuthManager
    private lateinit var database: ZenithDatabase
    private val platformContext = DesktopPlatformContext()

    @Before
    fun setup() {
        database = createInMemoryTestDatabase()
        val settingsDao = database.settingsDao()
        authManager = AuthManager(settingsDao)
    }

    @After
    fun tearDown() {
        database.close()
        System.clearProperty("zenith.google.client_id")
    }

    @Test
    fun getAuthorizationRequestIntent_containsMandatoryOAuthParameters() {
        val httpClient =
            HttpClient(MockEngine { respond("", HttpStatusCode.OK) }) {
                install(ContentNegotiation) { json(json) }
            }
        val session = JvmGoogleDriveAuthSession(platformContext, httpClient, authManager, testAppDispatchers)
        try {
            val rawUrl = session.getAuthorizationRequestUrl()
            assertNotNull(rawUrl)
            val url = requireNotNull(rawUrl)
            assertTrue(url.startsWith("https://accounts.google.com/o/oauth2/v2/auth?"))
            assertTrue(url.contains("response_type=code"))
            assertTrue(url.contains("redirect_uri=http%3A%2F%2F127.0.0.1%3A8989%2Foauth2redirect"))
            assertTrue(url.contains("access_type=offline"))
            assertTrue(url.contains("prompt=consent"))
            assertTrue(url.contains("code_challenge="))
            assertTrue(url.contains("code_challenge_method=S256"))
        } finally {
            session.stopServer()
        }
    }

    @Test
    fun pkce_verifierAndChallenge_generateConsistentOutput() {
        val verifier = JvmGoogleDrivePkce.generateVerifier()
        assertTrue(verifier.length >= 43)
        val challenge1 = JvmGoogleDrivePkce.computeChallenge(verifier)
        val challenge2 = JvmGoogleDrivePkce.computeChallenge(verifier)
        assertEquals(challenge1, challenge2)
        assertFalse(challenge1.contains("="))
        assertFalse(challenge1.contains("/"))
        assertFalse(challenge1.contains("+"))
    }

    @Test
    fun generateOAuthFeedbackHtml_generatesExpectedContent() {
        val successHtml = generateOAuthFeedbackHtml(success = true)
        assertTrue(successHtml.contains("Вход выполнен успешно"))
        assertTrue(successHtml.contains("Google Drive подключен"))
        assertTrue(successHtml.contains("Закрыть вкладку"))
        assertTrue(successHtml.contains("anime-zenith.vercel.app"))

        val errorHtml = generateOAuthFeedbackHtml(success = false, errorMessage = "Специфическая ошибка Google")
        assertTrue(errorHtml.contains("Ошибка авторизации"))
        assertTrue(errorHtml.contains("Специфическая ошибка Google"))
        assertTrue(errorHtml.contains("Закрыть окно"))
    }

    @Test
    fun getAuthorizationRequestUrl_usesCustomSystemPropertyClientId_whenSpecified() {
        System.setProperty("zenith.google.client_id", "custom-desktop-client-id.apps.googleusercontent.com")
        val httpClient =
            HttpClient(MockEngine { respond("", HttpStatusCode.OK) }) {
                install(ContentNegotiation) { json(json) }
            }
        val session = JvmGoogleDriveAuthSession(platformContext, httpClient, authManager, testAppDispatchers)
        try {
            val rawUrl = session.getAuthorizationRequestUrl()
            assertNotNull(rawUrl)
            val url = requireNotNull(rawUrl)
            assertTrue(url.contains("client_id=custom-desktop-client-id.apps.googleusercontent.com"))
        } finally {
            session.stopServer()
        }
    }

    @Test
    fun handleAuthorizationResponse_exchangesCodeAndStoresTokensAndUserInfo() =
        runTest {
            val tokenJson =
                """{"access_token":"mock_access_123","expires_in":3600,"refresh_token":"mock_refresh_123","token_type":"Bearer"}"""
            val userInfoJson =
                """{"email":"user@gmail.com","name":"Zenith User","picture":"https://example.com/avatar.png"}"""

            val mockEngine =
                MockEngine { request ->
                    when {
                        request.url.encodedPath.contains("token") -> {
                            respond(
                                content = tokenJson,
                                status = HttpStatusCode.OK,
                                headers = headersOf(HttpHeaders.ContentType, "application/json"),
                            )
                        }
                        request.url.encodedPath.contains("userinfo") -> {
                            respond(
                                content = userInfoJson,
                                status = HttpStatusCode.OK,
                                headers = headersOf(HttpHeaders.ContentType, "application/json"),
                            )
                        }
                        else -> respond("", HttpStatusCode.NotFound)
                    }
                }

            val httpClient =
                HttpClient(mockEngine) {
                    install(ContentNegotiation) { json(json) }
                }
            val session = JvmGoogleDriveAuthSession(platformContext, httpClient, authManager, testAppDispatchers)

            val success = session.handleAuthorizationResponse("http://127.0.0.1:8989/oauth2redirect?code=sample_auth_code_xyz")
            assertTrue(success)
            assertTrue(session.authState.first())
            assertTrue(authManager.isGoogleLoggedIn())
            assertEquals("Zenith User", authManager.getGoogleName())
            assertEquals("https://example.com/avatar.png", authManager.getGoogleAvatar())
            assertEquals("mock_access_123", session.getValidAccessToken())
        }

    @Test
    fun handleAuthorizationResponse_returnsFalse_withoutCrashingOnMissingField_whenGoogleReturnsError() =
        runTest {
            val mockEngine =
                MockEngine { _ ->
                    respond(
                        content = """{"error":"invalid_request","error_description":"client_secret is missing."}""",
                        status = HttpStatusCode.BadRequest,
                        headers = headersOf(HttpHeaders.ContentType, "application/json"),
                    )
                }

            val httpClient =
                HttpClient(mockEngine) {
                    install(ContentNegotiation) { json(json) }
                }
            val session = JvmGoogleDriveAuthSession(platformContext, httpClient, authManager, testAppDispatchers)

            val success = session.handleAuthorizationResponse("sample_auth_code_xyz")
            assertFalse(success)
            assertFalse(session.authState.first())
            assertFalse(authManager.isGoogleLoggedIn())
        }

    @Test
    fun handleAuthorizationResponse_returnsFalse_whenExchangeFails() =
        runTest {
            val mockEngine =
                MockEngine { _ ->
                    respond(
                        content = """{"error":"invalid_grant"}""",
                        status = HttpStatusCode.BadRequest,
                        headers = headersOf(HttpHeaders.ContentType, "application/json"),
                    )
                }

            val httpClient =
                HttpClient(mockEngine) {
                    install(ContentNegotiation) { json(json) }
                }
            val session = JvmGoogleDriveAuthSession(platformContext, httpClient, authManager, testAppDispatchers)

            val success = session.handleAuthorizationResponse("bad_code")
            assertFalse(success)
            assertFalse(session.authState.first())
            assertFalse(authManager.isGoogleLoggedIn())
        }

    @Test
    fun secrets_googleDriveClientIds_matchExpectedValues() {
        if (Secrets.GOOGLE_DRIVE_DESKTOP_CLIENT_ID.isNotBlank()) {
            assertTrue(Secrets.GOOGLE_DRIVE_DESKTOP_CLIENT_ID.endsWith(".apps.googleusercontent.com"))
        }
        if (Secrets.GOOGLE_DRIVE_WEB_CLIENT_ID.isNotBlank()) {
            assertTrue(Secrets.GOOGLE_DRIVE_WEB_CLIENT_ID.endsWith(".apps.googleusercontent.com"))
        }
        assertEquals(
            Secrets.GOOGLE_DRIVE_DESKTOP_CLIENT_ID,
            Secrets.GOOGLE_DRIVE_CLIENT_ID,
        )
    }
}
