package com.pilldev.zenith.feature.settings.ui.categories.providers

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.AssistChip
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.pilldev.zenith.ui.components.ZenithTooltip
import com.pilldev.zenith.ui.components.zenithPointerHand
import com.pilldev.zenith.ui.theme.nestedCornerShape
import com.pilldev.zenith.ui.theme.zenithShapes
import org.jetbrains.compose.resources.stringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.store_repo_card_copy_link
import zenith.core.ui.generated.resources.store_repo_card_delete
import zenith.core.ui.generated.resources.store_repo_card_error
import zenith.core.ui.generated.resources.store_repo_card_loading
import zenith.core.ui.generated.resources.store_repo_card_plugins
import zenith.core.ui.generated.resources.store_repo_card_refresh

public sealed interface RepoStatus {
    public data object Loading : RepoStatus

    public data class Ready(
        val pluginCount: Int,
        val description: String? = null,
        val iconUrl: String? = null,
    ) : RepoStatus

    public data class Error(
        val message: String
    ) : RepoStatus
}

public fun deriveRepoDisplayName(
    url: String,
    catalogName: String?
): String {
    if (!catalogName.isNullOrBlank()) return catalogName
    val clean = url.removePrefix("https://").removePrefix("http://")
    val host = clean.substringBefore('/')
    val fullPath = clean.substringAfter('/', "")
    val pathWithoutFile = if (fullPath.contains('/')) fullPath.substringBeforeLast('/') else ""
    val lastSegment = pathWithoutFile.substringAfterLast('/', "").trim()
    return if (lastSegment.isNotBlank()) {
        "$lastSegment ($host)"
    } else {
        host.ifBlank { url }
    }
}

@Composable
public fun ConnectedRepositoryCard(
    repoUrl: String,
    status: RepoStatus,
    repoName: String,
    onRefresh: () -> Unit,
    onDelete: () -> Unit,
    onCopyUrl: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cardShape = MaterialTheme.zenithShapes.largeIncreased
    val innerShape = nestedCornerShape(outerRadius = 20.dp, padding = 12.dp)

    OutlinedCard(
        modifier = modifier.fillMaxWidth(),
        shape = cardShape,
        colors = CardDefaults.outlinedCardColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    modifier = Modifier.size(48.dp),
                    shape = innerShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                ) {
                    val rawIconUrl = (status as? RepoStatus.Ready)?.iconUrl
                    val iconUrl = remember(rawIconUrl, repoUrl) {
                        if (rawIconUrl.isNullOrBlank()) {
                            null
                        } else if (rawIconUrl.startsWith("http://") || rawIconUrl.startsWith("https://")) {
                            rawIconUrl
                        } else {
                            val base = repoUrl.substringBeforeLast('/')
                            "$base/${rawIconUrl.removePrefix("/")}"
                        }
                    }
                    var hasError by remember(iconUrl) { mutableStateOf(false) }
                    if (!iconUrl.isNullOrBlank() && !hasError) {
                        AsyncImage(
                            model = iconUrl,
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize().clip(innerShape),
                            contentScale = ContentScale.Crop,
                            onError = { hasError = true },
                        )
                    } else {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Dns,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = repoName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(innerShape)
                            .zenithPointerHand()
                            .clickable(onClick = onCopyUrl)
                            .padding(horizontal = 4.dp),
                    ) {
                        Text(
                            text = repoUrl,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Outlined.ContentCopy,
                            contentDescription = stringResource(Res.string.store_repo_card_copy_link),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(12.dp),
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    val refreshDesc = stringResource(Res.string.store_repo_card_refresh)
                    ZenithTooltip(text = refreshDesc) {
                        IconButton(
                            onClick = onRefresh,
                            modifier = Modifier.minimumInteractiveComponentSize().zenithPointerHand(),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Refresh,
                                contentDescription = refreshDesc,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                    val deleteDesc = stringResource(Res.string.store_repo_card_delete)
                    ZenithTooltip(text = deleteDesc) {
                        IconButton(
                            onClick = onDelete,
                            modifier = Modifier.minimumInteractiveComponentSize().zenithPointerHand(),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = deleteDesc,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }

            val desc = (status as? RepoStatus.Ready)?.description
            if (!desc.isNullOrBlank()) {
                Text(
                    text = desc,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                when (status) {
                    is RepoStatus.Loading -> {
                        CircularProgressIndicator(
                            modifier = Modifier.size(14.dp),
                            strokeWidth = 2.dp,
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(Res.string.store_repo_card_loading),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    is RepoStatus.Ready -> {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = MaterialTheme.shapes.small,
                        ) {
                            Text(
                                text = stringResource(
                                    Res.string.store_repo_card_plugins,
                                    status.pluginCount,
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            )
                        }
                    }
                    is RepoStatus.Error -> {
                        AssistChip(
                            onClick = onRefresh,
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.ErrorOutline,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(14.dp),
                                )
                            },
                            label = {
                                Text(
                                    text = stringResource(Res.string.store_repo_card_error),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.error,
                                )
                            },
                        )
                        Text(
                            text = status.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}
