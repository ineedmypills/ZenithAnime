package com.pilldev.zenith.feature.player.session

/** Metadata published to system media controls (Android MediaSession, MPRIS, SMTC, macOS Now Playing). */
public data class MediaSessionMetadata(
    val animeId: Int,
    val title: String,
    val subtitle: String,
    val episodeNumber: Int,
    val posterUrl: String? = null,
)

/** Live playback state snapshot published to system media controls. */
public data class MediaSessionPlaybackState(
    val isPlaying: Boolean,
    val isBuffering: Boolean,
    val positionMs: Long,
    val durationMs: Long,
    val speed: Float,
    val canGoPrevious: Boolean,
    val canGoNext: Boolean,
)

/** Commands arriving from OS media controls, lock screen, Bluetooth, or notification actions. */
public sealed interface MediaSessionCommand {
    public data object Play : MediaSessionCommand

    public data object Pause : MediaSessionCommand

    public data object TogglePlayPause : MediaSessionCommand

    public data object Stop : MediaSessionCommand

    public data class SeekTo(
        val positionMs: Long,
    ) : MediaSessionCommand

    public data class SeekBy(
        val deltaMs: Long,
    ) : MediaSessionCommand

    public data object PreviousEpisode : MediaSessionCommand

    public data object NextEpisode : MediaSessionCommand
}

/** Platform-specific bridge to OS media session & transport controls. */
public interface PlatformMediaSession {
    public fun activate(onCommand: (MediaSessionCommand) -> Unit)

    public fun updateMetadata(metadata: MediaSessionMetadata?)

    public fun updatePlaybackState(state: MediaSessionPlaybackState)

    public fun deactivate()
}

/** No-op implementation used in headless environments and unit tests. */
public object NoopPlatformMediaSession : PlatformMediaSession {
    override fun activate(onCommand: (MediaSessionCommand) -> Unit) {}

    override fun updateMetadata(metadata: MediaSessionMetadata?) {}

    override fun updatePlaybackState(state: MediaSessionPlaybackState) {}

    override fun deactivate() {}
}
