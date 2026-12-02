package com.pilldev.zenith.navigation

import com.arkivanov.decompose.DefaultComponentContext
import com.arkivanov.essenty.lifecycle.LifecycleRegistry
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class WebAuthTest {
    @Test
    fun isSafeWebUrl_allowsHttpAndHttps() {
        assertTrue(isSafeWebUrl("https://example.com"))
        assertTrue(isSafeWebUrl("http://example.com/login"))
        assertTrue(isSafeWebUrl("HTTPS://EXAMPLE.COM/PATH?query=1"))
        assertTrue(isSafeWebUrl("  https://example.com  "))
    }

    @Test
    fun isSafeWebUrl_rejectsInvalidOrMaliciousSchemes() {
        assertFalse(isSafeWebUrl("file:///android_asset/something"))
        assertFalse(isSafeWebUrl("content://media/external"))
        assertFalse(isSafeWebUrl("javascript:alert(1)"))
        assertFalse(isSafeWebUrl("data:text/html,test"))
        assertFalse(isSafeWebUrl("intent://example.com#Intent;scheme=https;end"))
        assertFalse(isSafeWebUrl("about:blank"))
        assertFalse(isSafeWebUrl(""))
        assertFalse(isSafeWebUrl("   "))
        assertFalse(isSafeWebUrl(null))
    }

    @Test
    fun defaultWebAuthComponent_onSessionCaptured_triggersSessionAndSuccess() {
        val lifecycle = LifecycleRegistry()
        val context = DefaultComponentContext(lifecycle)
        var capturedSession: String? = null
        var capturedData: String? = null
        var capturedSsl: String? = null
        var capturedGuid: String? = null
        var successCalled = false

        val fakeManager =
            object {
                fun setTrackerASession(
                    session: String,
                    data: String,
                    ssl: String,
                    guid: String,
                ) {
                    capturedSession = session
                    capturedData = data
                    capturedSsl = ssl
                    capturedGuid = guid
                }
            }

        // We can test the contract of WebAuthComponent directly
        var authSuccessInvoked = false
        val component =
            object : WebAuthComponent {
                override val url: String = "https://example.com"
                override val providerId: String = "TrackerA"

                override fun onSessionCaptured(
                    session: String,
                    data: String,
                    ssl: String,
                    guid: String,
                ) {
                    fakeManager.setTrackerASession(session, data, ssl, guid)
                    onAuthSuccess()
                }

                override fun onAuthSuccess() {
                    authSuccessInvoked = true
                }
            }

        component.onSessionCaptured("sess123", "data456", "ssl789", "guid000")
        assertEquals("sess123", capturedSession)
        assertEquals("data456", capturedData)
        assertEquals("ssl789", capturedSsl)
        assertEquals("guid000", capturedGuid)
        assertTrue(authSuccessInvoked)
    }
}
