package com.pilldev.zenith

import com.pilldev.zenith.navigation.isSafeWebUrl
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WebAuthSecurityTest {
    @Test
    fun `isSafeWebUrl allows valid http and https urls`() {
        assertTrue(isSafeWebUrl("https://example.com/auth"))
        assertTrue(isSafeWebUrl("https://example.com/forum/login.php"))
        assertTrue(isSafeWebUrl("https://example.com"))
        assertTrue(isSafeWebUrl("HTTPS://EXAMPLE.COM/AUTH"))
    }

    @Test
    fun `isSafeWebUrl rejects dangerous schemes and invalid urls`() {
        assertFalse(isSafeWebUrl("file:///data/data/com.pilldev.zenith/databases/app.db"))
        assertFalse(isSafeWebUrl("content://media/external/images/media/1"))
        assertFalse(isSafeWebUrl("javascript:alert(1)"))
        assertFalse(isSafeWebUrl("data:text/html,<script>alert(1)</script>"))
        assertFalse(isSafeWebUrl("intent://example.com#Intent;scheme=https;end"))
        assertFalse(isSafeWebUrl("about:blank"))
        assertFalse(isSafeWebUrl(""))
        assertFalse(isSafeWebUrl("   "))
        assertFalse(isSafeWebUrl(null))
    }
}
