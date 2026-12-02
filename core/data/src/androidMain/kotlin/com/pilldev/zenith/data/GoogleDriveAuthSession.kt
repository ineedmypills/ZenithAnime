package com.pilldev.zenith.data

import com.pilldev.zenith.di.AppScope
import com.pilldev.zenith.domain.repository.AppDispatchers
import io.ktor.client.HttpClient
import io.ktor.http.encodeURLParameter
import me.tatarka.inject.annotations.Inject

@AppScope
public class AndroidGoogleDriveAuthSession
    @Inject
    constructor(
        context: PlatformContext,
        httpClient: HttpClient,
        authManager: AuthManager,
        appDispatchers: AppDispatchers,
    ) : BaseGoogleDriveAuthSession(httpClient, authManager, appDispatchers) {
        private companion object {
            private const val REDIRECT_URI =
                "com.googleusercontent.apps.408828613694-qf285jt51ihdknhg845t1k5q22oin4lk:/oauth2redirect"
            private const val SCOPES =
                "https://www.googleapis.com/auth/drive.appdata https://www.googleapis.com/auth/userinfo.profile"
        }

        override val clientId: String get() = Secrets.GOOGLE_DRIVE_ANDROID_CLIENT_ID
        override val redirectUri: String get() = REDIRECT_URI

        override fun getAuthorizationRequestUrl(): String? {
            val encodedScopes = SCOPES.encodeURLParameter()
            val encodedRedirect = redirectUri.encodeURLParameter()
            return "https://accounts.google.com/o/oauth2/v2/auth?" +
                "client_id=$clientId" +
                "&response_type=code" +
                "&scope=$encodedScopes" +
                "&redirect_uri=$encodedRedirect" +
                "&access_type=offline" +
                "&prompt=consent"
        }
    }
