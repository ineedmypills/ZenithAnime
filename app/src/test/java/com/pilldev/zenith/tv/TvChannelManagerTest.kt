package com.pilldev.zenith.tv

import android.content.ContentResolver
import android.content.ContextWrapper
import com.pilldev.zenith.domain.model.AppPlatform
import com.pilldev.zenith.domain.model.PlatformInfoProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TvChannelManagerTest {
    private class FakePlatformInfoProvider(
        override val platform: AppPlatform,
    ) : PlatformInfoProvider {
        override fun getRunningPlatformName(): String = platform.name
    }

    private class FakeContext : ContextWrapper(null) {
        override fun getPackageName(): String = "com.pilldev.zenith"

        override fun getContentResolver(): ContentResolver = throw UnsupportedOperationException("Simulated ContentResolver failure for resilience testing")
    }

    @Test
    fun whenPlatformIsPhoneAndroid_isSupportedIsFalseAndOperationsAreNoOps() {
        val context = FakeContext()
        val platformProvider = FakePlatformInfoProvider(AppPlatform.Android)
        val bookmarkRepo = com.pilldev.zenith.domain.testing.FakeBookmarkRepository(
            listOf(
                com.pilldev.zenith.domain.model.BookmarkItem(
                    anime = com.pilldev.zenith.domain.model
                        .Anime(id = 1, name = "Test Anime", russian = "Тест"),
                    status = "watching",
                )
            )
        )
        val manager = TvChannelManager(
            context = context,
            platformInfoProvider = platformProvider,
            bookmarkRepository = bookmarkRepo,
            sdkInt = android.os.Build.VERSION_CODES.O,
        )

        assertFalse(manager.isSupported)

        // All operations must run safely without throwing
        manager.initializeChannel()
        manager.syncPreviewPrograms(listOf(TvPreviewProgram(1, "Anime Title")))
        manager.updateWatchNext(1, "Anime Title", episodeNumber = 2)
        manager.removeWatchNext(1)
        kotlinx.coroutines.runBlocking {
            manager.syncFromDatabase()
        }
        manager.startObserving(kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Unconfined))
    }

    @Test
    fun whenExceptionThrownByContentResolver_operationsNeverCrash() {
        val context = FakeContext()
        val platformProvider = FakePlatformInfoProvider(AppPlatform.AndroidTV)
        val bookmarkRepo = com.pilldev.zenith.domain.testing.FakeBookmarkRepository(
            listOf(
                com.pilldev.zenith.domain.model.BookmarkItem(
                    anime = com.pilldev.zenith.domain.model
                        .Anime(id = 1, name = "Test Anime", russian = "Тест"),
                    status = "watching",
                )
            )
        )
        val manager = TvChannelManager(
            context = context,
            platformInfoProvider = platformProvider,
            bookmarkRepository = bookmarkRepo,
            sdkInt = android.os.Build.VERSION_CODES.O,
        )

        var completedWithoutCrash = false
        // Verifies §0.2 zero-crash policy
        manager.initializeChannel()
        manager.syncPreviewPrograms(listOf(TvPreviewProgram(1, "Anime Title")))
        manager.updateWatchNext(1, "Anime Title", episodeNumber = 2)
        manager.removeWatchNext(1)
        kotlinx.coroutines.runBlocking {
            manager.syncFromDatabase()
        }
        manager.startObserving(kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Unconfined))
        completedWithoutCrash = true

        assertTrue(completedWithoutCrash)
    }

    private class SecurityFailingContext : ContextWrapper(null) {
        var resolverCalls = 0

        override fun getPackageName(): String = "com.pilldev.zenith"

        override fun getContentResolver(): ContentResolver {
            resolverCalls++
            throw SecurityException("Permission Denial: writing TvProvider requires com.android.providers.tv.permission.WRITE_EPG_DATA")
        }
    }

    @Test
    fun whenSecurityExceptionThrown_operationsNeverCrashAndShortCircuitRepeatedWrites() {
        val context = SecurityFailingContext()
        val platformProvider = FakePlatformInfoProvider(AppPlatform.AndroidTV)
        val bookmarkRepo = com.pilldev.zenith.domain.testing.FakeBookmarkRepository(
            listOf(
                com.pilldev.zenith.domain.model.BookmarkItem(
                    anime = com.pilldev.zenith.domain.model
                        .Anime(id = 10317, name = "Test Anime", russian = "Тест"),
                    status = "watching",
                ),
            ),
        )
        val manager = TvChannelManager(
            context = context,
            platformInfoProvider = platformProvider,
            bookmarkRepository = bookmarkRepo,
            sdkInt = android.os.Build.VERSION_CODES.O,
        )

        manager.initializeChannel()
        val callsAfterFirstInit = context.resolverCalls
        assertEquals(1, callsAfterFirstInit)
        manager.initializeChannel()
        manager.syncPreviewPrograms(listOf(TvPreviewProgram(10317, "Anime Title")))
        assertEquals(callsAfterFirstInit, context.resolverCalls)

        manager.updateWatchNext(10317, "Anime Title", episodeNumber = 1)
        val callsAfterFirstWatchNext = context.resolverCalls
        assertEquals(callsAfterFirstInit + 1, callsAfterFirstWatchNext)
        manager.updateWatchNext(10317, "Anime Title", episodeNumber = 2)
        manager.removeWatchNext(10317)
        assertEquals(callsAfterFirstWatchNext, context.resolverCalls)

        kotlinx.coroutines.runBlocking {
            manager.syncFromDatabase()
        }
    }
}
