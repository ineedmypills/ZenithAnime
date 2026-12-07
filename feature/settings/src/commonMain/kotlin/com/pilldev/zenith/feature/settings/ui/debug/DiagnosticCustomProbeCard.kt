package com.pilldev.zenith.feature.settings.ui.debug

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Surface
import com.pilldev.zenith.ui.theme.zenithShapes
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.diagnostic_custom_probe_anime_id
import zenith.core.ui.generated.resources.diagnostic_custom_probe_checking
import zenith.core.ui.generated.resources.diagnostic_custom_probe_episode
import zenith.core.ui.generated.resources.diagnostic_custom_probe_run
import zenith.core.ui.generated.resources.diagnostic_custom_probe_source
import zenith.core.ui.generated.resources.diagnostic_custom_probe_source_hint
import zenith.core.ui.generated.resources.diagnostic_custom_probe_title
import zenith.core.ui.generated.resources.diagnostic_custom_probe_voiceover
import zenith.core.ui.generated.resources.diagnostic_custom_probe_voiceover_hint

@Composable
public fun DiagnosticCustomProbeCard(
    animeId: String,
    onAnimeIdChange: (String) -> Unit,
    sourceName: String,
    onSourceNameChange: (String) -> Unit,
    dubbingName: String,
    onDubbingNameChange: (String) -> Unit,
    episodeNumber: String,
    onEpisodeNumberChange: (String) -> Unit,
    onProbeSpecific: () -> Unit,
    isProbing: Boolean,
    isRunning: Boolean,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.zenithShapes.largeIncreased,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(Res.string.diagnostic_custom_probe_title),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = animeId,
                    onValueChange = onAnimeIdChange,
                    label = {
                        Text(
                            text = stringResource(Res.string.diagnostic_custom_probe_anime_id),
                            style = MaterialTheme.typography.labelSmall,
                        )
                    },
                    placeholder = { Text("54856", style = MaterialTheme.typography.bodySmall) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                    shape = MaterialTheme.shapes.medium,
                    singleLine = true,
                )
                OutlinedTextField(
                    value = sourceName,
                    onValueChange = onSourceNameChange,
                    label = {
                        Text(
                            text = stringResource(Res.string.diagnostic_custom_probe_source),
                            style = MaterialTheme.typography.labelSmall,
                        )
                    },
                    placeholder = {
                        Text(
                            text = stringResource(Res.string.diagnostic_custom_probe_source_hint),
                            style = MaterialTheme.typography.bodySmall,
                        )
                    },
                    modifier = Modifier.weight(1f),
                    shape = MaterialTheme.shapes.medium,
                    singleLine = true,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = dubbingName,
                    onValueChange = onDubbingNameChange,
                    label = {
                        Text(
                            text = stringResource(Res.string.diagnostic_custom_probe_voiceover),
                            style = MaterialTheme.typography.labelSmall,
                        )
                    },
                    placeholder = {
                        Text(
                            text = stringResource(Res.string.diagnostic_custom_probe_voiceover_hint),
                            style = MaterialTheme.typography.bodySmall,
                        )
                    },
                    modifier = Modifier.weight(1.5f),
                    shape = MaterialTheme.shapes.medium,
                    singleLine = true,
                )
                OutlinedTextField(
                    value = episodeNumber,
                    onValueChange = onEpisodeNumberChange,
                    label = {
                        Text(
                            text = stringResource(Res.string.diagnostic_custom_probe_episode),
                            style = MaterialTheme.typography.labelSmall,
                        )
                    },
                    placeholder = { Text("1", style = MaterialTheme.typography.bodySmall) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(0.8f),
                    shape = MaterialTheme.shapes.medium,
                    singleLine = true,
                )
            }

            Button(
                onClick = onProbeSpecific,
                enabled = !isProbing && !isRunning && animeId.isNotBlank() && sourceName.isNotBlank(),
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(
                        if (isProbing) {
                            Res.string.diagnostic_custom_probe_checking
                        } else {
                            Res.string.diagnostic_custom_probe_run
                        },
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}
