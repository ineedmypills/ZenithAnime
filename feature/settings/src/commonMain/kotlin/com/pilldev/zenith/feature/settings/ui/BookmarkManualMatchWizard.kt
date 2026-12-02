package com.pilldev.zenith.feature.settings.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.SuggestionChipDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pilldev.zenith.domain.model.BookmarkImportRecord
import com.pilldev.zenith.feature.settings.store.BookmarkImportStore
import com.pilldev.zenith.provider.model.UserMediaStatus
import com.pilldev.zenith.ui.components.ZenithGlassCard
import com.pilldev.zenith.ui.components.ZenithTooltip
import com.pilldev.zenith.ui.components.zenithPointerHand
import com.pilldev.zenith.ui.layout.LocalZenithWidthSizeClass
import com.pilldev.zenith.ui.layout.horizontalMargin
import org.jetbrains.compose.resources.stringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.bookmark_import_match_alt_names_header
import zenith.core.ui.generated.resources.bookmark_import_match_btn_finish
import zenith.core.ui.generated.resources.bookmark_import_match_btn_skip
import zenith.core.ui.generated.resources.bookmark_import_match_no_results
import zenith.core.ui.generated.resources.bookmark_import_match_search_placeholder
import zenith.core.ui.generated.resources.bookmark_import_match_source_header
import zenith.core.ui.generated.resources.bookmark_import_match_step_format
import zenith.core.ui.generated.resources.bookmark_import_match_wizard_title
import zenith.core.ui.generated.resources.close_content_description
import zenith.core.ui.generated.resources.status_completed
import zenith.core.ui.generated.resources.status_dropped
import zenith.core.ui.generated.resources.status_on_hold
import zenith.core.ui.generated.resources.status_planned
import zenith.core.ui.generated.resources.status_watching

@OptIn(ExperimentalMaterial3Api::class)
@Composable
public fun BookmarkManualMatchWizard(
    state: BookmarkImportStore.State,
    onIntent: (BookmarkImportStore.Intent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val record = state.currentMatchRecord ?: return
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
    val widthSizeClass = LocalZenithWidthSizeClass.current

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = stringResource(Res.string.bookmark_import_match_wizard_title),
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text =
                                stringResource(
                                    Res.string.bookmark_import_match_step_format,
                                    state.currentMatchIndex,
                                    state.totalUnmatchedCount,
                                ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                },
                navigationIcon = {
                    val closeDesc = stringResource(Res.string.close_content_description)
                    ZenithTooltip(text = closeDesc) {
                        IconButton(
                            onClick = { onIntent(BookmarkImportStore.Intent.CloseManualMatch) },
                            modifier = Modifier.zenithPointerHand(),
                        ) {
                            Icon(
                                Icons.Outlined.Close,
                                contentDescription = closeDesc,
                            )
                        }
                    }
                },
                actions = {
                    Button(
                        onClick = { onIntent(BookmarkImportStore.Intent.CloseManualMatch) },
                        modifier = Modifier.padding(end = 8.dp),
                        colors =
                            ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = MaterialTheme.colorScheme.primary,
                            ),
                    ) {
                        Text(stringResource(Res.string.bookmark_import_match_btn_finish))
                    }
                },
                scrollBehavior = scrollBehavior,
                colors =
                    TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                        scrolledContainerColor = MaterialTheme.colorScheme.surface,
                        titleContentColor = MaterialTheme.colorScheme.onBackground,
                    ),
            )
        },
        bottomBar = {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                ZenithGlassCard(
                    modifier = Modifier
                        .widthIn(max = 840.dp)
                        .fillMaxWidth()
                        .padding(horizontal = widthSizeClass.horizontalMargin, vertical = 16.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Button(
                            onClick = { onIntent(BookmarkImportStore.Intent.SkipMatch(record)) },
                            modifier = Modifier.fillMaxWidth(),
                            colors =
                                ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Outlined.ArrowForward,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(stringResource(Res.string.bookmark_import_match_btn_skip))
                            }
                        }
                    }
                }
            }
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 840.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(
                    horizontal = widthSizeClass.horizontalMargin,
                    vertical = 16.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                item(key = "match_source_card") {
                    SourceAnimeCard(
                        record = record,
                        onSelectQuery = { query ->
                            onIntent(BookmarkImportStore.Intent.SearchCatalog(query))
                        },
                    )
                }

                item(key = "match_search_field") {
                    OutlinedTextField(
                        value = state.searchQuery,
                        onValueChange = { onIntent(BookmarkImportStore.Intent.SearchCatalog(it)) },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(stringResource(Res.string.bookmark_import_match_search_placeholder)) },
                        placeholder = { Text(stringResource(Res.string.bookmark_import_match_search_placeholder)) },
                        leadingIcon = {
                            Icon(
                                Icons.Outlined.Search,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        },
                        trailingIcon = {
                            if (state.searchQuery.isNotEmpty()) {
                                val closeDesc = stringResource(Res.string.close_content_description)
                                ZenithTooltip(text = closeDesc) {
                                    IconButton(
                                        onClick = { onIntent(BookmarkImportStore.Intent.SearchCatalog("")) },
                                        modifier = Modifier.zenithPointerHand(),
                                    ) {
                                        Icon(
                                            Icons.Outlined.Close,
                                            contentDescription = closeDesc,
                                        )
                                    }
                                }
                            }
                        },
                        shape = MaterialTheme.shapes.medium,
                        colors =
                            OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                            ),
                        singleLine = true,
                    )
                }

                if (state.isSearching) {
                    item(key = "match_searching") {
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(32.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        }
                    }
                } else if (state.searchResults.isEmpty()) {
                    item(key = "match_empty") {
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(32.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = stringResource(Res.string.bookmark_import_match_no_results),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                } else {
                    items(state.searchResults, key = { it.id }) { anime ->
                        BookmarkMatchCandidateCard(
                            anime = anime,
                            onSelect = {
                                onIntent(BookmarkImportStore.Intent.ResolveMatch(record, anime))
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SourceAnimeCard(
    record: BookmarkImportRecord,
    onSelectQuery: (String) -> Unit,
) {
    val statusLabel =
        when (record.targetStatus) {
            UserMediaStatus.PLANNED -> stringResource(Res.string.status_planned)
            UserMediaStatus.WATCHING -> stringResource(Res.string.status_watching)
            UserMediaStatus.COMPLETED -> stringResource(Res.string.status_completed)
            UserMediaStatus.ON_HOLD -> stringResource(Res.string.status_on_hold)
            UserMediaStatus.DROPPED -> stringResource(Res.string.status_dropped)
        }

    ZenithGlassCard(
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(Res.string.bookmark_import_match_source_header),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = MaterialTheme.shapes.small,
                ) {
                    Text(
                        text = statusLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
            }

            Text(
                text = record.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )

            val originalTitle = record.originalTitle
            if (!originalTitle.isNullOrEmpty() && originalTitle != record.title) {
                Text(
                    text = stringResource(Res.string.bookmark_import_match_alt_names_header),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                SuggestionChip(
                    modifier = Modifier.zenithPointerHand(),
                    onClick = { onSelectQuery(originalTitle) },
                    label = {
                        Text(
                            text = originalTitle,
                            style = MaterialTheme.typography.labelSmall,
                        )
                    },
                    colors =
                        SuggestionChipDefaults.suggestionChipColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                            labelColor = MaterialTheme.colorScheme.primary,
                        ),
                    border = null,
                )
            }
        }
    }
}
