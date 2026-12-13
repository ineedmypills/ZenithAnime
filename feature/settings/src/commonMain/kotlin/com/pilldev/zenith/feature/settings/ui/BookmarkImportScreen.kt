package com.pilldev.zenith.feature.settings.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.arkivanov.decompose.extensions.compose.subscribeAsState
import com.pilldev.zenith.domain.model.BookmarkImportRecord
import com.pilldev.zenith.feature.settings.component.BookmarkImportComponent
import com.pilldev.zenith.feature.settings.store.BookmarkImportStore
import com.pilldev.zenith.feature.settings.ui.categories.providers.ImportProviderSelectionSection
import com.pilldev.zenith.feature.settings.ui.categories.providers.ImportTimelineCard
import com.pilldev.zenith.ui.components.ZenithGlassCard
import com.pilldev.zenith.ui.components.ZenithScaffold
import com.pilldev.zenith.ui.components.zenithPointerHand
import com.pilldev.zenith.ui.layout.LocalZenithWidthSizeClass
import com.pilldev.zenith.ui.layout.NavigationSuiteType
import com.pilldev.zenith.ui.layout.horizontalMargin
import com.pilldev.zenith.ui.layout.rememberNavigationSuiteType
import org.jetbrains.compose.resources.stringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.bookmark_import_btn_choose
import zenith.core.ui.generated.resources.bookmark_import_btn_start
import zenith.core.ui.generated.resources.bookmark_import_file_picker_title
import zenith.core.ui.generated.resources.bookmark_import_file_section
import zenith.core.ui.generated.resources.bookmark_import_filter_all
import zenith.core.ui.generated.resources.bookmark_import_filter_duplicate
import zenith.core.ui.generated.resources.bookmark_import_filter_error
import zenith.core.ui.generated.resources.bookmark_import_filter_fallback
import zenith.core.ui.generated.resources.bookmark_import_filter_success
import zenith.core.ui.generated.resources.bookmark_import_no_file_chosen
import zenith.core.ui.generated.resources.bookmark_import_parsed_lines
import zenith.core.ui.generated.resources.bookmark_import_results_header
import zenith.core.ui.generated.resources.bookmark_import_title

@OptIn(ExperimentalMaterial3Api::class)
@Composable
public fun BookmarkImportScreen(
    component: BookmarkImportComponent,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by component.models.subscribeAsState()

    if (state.isManualMatching && state.currentMatchRecord != null) {
        BookmarkManualMatchWizard(
            state = state,
            onIntent = component::onIntent,
            modifier = modifier,
        )
        return
    }

    val pickerTitle = stringResource(Res.string.bookmark_import_file_picker_title)
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
    val widthSizeClass = LocalZenithWidthSizeClass.current
    val isNavRail = rememberNavigationSuiteType() == NavigationSuiteType.NavigationRail
    val pickFile =
        com.pilldev.zenith.ui.file.rememberFilePicker(title = pickerTitle) { result ->
            component.onIntent(BookmarkImportStore.Intent.SelectFile(result.bytes, result.fileName, result.extension))
        }

    ZenithScaffold(
        modifier = modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            SettingsHeader(
                title = stringResource(Res.string.bookmark_import_title),
                onBack = onBack,
                scrollBehavior = scrollBehavior,
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = innerPadding.calculateTopPadding()),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                modifier =
                    Modifier
                        .widthIn(max = 840.dp)
                        .fillMaxSize(),
                contentPadding = PaddingValues(
                    start = widthSizeClass.horizontalMargin,
                    top = 16.dp,
                    end = widthSizeClass.horizontalMargin,
                    bottom = com.pilldev.zenith.ui.layout
                        .zenithBottomContentPadding(),
                ),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                item(key = "import_provider_selection") {
                    ImportProviderSelectionSection(
                        providers = state.availableProviders,
                        selectedId = state.selectedProviderId,
                        onSelect = { component.onIntent(BookmarkImportStore.Intent.SelectProvider(it)) },
                        onOpenStore = onBack,
                    )
                }

                val selectedProvider = state.selectedProvider
                val instructions = selectedProvider?.instructions.orEmpty()
                item(key = "import_instructions") {
                    if (instructions.isNotEmpty()) {
                        ImportTimelineCard(instructions = instructions)
                    } else {
                        InstructionsCard()
                    }
                }

                item(key = "import_file_card") {
                    Text(
                        text = stringResource(Res.string.bookmark_import_file_section),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                    )
                    ZenithGlassCard {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            val fileName = state.fileName
                            if (fileName != null) {
                                ListItem(
                                    modifier = Modifier.padding(0.dp),
                                    leadingContent = {
                                        Icon(
                                            Icons.Outlined.FolderOpen,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                        )
                                    },
                                    supportingContent = {
                                        val sourceInfo = state.sourceName?.let { "$it • " }.orEmpty()
                                        Text(
                                            sourceInfo +
                                                stringResource(
                                                    Res.string.bookmark_import_parsed_lines,
                                                    state.totalCount,
                                                ),
                                        )
                                    },
                                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                                    headlineContent = {
                                        Text(
                                            fileName,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    },
                                )
                            } else {
                                Text(
                                    text = stringResource(Res.string.bookmark_import_no_file_chosen),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Button(
                                    onClick = pickFile,
                                    modifier = Modifier.weight(1f),
                                    enabled = !state.isImporting && (state.availableProviders.isEmpty() || selectedProvider != null),
                                    colors =
                                        ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                            contentColor = MaterialTheme.colorScheme.primary,
                                        ),
                                ) {
                                    Text(stringResource(Res.string.bookmark_import_btn_choose))
                                }

                                if (state.fileBytes != null) {
                                    Button(
                                        onClick = { component.onIntent(BookmarkImportStore.Intent.StartImport) },
                                        modifier = Modifier.weight(1f),
                                        enabled = !state.isImporting,
                                    ) {
                                        Text(stringResource(Res.string.bookmark_import_btn_start))
                                    }
                                }
                            }
                        }
                    }
                }

                if (state.isImporting) {
                    item(key = "import_progress") {
                        ProgressSection(state)
                    }
                }

                if (state.records.isNotEmpty()) {
                    item(key = "import_summary") {
                        SummarySection(
                            state = state,
                            onStartManualMatch = { component.onIntent(BookmarkImportStore.Intent.StartManualMatch) },
                        )
                    }

                    item(key = "import_filters") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = stringResource(Res.string.bookmark_import_results_header),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                            )
                            ResultFilterChips(
                                state = state,
                                onFilter = { filter ->
                                    component.onIntent(BookmarkImportStore.Intent.SetFilter(filter))
                                },
                            )
                        }
                    }

                    val visibleRecords =
                        state.records.filter { record ->
                            when (state.activeFilter) {
                                BookmarkImportStore.ResultFilter.SUCCESS -> record.resultStatus == BookmarkImportRecord.ImportStatus.SUCCESS
                                BookmarkImportStore.ResultFilter.UNMATCHED -> record.resultStatus == BookmarkImportRecord.ImportStatus.UNMATCHED
                                BookmarkImportStore.ResultFilter.DUPLICATE -> record.resultStatus == BookmarkImportRecord.ImportStatus.ALREADY_EXISTS
                                BookmarkImportStore.ResultFilter.ERROR -> record.resultStatus == BookmarkImportRecord.ImportStatus.ERROR
                                null -> true
                            }
                        }

                    items(visibleRecords, key = { it.index }) { record ->
                        RecordRow(record = record)
                    }
                }

                state.error?.let { err ->
                    item(key = "import_error") {
                        ZenithGlassCard(
                            containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.1f),
                            borderColor = MaterialTheme.colorScheme.error.copy(alpha = 0.3f),
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    Icons.Outlined.ErrorOutline,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                )
                                Text(
                                    text = err,
                                    color = MaterialTheme.colorScheme.error,
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ResultFilterChips(
    state: BookmarkImportStore.State,
    onFilter: (BookmarkImportStore.ResultFilter?) -> Unit,
) {
    data class ChipDef(
        val filter: BookmarkImportStore.ResultFilter?,
        val label: String,
        val count: Int,
    )

    val chips =
        listOf(
            ChipDef(null, stringResource(Res.string.bookmark_import_filter_all), state.records.size),
            ChipDef(BookmarkImportStore.ResultFilter.SUCCESS, stringResource(Res.string.bookmark_import_filter_success), state.successCount),
            ChipDef(BookmarkImportStore.ResultFilter.UNMATCHED, stringResource(Res.string.bookmark_import_filter_fallback), state.unmatchedCount),
            ChipDef(BookmarkImportStore.ResultFilter.DUPLICATE, stringResource(Res.string.bookmark_import_filter_duplicate), state.existsCount),
            ChipDef(BookmarkImportStore.ResultFilter.ERROR, stringResource(Res.string.bookmark_import_filter_error), state.errorCount),
        )

    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(chips, key = { it.label }) { chip ->
            FilterChip(
                modifier = Modifier.zenithPointerHand(),
                selected = state.activeFilter == chip.filter,
                onClick = { onFilter(chip.filter) },
                label = { Text("${chip.label} (${chip.count})") },
            )
        }
    }
}
