package com.pilldev.zenith.feature.details.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TriStateCheckbox
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.dp
import com.pilldev.zenith.ui.components.zenithFocusRing
import com.pilldev.zenith.ui.components.zenithPointerHand
import org.jetbrains.compose.resources.stringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.action_download
import zenith.core.ui.generated.resources.download_all_seasons_title
import zenith.core.ui.generated.resources.download_all_selected_format

@Composable
internal fun DownloadAllSeasonsBar(
    allSeasonsState: ToggleableState,
    checkedEpisodesCount: Int,
    totalEpisodesCount: Int,
    onToggleAll: () -> Unit,
    onStartDownloads: () -> Unit,
    primaryColor: Color,
) {
    val toggleInteraction = remember { MutableInteractionSource() }
    val downloadInteraction = remember { MutableInteractionSource() }
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.medium)
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TriStateCheckbox(
            state = allSeasonsState,
            onClick = onToggleAll,
            interactionSource = toggleInteraction,
            modifier =
                Modifier
                    .minimumInteractiveComponentSize()
                    .zenithPointerHand()
                    .zenithFocusRing(
                        shape = CircleShape,
                        interactionSource = toggleInteraction,
                        focusable = false,
                    ),
        )

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(Res.string.download_all_seasons_title),
                style = MaterialTheme.typography.bodyLarge,
            )
            Text(
                text = stringResource(
                    Res.string.download_all_selected_format,
                    checkedEpisodesCount,
                    totalEpisodesCount,
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Button(
            onClick = onStartDownloads,
            enabled = checkedEpisodesCount > 0,
            interactionSource = downloadInteraction,
            colors =
                ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
            modifier =
                Modifier
                    .zenithPointerHand(enabled = checkedEpisodesCount > 0)
                    .zenithFocusRing(
                        shape = CircleShape,
                        interactionSource = downloadInteraction,
                        focusable = false,
                    ),
        ) {
            Text(text = stringResource(Res.string.action_download))
        }
    }
}
