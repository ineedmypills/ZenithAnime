package com.pilldev.zenith.feature.settings.ui.debug

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material.icons.rounded.HourglassEmpty
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import com.pilldev.zenith.ui.theme.zenithShapes
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.pilldev.zenith.domain.model.Anime
import com.pilldev.zenith.domain.model.CanonicalAnimeFixtures
import com.pilldev.zenith.feature.settings.component.SettingsComponent
import com.pilldev.zenith.provider.model.MediaId
import com.pilldev.zenith.provider.model.MediaRef
import com.pilldev.zenith.provider.model.ProviderCapability
import com.pilldev.zenith.provider.model.ProviderId
import com.pilldev.zenith.provider.model.ProviderResult
import com.pilldev.zenith.ui.components.ZenithPosterPlaceholder
import com.pilldev.zenith.ui.components.ZenithTooltip
import com.pilldev.zenith.ui.components.zenithPointerHand
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.about_app_name
import zenith.core.ui.generated.resources.diagnostic_poster_network_error
import zenith.core.ui.generated.resources.diagnostic_poster_not_found
import zenith.core.ui.generated.resources.diagnostic_poster_refresh_all
import zenith.core.ui.generated.resources.diagnostic_poster_searching
import zenith.core.ui.generated.resources.diagnostic_poster_status_found
import zenith.core.ui.generated.resources.diagnostic_poster_status_missing
import zenith.core.ui.generated.resources.diagnostic_poster_status_placeholder
import zenith.core.ui.generated.resources.diagnostic_poster_status_requesting
import zenith.core.ui.generated.resources.diagnostic_poster_title

public data class PosterProbeState(
    val provider: String,
    val isRunning: Boolean = false,
    val url: String? = null,
    val latencyMs: Long = 0L,
    val error: String? = null,
    val isFallbackOnly: Boolean = false,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
public fun DiagnosticPosterPreviewCard(
    component: SettingsComponent,
    modifier: Modifier = Modifier,
    animeId: Int = CanonicalAnimeFixtures.HORIMIYA.id,
    titleEn: String = CanonicalAnimeFixtures.HORIMIYA.name,
    titleRu: String = CanonicalAnimeFixtures.HORIMIYA.russian ?: "",
) {
    val animeRepository = component.animeRepository
    val providerRegistry = component.providerRegistry
    val registeredProviders by providerRegistry.providers.collectAsState()
    val posterProviders =
        remember(registeredProviders) {
            registeredProviders.filter { provider ->
                ProviderCapability.POSTER_SOURCE in provider.manifest.capabilities ||
                    ProviderCapability.CATALOG in provider.manifest.capabilities
            }
        }
    val coroutineScope = rememberCoroutineScope()
    var isCheckingAll by remember { mutableStateOf(false) }

    var selectedAnime by remember {
        mutableStateOf(
            CanonicalAnimeFixtures.ALL.find { it.id == animeId }
                ?: Anime(id = animeId, name = titleEn, russian = titleRu),
        )
    }

    val probeResults = remember { mutableStateMapOf<String, PosterProbeState>() }
    val fallbackTitle = stringResource(Res.string.about_app_name)

    suspend fun probeProvider(
        providerId: String,
        displayName: String,
        hasPosterSource: Boolean,
        targetAnime: Anime,
    ): PosterProbeState {
        val start = kotlin.time.Clock.System
            .now()
            .toEpochMilliseconds()
        return try {
            val url =
                if (hasPosterSource) {
                    animeRepository.getPoster(targetAnime.id, targetAnime.name, providerId)
                } else {
                    val catalogUrl =
                        (
                            providerRegistry
                                .getCatalogProvider(ProviderId(providerId))
                                ?.getDetails(MediaRef(MediaId(targetAnime.id.toString())))
                                as? ProviderResult.Success
                        )?.data?.posterUrl
                    if (!catalogUrl.isNullOrBlank()) {
                        catalogUrl
                    } else {
                        animeRepository.getAnimeDetails(targetAnime.id).displayPoster
                    }
                }
            val latency = kotlin.time.Clock.System
                .now()
                .toEpochMilliseconds() - start
            PosterProbeState(
                provider = displayName,
                isRunning = false,
                url = url,
                latencyMs = latency,
                error = if (url.isNullOrBlank()) getString(Res.string.diagnostic_poster_not_found) else null,
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val latency = kotlin.time.Clock.System
                .now()
                .toEpochMilliseconds() - start
            PosterProbeState(
                provider = displayName,
                isRunning = false,
                url = null,
                latencyMs = latency,
                error = e.message ?: getString(Res.string.diagnostic_poster_network_error),
            )
        }
    }

    fun checkSingle(
        providerId: String,
        displayName: String,
        hasPosterSource: Boolean,
    ) {
        probeResults[providerId] = PosterProbeState(provider = displayName, isRunning = true)
        coroutineScope.launch {
            probeResults[providerId] = probeProvider(providerId, displayName, hasPosterSource, selectedAnime)
        }
    }

    fun checkAll(target: Anime) {
        if (isCheckingAll) return
        isCheckingAll = true
        coroutineScope.launch {
            try {
                val targets = posterProviders
                targets.forEach { p ->
                    probeResults[p.manifest.id.value] =
                        PosterProbeState(provider = p.manifest.name, isRunning = true)
                }
                val deferreds =
                    targets.map { p ->
                        val id = p.manifest.id.value
                        val name = p.manifest.name
                        val hasPoster = ProviderCapability.POSTER_SOURCE in p.manifest.capabilities
                        async { id to probeProvider(id, name, hasPoster, target) }
                    }
                deferreds.map { it.await() }.forEach { (id, state) -> probeResults[id] = state }
            } finally {
                isCheckingAll = false
            }
        }
    }

    LaunchedEffect(selectedAnime, posterProviders.map { it.manifest.id.value }) {
        checkAll(selectedAnime)
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.zenithShapes.largeIncreased,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    Box(
                        modifier =
                            Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Image,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp),
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = stringResource(Res.string.diagnostic_poster_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "${selectedAnime.russianTitle} (${selectedAnime.englishTitle}, ID: ${selectedAnime.id})",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                val refreshAllDesc = stringResource(Res.string.diagnostic_poster_refresh_all)
                ZenithTooltip(text = refreshAllDesc) {
                    IconButton(
                        onClick = { checkAll(selectedAnime) },
                        enabled = !isCheckingAll,
                        modifier = Modifier.zenithPointerHand(enabled = !isCheckingAll),
                    ) {
                        if (isCheckingAll) {
                            CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                        } else {
                            Icon(
                                Icons.Outlined.Refresh,
                                contentDescription = refreshAllDesc,
                            )
                        }
                    }
                }
            }

            // Canonical Test Anime Selector Chips
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                for (canonical in CanonicalAnimeFixtures.ALL) {
                    val isSelected = selectedAnime.id == canonical.id
                    FilterChip(
                        modifier = Modifier.zenithPointerHand(),
                        selected = isSelected,
                        onClick = { selectedAnime = canonical },
                        label = {
                            Text(
                                text = canonical.russian ?: canonical.name,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            )
                        },
                        colors =
                            FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            ),
                    )
                }
            }

            // Posters Strip
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                for (provider in posterProviders) {
                    val id = provider.manifest.id.value
                    val displayName = provider.manifest.name
                    val hasPoster = ProviderCapability.POSTER_SOURCE in provider.manifest.capabilities
                    val state = probeResults[id] ?: PosterProbeState(provider = displayName)
                    PosterItemPreviewCard(
                        state = state,
                        onRetry = { checkSingle(id, displayName, hasPoster) },
                    )
                }
                PosterItemPreviewCard(
                    state = PosterProbeState(provider = fallbackTitle, isFallbackOnly = true),
                    onRetry = {},
                )
            }
        }
    }
}

@Composable
private fun PosterItemPreviewCard(
    state: PosterProbeState,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onRetry,
        enabled = !state.isFallbackOnly && !state.isRunning,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.5f),
        border =
            androidx.compose.foundation.BorderStroke(
                width = 1.dp,
                color =
                    if (state.isFallbackOnly) {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                    } else {
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                    },
            ),
        modifier = modifier.width(148.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .aspectRatio(3f / 4.2f)
                        .clip(MaterialTheme.shapes.small)
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                contentAlignment = Alignment.Center,
            ) {
                if (state.isFallbackOnly) {
                    ZenithPosterPlaceholder(modifier = Modifier.fillMaxSize())
                } else if (state.isRunning) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(24.dp), color = MaterialTheme.colorScheme.primary)
                        Text(
                            text = stringResource(Res.string.diagnostic_poster_searching),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else if (!state.url.isNullOrBlank()) {
                    AsyncImage(
                        model = state.url,
                        contentDescription = state.provider,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    ZenithPosterPlaceholder(modifier = Modifier.fillMaxSize())
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = state.provider,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )

                    if (state.isFallbackOnly) {
                        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer) {
                            Text(
                                text = "M3",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    } else if (!state.isRunning && state.latencyMs > 0) {
                        Text(
                            text = "${state.latencyMs} ms",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    val (icon, tint, text) =
                        when {
                            state.isFallbackOnly ->
                                Triple(
                                    Icons.Rounded.CheckCircle,
                                    MaterialTheme.colorScheme.primary,
                                    stringResource(Res.string.diagnostic_poster_status_placeholder),
                                )
                            state.isRunning ->
                                Triple(
                                    Icons.Rounded.HourglassEmpty,
                                    MaterialTheme.colorScheme.primary,
                                    stringResource(Res.string.diagnostic_poster_status_requesting),
                                )
                            !state.url.isNullOrBlank() ->
                                Triple(
                                    Icons.Rounded.CheckCircle,
                                    MaterialTheme.colorScheme.primary,
                                    stringResource(Res.string.diagnostic_poster_status_found),
                                )
                            else ->
                                Triple(
                                    Icons.Rounded.Error,
                                    MaterialTheme.colorScheme.error,
                                    state.error ?: stringResource(Res.string.diagnostic_poster_status_missing),
                                )
                        }
                    Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(12.dp))
                    Text(text = text, style = MaterialTheme.typography.labelSmall, color = tint, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }

                val snippet =
                    if (state.isFallbackOnly) {
                        "no_cover.xml (Vector Drawable)"
                    } else {
                        state.url ?: ""
                    }
                if (snippet.isNotBlank()) {
                    Text(
                        text = snippet,
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
