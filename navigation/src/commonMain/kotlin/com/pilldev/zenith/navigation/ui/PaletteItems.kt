package com.pilldev.zenith.navigation.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.pilldev.zenith.domain.model.Anime
import com.pilldev.zenith.navigation.MainComponent
import com.pilldev.zenith.navigation.RootComponent
import com.pilldev.zenith.ui.file.rememberMediaFilePicker
import org.jetbrains.compose.resources.stringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.action_open_media_file
import zenith.core.ui.generated.resources.desktop_action_ext_import
import zenith.core.ui.generated.resources.desktop_action_ext_installed
import zenith.core.ui.generated.resources.desktop_action_ext_store
import zenith.core.ui.generated.resources.desktop_action_fullscreen_toggle
import zenith.core.ui.generated.resources.desktop_action_help_shortcuts
import zenith.core.ui.generated.resources.desktop_action_nav_bookmarks
import zenith.core.ui.generated.resources.desktop_action_nav_home
import zenith.core.ui.generated.resources.desktop_action_nav_search
import zenith.core.ui.generated.resources.desktop_action_nav_settings
import zenith.core.ui.generated.resources.desktop_action_player_test
import zenith.core.ui.generated.resources.desktop_action_theme_toggle
import zenith.core.ui.generated.resources.desktop_command_palette_category_appearance
import zenith.core.ui.generated.resources.desktop_command_palette_category_extensions
import zenith.core.ui.generated.resources.desktop_command_palette_category_help
import zenith.core.ui.generated.resources.desktop_command_palette_category_navigation
import zenith.core.ui.generated.resources.desktop_command_palette_category_playback

public data class PaletteItem(
    val id: String,
    val title: String,
    val category: String,
    val shortcut: String? = null,
    val keywords: List<String> = emptyList(),
    val onExecute: () -> Unit,
)

@Composable
public fun rememberPaletteItems(
    rootComponent: RootComponent,
    onDismiss: () -> Unit,
    onToggleFullscreen: () -> Unit,
    onToggleTheme: () -> Unit,
): List<PaletteItem> {
    val navCategory = stringResource(Res.string.desktop_command_palette_category_navigation)
    val extCategory = stringResource(Res.string.desktop_command_palette_category_extensions)
    val appCategory = stringResource(Res.string.desktop_command_palette_category_appearance)
    val playCategory = stringResource(Res.string.desktop_command_palette_category_playback)
    val helpCategory = stringResource(Res.string.desktop_command_palette_category_help)

    val homeTitle = stringResource(Res.string.desktop_action_nav_home)
    val searchTitle = stringResource(Res.string.desktop_action_nav_search)
    val bookmarksTitle = stringResource(Res.string.desktop_action_nav_bookmarks)
    val settingsTitle = stringResource(Res.string.desktop_action_nav_settings)
    val storeTitle = stringResource(Res.string.desktop_action_ext_store)
    val installedTitle = stringResource(Res.string.desktop_action_ext_installed)
    val importTitle = stringResource(Res.string.desktop_action_ext_import)
    val openMediaFileTitle = stringResource(Res.string.action_open_media_file)
    val playerTestTitle = stringResource(Res.string.desktop_action_player_test)
    val themeTitle = stringResource(Res.string.desktop_action_theme_toggle)
    val fullscreenTitle = stringResource(Res.string.desktop_action_fullscreen_toggle)
    val shortcutsTitle = stringResource(Res.string.desktop_action_help_shortcuts)
    val pickMediaFile =
        rememberMediaFilePicker { result ->
            onDismiss()
            rootComponent.navigateToPlayer(
                animeId = 0,
                animeName = result.fileName,
                videoUrl = result.uriOrPath,
            )
        }

    return remember(
        rootComponent, onDismiss, onToggleFullscreen, onToggleTheme,
        homeTitle, searchTitle, bookmarksTitle, settingsTitle,
        storeTitle, installedTitle, importTitle, openMediaFileTitle,
        playerTestTitle, themeTitle, fullscreenTitle, shortcutsTitle,
        navCategory, extCategory, appCategory, playCategory, helpCategory,
    ) {
        listOf(
            PaletteItem(
                id = "nav_home",
                title = homeTitle,
                category = navCategory,
                shortcut = "Ctrl+1",
                keywords = listOf("home", "главная", "каталог", "popular"),
                onExecute = {
                    onDismiss()
                    rootComponent.navigateToMain(MainComponent.Tab.HOME)
                },
            ),
            PaletteItem(
                id = "nav_search",
                title = searchTitle,
                category = navCategory,
                shortcut = "Ctrl+2",
                keywords = listOf("search", "поиск", "найти", "find"),
                onExecute = {
                    onDismiss()
                    rootComponent.navigateToMain(MainComponent.Tab.SEARCH)
                },
            ),
            PaletteItem(
                id = "nav_bookmarks",
                title = bookmarksTitle,
                category = navCategory,
                shortcut = "Ctrl+3",
                keywords = listOf("bookmarks", "закладки", "избранное", "saved"),
                onExecute = {
                    onDismiss()
                    rootComponent.navigateToMain(MainComponent.Tab.BOOKMARKS)
                },
            ),
            PaletteItem(
                id = "nav_settings",
                title = settingsTitle,
                category = navCategory,
                shortcut = "Ctrl+4",
                keywords = listOf("settings", "настройки", "параметры", "preferences", "config"),
                onExecute = {
                    onDismiss()
                    rootComponent.navigateToMain(MainComponent.Tab.SETTINGS)
                },
            ),
            PaletteItem(
                id = "ext_store",
                title = storeTitle,
                category = extCategory,
                shortcut = "Ctrl+Shift+P",
                keywords = listOf("extensions", "расширения", "провайдеры", "providers", "магазин", "store"),
                onExecute = {
                    onDismiss()
                    rootComponent.navigateToProviderSettings("community")
                },
            ),
            PaletteItem(
                id = "ext_installed",
                title = installedTitle,
                category = extCategory,
                keywords = listOf("providers", "провайдеры", "установленные", "installed"),
                onExecute = {
                    onDismiss()
                    rootComponent.navigateToProviderSettings("installed")
                },
            ),
            PaletteItem(
                id = "ext_import",
                title = importTitle,
                category = extCategory,
                shortcut = "Ctrl+Shift+I",
                keywords = listOf("import", "импорт", "закладки"),
                onExecute = {
                    onDismiss()
                    rootComponent.navigateToBookmarkImport()
                },
            ),
            PaletteItem(
                id = "player_open_file",
                title = openMediaFileTitle,
                category = playCategory,
                shortcut = "Ctrl+O",
                keywords = listOf("open", "file", "media", "video", "открыть", "файл", "видео"),
                onExecute = pickMediaFile,
            ),
            PaletteItem(
                id = "player_test",
                title = playerTestTitle,
                category = playCategory,
                keywords = listOf("player", "плеер", "test", "тест", "проверка"),
                onExecute = {
                    onDismiss()
                    rootComponent.navigateToPlayer(
                        anime =
                            Anime(
                                id = 54856,
                                name = "Horimiya: Piece",
                                russian = "Хоримия: Кусочек",
                                kind = "tv",
                                status = "released",
                                episodes = 13,
                                episodesAired = 13,
                            ),
                        episodeNumber = 1,
                        isTestMode = true,
                    )
                },
            ),
            PaletteItem(
                id = "app_theme",
                title = themeTitle,
                category = appCategory,
                keywords = listOf("theme", "тема", "dark", "light", "темная", "светлая"),
                onExecute = {
                    onDismiss()
                    onToggleTheme()
                },
            ),
            PaletteItem(
                id = "app_fullscreen",
                title = fullscreenTitle,
                category = appCategory,
                shortcut = "F11",
                keywords = listOf("fullscreen", "полный экран", "окно", "window"),
                onExecute = {
                    onDismiss()
                    onToggleFullscreen()
                },
            ),
            PaletteItem(
                id = "help_shortcuts",
                title = shortcutsTitle,
                category = helpCategory,
                shortcut = "F1",
                keywords = listOf("shortcuts", "горячие клавиши", "помощь", "help", "keys"),
                onExecute = {
                    onDismiss()
                    rootComponent.openShortcutsDialog()
                },
            ),
        )
    }
}
