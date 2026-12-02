package com.pilldev.zenith.navigation

import android.webkit.CookieManager
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import kotlin.time.Duration.Companion.milliseconds

@Composable
internal actual fun PlatformWebAuthBody(
    component: WebAuthComponent,
    onAuthSuccess: () -> Unit,
    modifier: Modifier,
) {
    val url = component.url
    var webView: WebView? by remember { mutableStateOf(null) }

    fun resetWebView(view: WebView?) {
        view?.let {
            it.clearCache(true)
            it.clearHistory()
            it.clearFormData()
            it.clearSslPreferences()
        }
        val cookieManager = CookieManager.getInstance()
        cookieManager.removeAllCookies(null)
        cookieManager.flush()
    }

    LaunchedEffect(webView) {
        val handler =
            WebAuthCookieHandler(
                component = component,
                onAuthSuccess = onAuthSuccess,
                resetWebView = ::resetWebView,
            )
        handler.handleCookiesPolling(webView)
    }

    AndroidView(
        modifier = modifier.fillMaxSize(),
        factory = { context ->
            WebView(context).apply {
                @android.annotation.SuppressLint("SetJavaScriptEnabled")
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.allowFileAccess = false
                settings.allowContentAccess = false
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.LOLLIPOP) {
                    settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                }

                settings.userAgentString =
                    "Mozilla/5.0 (Linux; Android 10; K) " +
                    "AppleWebKit/537.36 (KHTML, like Gecko) " +
                    "Chrome/126.0.0.0 Mobile Safari/537.36"

                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                    importantForAutofill = android.view.View.IMPORTANT_FOR_AUTOFILL_YES
                }

                CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)

                webViewClient =
                    object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(
                            view: WebView?,
                            request: WebResourceRequest?,
                        ): Boolean {
                            val reqUrl = request?.url?.toString()
                            return !isSafeWebUrl(reqUrl)
                        }

                        override fun onPageFinished(
                            view: WebView?,
                            pageUrl: String?,
                        ) {
                            super.onPageFinished(view, pageUrl)
                            co.touchlab.kermit.Logger
                                .withTag("WebAuth")
                                .d { "Page finished: $pageUrl" }
                        }
                    }

                if (isSafeWebUrl(url)) {
                    loadUrl(url)
                } else {
                    co.touchlab.kermit.Logger
                        .withTag("WebAuth")
                        .e { "Blocked loading unsafe initial WebAuth URL: $url" }
                }
                webView = this
            }
        },
    )
}

private class WebAuthCookieHandler(
    private val component: WebAuthComponent,
    private val onAuthSuccess: () -> Unit,
    private val resetWebView: (WebView?) -> Unit,
) {
    private val providerId: String get() = component.providerId

    suspend fun handleCookiesPolling(webView: WebView?) {
        webView?.let { view ->
            var authCaptured = false
            while (!authCaptured) {
                val currentUrl = view.url
                if (currentUrl != null) {
                    val cookies = CookieManager.getInstance().getCookie(currentUrl)
                    if (cookies != null) {
                        val cookieMap =
                            cookies.split(";").associate { cookieStr ->
                                val parts = cookieStr.trim().split("=", limit = 2)
                                (parts.getOrNull(0) ?: "") to (parts.getOrNull(1) ?: "")
                            }
                        if (checkAndSaveAuth(cookieMap, currentUrl, view)) {
                            authCaptured = true
                        }
                    }
                }
                kotlinx.coroutines.delay(1000.milliseconds)
            }
        }
    }

    private fun checkAndSaveAuth(
        cookieMap: Map<String, String>,
        currentUrl: String,
        view: WebView,
    ): Boolean = handleForumCookieAuth(cookieMap, currentUrl, view)

    private fun handleForumCookieAuth(
        cookieMap: Map<String, String>,
        currentUrl: String,
        view: WebView,
    ): Boolean {
        val session = cookieMap["bb_session"]
        val data = cookieMap["bb_data"]
        val ssl = cookieMap["bb_ssl"]
        val guid = cookieMap["bb_guid"]

        if (!session.isNullOrBlank() && (!data.isNullOrBlank() || !guid.isNullOrBlank()) && !currentUrl.contains("login.php")) {
            co.touchlab.kermit.Logger
                .withTag("WebAuth")
                .d { "WebAuth session captured on $currentUrl" }
            component.onSessionCaptured(session, data ?: "", ssl ?: "", guid ?: "")
            CookieManager.getInstance().flush()
            resetWebView(view)
            onAuthSuccess()
            return true
        }
        return false
    }
}
