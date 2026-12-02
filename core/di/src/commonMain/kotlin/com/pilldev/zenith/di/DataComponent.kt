package com.pilldev.zenith.di

import com.pilldev.zenith.domain.model.ThemeSettingsDelegate
import com.pilldev.zenith.domain.repository.AnimeRepository
import com.pilldev.zenith.domain.repository.AnimeSkipManager
import com.pilldev.zenith.domain.repository.AppDispatchers
import com.pilldev.zenith.domain.repository.AuthRepository
import com.pilldev.zenith.domain.repository.BookmarkImportManager
import com.pilldev.zenith.domain.repository.BookmarkRepository
import com.pilldev.zenith.domain.repository.CharacterRepository
import com.pilldev.zenith.domain.repository.CoverColorRepository
import com.pilldev.zenith.domain.repository.DownloadRepository
import com.pilldev.zenith.domain.repository.DriveSyncRepository
import com.pilldev.zenith.domain.repository.ExtensionRepoRepository
import com.pilldev.zenith.domain.repository.MangaRepository
import com.pilldev.zenith.domain.repository.MirrorRepository
import com.pilldev.zenith.domain.repository.NetworkDiagnosticsRepository
import com.pilldev.zenith.domain.repository.NotificationSettingsRepository
import com.pilldev.zenith.domain.repository.PersonRepository
import com.pilldev.zenith.domain.repository.PlayerSettingsRepository
import com.pilldev.zenith.domain.repository.ProviderCatalogRepository
import com.pilldev.zenith.domain.repository.ProviderLoader
import com.pilldev.zenith.domain.repository.ProviderRegistry
import com.pilldev.zenith.domain.repository.ProviderSettingsRepository
import com.pilldev.zenith.domain.repository.ReportExportRepository
import com.pilldev.zenith.domain.repository.StorageManager
import com.pilldev.zenith.domain.repository.SubtitleRepository
import com.pilldev.zenith.domain.repository.TorrentClient
import com.pilldev.zenith.domain.usecase.anime.CheckAnimeUpdatesUseCase
import com.pilldev.zenith.domain.usecase.player.ResolveEpisodeUrlUseCase

public interface DataComponent {
    public val animeRepository: AnimeRepository
    public val bookmarkRepository: BookmarkRepository
    public val characterRepository: CharacterRepository
    public val personRepository: PersonRepository
    public val mangaRepository: MangaRepository
    public val downloadRepository: DownloadRepository
    public val playerSettingsRepository: PlayerSettingsRepository
    public val authRepository: AuthRepository
    public val driveSyncRepository: DriveSyncRepository
    public val animeSkipManager: AnimeSkipManager
    public val appDispatchers: AppDispatchers
    public val networkDiagnosticsRepository: NetworkDiagnosticsRepository
    public val reportExportRepository: ReportExportRepository
    public val notificationSettingsRepository: NotificationSettingsRepository
    public val checkAnimeUpdatesUseCase: CheckAnimeUpdatesUseCase
    public val resolveEpisodeUrlUseCase: ResolveEpisodeUrlUseCase
    public val providerRegistry: ProviderRegistry
    public val providerSettingsRepository: ProviderSettingsRepository
    public val providerLoader: ProviderLoader
    public val extensionRepoRepository: ExtensionRepoRepository
    public val providerCatalogRepository: ProviderCatalogRepository
    public val torrentClient: TorrentClient
    public val storageManager: StorageManager
    public val subtitleRepository: SubtitleRepository
    public val mirrorRepository: MirrorRepository
    public val bookmarkImportManager: BookmarkImportManager
    public val coverColorRepository: CoverColorRepository
    public val themeSettingsDelegate: ThemeSettingsDelegate
}
