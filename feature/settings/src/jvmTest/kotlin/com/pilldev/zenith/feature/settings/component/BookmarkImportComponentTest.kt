@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package com.pilldev.zenith.feature.settings.component

import com.arkivanov.decompose.DefaultComponentContext
import com.arkivanov.essenty.lifecycle.LifecycleRegistry
import com.arkivanov.essenty.lifecycle.destroy
import com.arkivanov.essenty.lifecycle.resume
import com.arkivanov.mvikotlin.main.store.DefaultStoreFactory
import com.pilldev.zenith.domain.repository.AppDispatchers
import com.pilldev.zenith.domain.testing.FakeAnimeRepository
import com.pilldev.zenith.domain.testing.FakeBookmarkImportManager
import com.pilldev.zenith.domain.testing.FakeBookmarkRepository
import com.pilldev.zenith.domain.testing.FakeProviderRegistry
import com.pilldev.zenith.feature.settings.store.BookmarkImportStore
import com.pilldev.zenith.feature.settings.store.BookmarkImportStoreFactory
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class BookmarkImportComponentTest {
    private val testDispatcher = StandardTestDispatcher()

    private val testAppDispatchers =
        object : AppDispatchers {
            override val main: CoroutineDispatcher = testDispatcher
            override val io: CoroutineDispatcher = testDispatcher
            override val default: CoroutineDispatcher = testDispatcher
            override val unconfined: CoroutineDispatcher = testDispatcher
        }

    private lateinit var importManager: FakeBookmarkImportManager
    private lateinit var animeRepository: FakeAnimeRepository
    private lateinit var bookmarkRepository: FakeBookmarkRepository
    private lateinit var providerRegistry: FakeProviderRegistry
    private lateinit var storeFactory: BookmarkImportStoreFactory

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        importManager = FakeBookmarkImportManager()
        animeRepository = FakeAnimeRepository()
        bookmarkRepository = FakeBookmarkRepository()
        providerRegistry = FakeProviderRegistry()

        storeFactory =
            BookmarkImportStoreFactory(
                storeFactory = DefaultStoreFactory(),
                bookmarkImportManager = importManager,
                animeRepository = animeRepository,
                bookmarkRepository = bookmarkRepository,
                providerRegistry = providerRegistry,
                appDispatchers = testAppDispatchers,
            )
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun models_reactivelyBindsToBookmarkImportStore() =
        runTest(testDispatcher) {
            val lifecycle = LifecycleRegistry()
            val context = DefaultComponentContext(lifecycle)
            lifecycle.resume()

            val component =
                DefaultBookmarkImportComponent(
                    componentContext = context,
                    onOutput = {},
                    appDispatchers = testAppDispatchers,
                    storeFactory = storeFactory,
                )

            val bytes = "id,name,romaji\n1,Re:Zero,Re:Zero".encodeToByteArray()
            component.onIntent(BookmarkImportStore.Intent.SelectFile(bytes, "bookmarks.csv", "csv"))
            testDispatcher.scheduler.advanceUntilIdle()

            val state = component.models.value
            assertEquals("bookmarks.csv", state.fileName)
            assertEquals("csv", state.fileExtension)
            assertNull(state.error)

            lifecycle.destroy()
        }

    @Test
    fun onBack_triggersBackCallback() =
        runTest(testDispatcher) {
            val outputs = mutableListOf<BookmarkImportComponent.Output>()

            val lifecycle = LifecycleRegistry()
            val context = DefaultComponentContext(lifecycle)
            lifecycle.resume()

            val component =
                DefaultBookmarkImportComponent(
                    componentContext = context,
                    onOutput = { outputs.add(it) },
                    appDispatchers = testAppDispatchers,
                    storeFactory = storeFactory,
                )

            component.onBack()
            assertEquals(listOf<BookmarkImportComponent.Output>(BookmarkImportComponent.Output.NavigateBack), outputs)

            lifecycle.destroy()
        }
}
