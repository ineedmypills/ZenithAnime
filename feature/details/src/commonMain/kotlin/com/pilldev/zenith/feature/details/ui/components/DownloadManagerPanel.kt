package com.pilldev.zenith.feature.details.ui.components

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.ZeroCornerSize
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.pilldev.zenith.domain.model.DownloadStatus
import com.pilldev.zenith.domain.model.DubbingStudio
import com.pilldev.zenith.domain.model.EpisodeSource
import com.pilldev.zenith.domain.model.RelatedAnime
import com.pilldev.zenith.domain.model.VideoSource
import com.pilldev.zenith.feature.details.component.DetailsComponent
import com.pilldev.zenith.ui.layout.LocalZenithWidthSizeClass
import com.pilldev.zenith.ui.layout.ZenithWidthSizeClass
import com.pilldev.zenith.ui.layout.isAtLeastExpandedWidth
import kotlinx.coroutines.CancellationException
import org.jetbrains.compose.resources.stringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.details_main_story

/**
 * A beautiful panel that displays and manages downloaded seasons and episodes.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
public fun DownloadManagerPanel(
    animeId: Int,
    animeName: String,
    russianName: String?,
    mainPosterUrl: String?,
    relatedAnimes: List<RelatedAnime>,
    component: DetailsComponent,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    primaryColor: Color = MaterialTheme.colorScheme.primary,
    relatedPosters: Map<Int, String> = emptyMap(),
) {
    val scope = rememberCoroutineScope()

    val allDownloads by component.downloads.collectAsState(initial = emptyList())

    val mainStoryRelation = stringResource(Res.string.details_main_story)

    val seasons =
        remember(animeId, relatedAnimes, mainStoryRelation, relatedPosters) {
            listOf(
                SeasonItem(
                    id = animeId,
                    name = animeName,
                    russian = russianName,
                    poster = mainPosterUrl,
                    relation = mainStoryRelation,
                ),
            ) +
                relatedAnimes
                    .mapNotNull { r ->
                        val ra = r.anime ?: return@mapNotNull null
                        r to ra
                    }.sortedBy { (_, ra) -> ra.id }
                    .map { (r, ra) ->
                        val posterUrl = relatedPosters[ra.id]
                        SeasonItem(
                            id = ra.id,
                            name = ra.name,
                            russian = ra.russian ?: ra.name,
                            poster = posterUrl,
                            relation = r.relationRussian,
                        )
                    }
        }

    val expandedSeasons = remember { mutableStateMapOf<Int, Boolean>().apply { put(animeId, true) } }
    val seasonSources = remember { mutableStateMapOf<Int, List<VideoSource>>() }
    val loadingSeasons = remember { mutableStateMapOf<Int, Boolean>() }
    val selectedVoiceovers = remember { mutableStateMapOf<Int, String>() }
    val selectedQualities = remember { mutableStateMapOf<Int, String>() }
    val balancedStudios = remember { mutableStateMapOf<String, List<DubbingStudio>>() }

    var showConflictDialog by rememberSaveable { mutableStateOf(false) }
    var activeConflicts by remember { mutableStateOf<List<DownloadConflict>>(emptyList()) }

    LaunchedEffect(animeId) {
        if (!seasonSources.containsKey(animeId)) {
            loadingSeasons[animeId] = true
            try {
                val result = component.getSources(animeId, animeName, russianName)
                val streamingSources = result.sources.filter { !it.isTorrent }
                seasonSources[animeId] = streamingSources
                balancedStudios.putAll(
                    component.resolveBalancedStudios(streamingSources.map { it.translationName }),
                )
                resolvePreferredVoiceover(streamingSources)?.let {
                    selectedVoiceovers[animeId] = it
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                co.touchlab.kermit.Logger
                    .withTag("DownloadManagerPanel")
                    .w(e) { "Failed to load sources for anime $animeId" }
            } finally {
                loadingSeasons[animeId] = false
            }
        }
    }

    val checkedEpisodes = remember { mutableStateMapOf<String, Boolean>() }

    fun getEpisodeKey(
        seasonId: Int,
        epNum: Int,
    ) = "$seasonId-$epNum"

    fun getSeasonEpisodes(seasonId: Int): List<EpisodeSource> {
        val voiceover = selectedVoiceovers[seasonId] ?: return emptyList()
        val sourceList = seasonSources[seasonId] ?: return emptyList()
        return sourceList.find { it.translationName == voiceover }?.episodes ?: emptyList()
    }

    fun startDownloads(
        overrideVoiceovers: Map<String, String> = emptyMap(),
        overrideQualities: Map<String, String> = emptyMap(),
        skippedEpisodes: Set<String> = emptySet(),
    ) {
        if (checkedEpisodes.isEmpty()) return
        DownloadStarter.executeDownloads(
            scope = scope,
            seasons = seasons,
            checkedEpisodes = checkedEpisodes,
            selectedVoiceovers = selectedVoiceovers,
            selectedQualities = selectedQualities,
            seasonSources = seasonSources,
            overrideVoiceovers = overrideVoiceovers,
            overrideQualities = overrideQualities,
            skippedEpisodes = skippedEpisodes,
            onAddDownload = { sId, epNum, aName, rName, vName, sType, vUrl ->
                component.addDownload(
                    animeId = sId,
                    episodeNumber = epNum,
                    animeName = aName,
                    russianName = rName,
                    voiceoverName = vName,
                    sourceType = sType,
                    videoUrl = vUrl,
                )
            },
            onComplete = onDismissRequest,
        )
    }

    fun detectConflicts(): List<DownloadConflict> {
        val conflicts = mutableListOf<DownloadConflict>()
        seasons.forEach { season ->
            val requestedVoiceover = selectedVoiceovers[season.id] ?: return@forEach
            val requestedQuality = selectedQualities[season.id]
            val sourceList = seasonSources[season.id] ?: return@forEach

            val selectedEpNums =
                checkedEpisodes
                    .filter { (k, v) ->
                        k.startsWith("${season.id}-") && v
                    }.keys
                    .mapNotNull { k -> k.split("-").getOrNull(1)?.toIntOrNull() }

            selectedEpNums.forEach { epNum ->
                val voiceoverSource = sourceList.find { it.translationName == requestedVoiceover }
                if (voiceoverSource == null || voiceoverSource.episodes.none { it.number == epNum }) {
                    val availableVo = sourceList.filter { s -> s.episodes.any { it.number == epNum } }.map { it.translationName }
                    conflicts.add(
                        DownloadConflict.MissingVoiceover(
                            seasonId = season.id,
                            episodeNumber = epNum,
                            requestedVoiceover = requestedVoiceover,
                            availableVoiceovers = availableVo,
                        ),
                    )
                } else if (requestedQuality != null) {
                    val ep = voiceoverSource.episodes.find { it.number == epNum }
                    val qMap = ep?.quality ?: emptyMap()
                    if (qMap.isNotEmpty() && !qMap.containsKey(requestedQuality)) {
                        conflicts.add(
                            DownloadConflict.MissingQuality(
                                seasonId = season.id,
                                episodeNumber = epNum,
                                requestedQuality = requestedQuality,
                                availableQualities = qMap.keys.toList(),
                            ),
                        )
                    }
                }
            }
        }
        return conflicts
    }

    if (showConflictDialog) {
        DownloadConflictDialog(
            conflicts = activeConflicts,
            onConfirm = { overrideVoiceovers, overrideQualities, skippedEpisodes ->
                showConflictDialog = false
                startDownloads(overrideVoiceovers, overrideQualities, skippedEpisodes)
            },
            onDismiss = { showConflictDialog = false },
            primaryColor = primaryColor,
        )
    }

    val widthSizeClass = LocalZenithWidthSizeClass.current

    val panelBody: @Composable (Modifier) -> Unit = { contentModifier ->
        Column(modifier = contentModifier) {
            DownloadHeader(onDismissRequest = onDismissRequest)

            Spacer(modifier = Modifier.height(16.dp))

            val deviceCapabilities = com.pilldev.zenith.ui.compatibility.LocalDeviceCapabilities.current
            val downloadCompat = remember(deviceCapabilities) {
                com.pilldev.zenith.domain.model.OptionCompatibilityValidator.evaluate(
                    optionId = com.pilldev.zenith.domain.model.AppOptionId.DOWNLOAD_START,
                    capabilities = deviceCapabilities,
                    providers = com.pilldev.zenith.domain.model.ProviderAvailability.NONE,
                    input = com.pilldev.zenith.domain.model
                        .OptionCompatibilityInput(),
                )
            }
            val downloadAllowed = downloadCompat is com.pilldev.zenith.domain.model.OptionAvailability.Available
            if (downloadCompat is com.pilldev.zenith.domain.model.OptionAvailability.Blocked) {
                com.pilldev.zenith.ui.compatibility.OptionBlockNotice(
                    availability = downloadCompat,
                    modifier = Modifier.padding(bottom = 10.dp),
                    testTag = "download_blocked_notice",
                )
            } else if (downloadCompat is com.pilldev.zenith.domain.model.OptionAvailability.Available &&
                downloadCompat.advisories.isNotEmpty()
            ) {
                com.pilldev.zenith.ui.compatibility.OptionAdvisoryBanner(
                    advisories = downloadCompat.advisories,
                    modifier = Modifier.padding(bottom = 10.dp),
                    testTag = "download_advisory_banner",
                )
            }

            DownloadManagerBulkBar(
                seasons = seasons,
                checkedEpisodes = checkedEpisodes,
                getSeasonEpisodes = ::getSeasonEpisodes,
                getEpisodeKey = ::getEpisodeKey,
                detectConflicts = ::detectConflicts,
                onShowConflicts = {
                    activeConflicts = it
                    showConflictDialog = true
                },
                startDownloads = { if (downloadAllowed) startDownloads() },
                primaryColor = primaryColor,
            )

            val franchiseDownloads =
                remember(allDownloads, seasons) {
                    allDownloads.filter { dl ->
                        seasons.any { it.id.toString() == dl.mediaId.value } &&
                            (
                                dl.status == DownloadStatus.DOWNLOADING ||
                                    dl.status == DownloadStatus.PENDING ||
                                    dl.status == DownloadStatus.COMPLETED
                            )
                    }
                }
            val isFranchiseDownloading =
                remember(franchiseDownloads) {
                    franchiseDownloads.any { it.status == DownloadStatus.DOWNLOADING || it.status == DownloadStatus.PENDING }
                }

            if (isFranchiseDownloading) {
                val overallFranchiseProgress =
                    remember(franchiseDownloads) {
                        franchiseDownloads.map { it.progress }.average().toFloat()
                    }
                val downloadingCount =
                    remember(franchiseDownloads) {
                        franchiseDownloads.count { it.status == DownloadStatus.DOWNLOADING || it.status == DownloadStatus.PENDING }
                    }
                Spacer(modifier = Modifier.height(12.dp))
                FranchiseProgressCard(
                    overallFranchiseProgress = overallFranchiseProgress,
                    downloadingCount = downloadingCount,
                    primaryColor = primaryColor,
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            DownloadManagerList(
                seasons = seasons,
                expandedSeasons = expandedSeasons,
                loadingSeasons = loadingSeasons,
                seasonSources = seasonSources,
                selectedVoiceovers = selectedVoiceovers,
                selectedQualities = selectedQualities,
                checkedEpisodes = checkedEpisodes,
                allDownloads = allDownloads,
                getSeasonEpisodes = ::getSeasonEpisodes,
                getEpisodeKey = ::getEpisodeKey,
                scope = scope,
                onLoadSources = { seasonId, name, russian ->
                    val result = component.getSources(seasonId, name, russian)
                    result.sources.filter { !it.isTorrent }
                },
                onDeleteDownload = { seasonId, episodeNumber ->
                    component.deleteDownload(seasonId, episodeNumber)
                },
                primaryColor = primaryColor,
                balancedStudios = balancedStudios,
                onResolveStudios = { sources ->
                    balancedStudios.putAll(
                        component.resolveBalancedStudios(sources.map { it.translationName }),
                    )
                },
                modifier = Modifier.weight(1f),
            )
        }
    }

    when {
        widthSizeClass.isAtLeastExpandedWidth -> {
            Dialog(
                onDismissRequest = onDismissRequest,
                properties = DialogProperties(usePlatformDefaultWidth = false),
            ) {
                Box(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .pointerInput(onDismissRequest) {
                                detectTapGestures { onDismissRequest() }
                            },
                    contentAlignment = Alignment.CenterEnd,
                ) {
                    Surface(
                        modifier =
                            modifier
                                .fillMaxHeight()
                                .widthIn(max = 460.dp)
                                .fillMaxWidth()
                                .pointerInput(Unit) {
                                    detectTapGestures { }
                                },
                        shape =
                            MaterialTheme.shapes.extraLarge.copy(
                                topEnd = ZeroCornerSize,
                                bottomEnd = ZeroCornerSize,
                            ),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        tonalElevation = 6.dp,
                    ) {
                        panelBody(Modifier.fillMaxSize().padding(24.dp))
                    }
                }
            }
        }
        widthSizeClass == ZenithWidthSizeClass.Medium -> {
            Dialog(onDismissRequest = onDismissRequest) {
                Surface(
                    modifier = modifier.fillMaxWidth().widthIn(max = 560.dp).heightIn(max = 640.dp),
                    shape = MaterialTheme.shapes.extraLarge,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    tonalElevation = 6.dp,
                ) {
                    panelBody(Modifier.fillMaxWidth().padding(24.dp))
                }
            }
        }
        else -> {
            val sheetState =
                rememberBottomSheetState(
                    initialValue = SheetValue.Hidden,
                    enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
                )
            ModalBottomSheet(
                onDismissRequest = onDismissRequest,
                sheetState = sheetState,
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                contentColor = MaterialTheme.colorScheme.onSurface,
                modifier = modifier,
            ) {
                panelBody(
                    Modifier
                        .fillMaxWidth()
                        .widthIn(max = 640.dp)
                        .align(Alignment.CenterHorizontally)
                        .padding(16.dp),
                )
            }
        }
    }
}
