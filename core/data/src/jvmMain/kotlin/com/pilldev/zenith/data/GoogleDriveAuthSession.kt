package com.pilldev.zenith.data

import com.pilldev.zenith.di.AppScope
import com.pilldev.zenith.domain.repository.AppDispatchers
import io.ktor.client.HttpClient
import io.ktor.http.encodeURLParameter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import me.tatarka.inject.annotations.Inject

@AppScope
public class JvmGoogleDriveAuthSession
    @Inject
    constructor(
        context: PlatformContext,
        httpClient: HttpClient,
        authManager: AuthManager,
        appDispatchers: AppDispatchers,
    ) : BaseGoogleDriveAuthSession(httpClient, authManager, appDispatchers) {
        private val scope = CoroutineScope(appDispatchers.io + SupervisorJob())
        private val loopbackServer = JvmGoogleOAuthServer(port = PORT, scope = scope)
        private var pendingCodeVerifier: String? = null

        private companion object {
            private const val PORT = 8989
            private const val REDIRECT_URI = "http://127.0.0.1:$PORT/oauth2redirect"
            private const val SCOPES =
                "https://www.googleapis.com/auth/drive.appdata https://www.googleapis.com/auth/userinfo.profile"
        }

        override val clientId: String
            get() =
                System
                    .getProperty("zenith.google.client_id")
                    ?.takeIf { it.isNotBlank() }
                    ?: System
                        .getenv("GOOGLE_DRIVE_DESKTOP_CLIENT_ID")
                        ?.takeIf { it.isNotBlank() }
                    ?: System
                        .getenv("GOOGLE_DRIVE_CLIENT_ID")
                        ?.takeIf { it.isNotBlank() }
                    ?: Secrets.GOOGLE_DRIVE_DESKTOP_CLIENT_ID

        override val clientSecret: String?
            get() =
                System
                    .getProperty("zenith.google.client_secret")
                    ?.takeIf { it.isNotBlank() }
                    ?: System
                        .getenv("GOOGLE_DRIVE_DESKTOP_CLIENT_SECRET")
                        ?.takeIf { it.isNotBlank() }
                    ?: System
                        .getenv("GOOGLE_DRIVE_CLIENT_SECRET")
                        ?.takeIf { it.isNotBlank() }
                    ?: Secrets.GOOGLE_DRIVE_DESKTOP_CLIENT_SECRET.takeIf { it.isNotBlank() }

        override val redirectUri: String get() = REDIRECT_URI

        override fun consumeCodeVerifier(): String? = pendingCodeVerifier.also { pendingCodeVerifier = null }

        override fun getAuthorizationRequestUrl(): String? {
            loopbackServer.start { code -> handleAuthorizationResponse(code) }
            val clientId = this.clientId
            val verifier = JvmGoogleDrivePkce.generateVerifier()
            pendingCodeVerifier = verifier
            val codeChallenge = JvmGoogleDrivePkce.computeChallenge(verifier)
            val encodedScopes = SCOPES.encodeURLParameter()
            val encodedRedirect = redirectUri.encodeURLParameter()
            return "https://accounts.google.com/o/oauth2/v2/auth?" +
                "client_id=$clientId" +
                "&response_type=code" +
                "&scope=$encodedScopes" +
                "&redirect_uri=$encodedRedirect" +
                "&code_challenge=$codeChallenge" +
                "&code_challenge_method=S256" +
                "&access_type=offline" +
                "&prompt=consent"
        }

        public fun stopServer() {
            loopbackServer.stop()
        }
    }
