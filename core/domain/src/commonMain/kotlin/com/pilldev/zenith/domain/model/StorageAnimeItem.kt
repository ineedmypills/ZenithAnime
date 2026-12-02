package com.pilldev.zenith.domain.model

/**
 * Represent downloaded voiceover item in storage settings.
 *
 * @property voiceoverName Name of voiceover.
 * @property quality Video quality.
 * @property episodesCount Count of downloaded episodes.
 * @property sizeBytes Size on disk in bytes.
 */
data class StorageVoiceoverItem(
    val voiceoverName: String,
    val quality: String,
    val episodesCount: Int,
    val sizeBytes: Long,
)

data class StorageAnimeItem(
    val id: Int,
    val name: String,
    val russian: String?,
    val episodesCount: Int,
    val sizeBytes: Long,
    val posterUrl: String?,
    /**
     * List of downloaded voiceovers for this anime.
     */
    val voiceovers: List<StorageVoiceoverItem> = emptyList(),
)
