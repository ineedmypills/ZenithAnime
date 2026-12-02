package com.pilldev.zenith.data.repository

import com.pilldev.zenith.domain.model.AniSkipResult
import com.pilldev.zenith.domain.model.EpisodeSource
import com.pilldev.zenith.domain.model.ExternalSubtitle
import com.pilldev.zenith.domain.model.Interval
import com.pilldev.zenith.domain.model.TranslationType
import com.pilldev.zenith.domain.model.VideoSource
import com.pilldev.zenith.provider.model.ProviderEpisode
import com.pilldev.zenith.provider.model.ProviderId
import com.pilldev.zenith.provider.model.ProviderSubtitle
import com.pilldev.zenith.provider.model.ProviderTranslationType
import com.pilldev.zenith.provider.model.ProviderVideoSource
import com.pilldev.zenith.provider.model.SkipInterval

public fun ProviderVideoSource.toVideoSource(providerId: ProviderId): VideoSource =
    VideoSource(
        name = name,
        translationName = translationName,
        translationType = translationType.toDomainTranslationType(),
        providerId = providerId,
        episodes = episodes.map { it.toEpisodeSource(fallbackProviderId = providerId) },
        qualities = qualities,
    )

public fun VideoSource.toProviderVideoSource(): ProviderVideoSource =
    ProviderVideoSource(
        name = name,
        translationName = translationName,
        translationType = translationType.toProviderTranslationType(),
        episodes = episodes.map { it.toProviderEpisode() },
        qualities = qualities,
    )

public fun ProviderEpisode.toEpisodeSource(fallbackProviderId: ProviderId = ProviderId("")): EpisodeSource =
    EpisodeSource(
        number = number,
        url = url,
        quality = quality,
        providerId = providerId ?: fallbackProviderId,
    )

public fun EpisodeSource.toProviderEpisode(): ProviderEpisode =
    ProviderEpisode(
        number = number,
        url = url,
        quality = quality,
        providerId = providerId,
    )

public fun ProviderTranslationType.toDomainTranslationType(): TranslationType =
    when (this) {
        ProviderTranslationType.DUB -> TranslationType.DUB
        ProviderTranslationType.SUB -> TranslationType.SUB
        ProviderTranslationType.VO -> TranslationType.VO
        ProviderTranslationType.ORIGINAL -> TranslationType.ORIGINAL
        ProviderTranslationType.UNKNOWN -> TranslationType.UNKNOWN
    }

public fun TranslationType.toProviderTranslationType(): ProviderTranslationType =
    when (this) {
        TranslationType.DUB -> ProviderTranslationType.DUB
        TranslationType.SUB -> ProviderTranslationType.SUB
        TranslationType.VO -> ProviderTranslationType.VO
        TranslationType.ORIGINAL -> ProviderTranslationType.ORIGINAL
        TranslationType.UNKNOWN -> ProviderTranslationType.UNKNOWN
    }

public fun ProviderSubtitle.toExternalSubtitle(): ExternalSubtitle =
    ExternalSubtitle(
        fileId = fileId,
        language = language,
        releaseName = releaseName,
        isHearingImpaired = isHearingImpaired,
        isAiTranslated = isAiTranslated,
        downloadCount = downloadCount,
        directUrl = directUrl,
        provider = provider,
    )

public fun ExternalSubtitle.toProviderSubtitle(): ProviderSubtitle =
    ProviderSubtitle(
        fileId = fileId,
        language = language,
        releaseName = releaseName,
        isHearingImpaired = isHearingImpaired,
        isAiTranslated = isAiTranslated,
        downloadCount = downloadCount,
        directUrl = directUrl,
        provider = provider,
    )

public fun SkipInterval.toAniSkipResult(): AniSkipResult =
    AniSkipResult(
        interval = Interval(startTime = startTime, endTime = endTime),
        skipType = skipType,
        episodeLength = episodeLength,
        start = startTime,
        end = endTime,
    )
