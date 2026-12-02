package com.pilldev.zenith.feature.details.ui.components

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.pilldev.zenith.ui.components.ZenithTooltip
import com.pilldev.zenith.ui.components.zenithFocusRing
import com.pilldev.zenith.ui.components.zenithPointerHand
import org.jetbrains.compose.resources.stringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.close_content_description
import zenith.core.ui.generated.resources.download_manager_subtitle
import zenith.core.ui.generated.resources.download_manager_title

@Composable
internal fun DownloadHeader(onDismissRequest: () -> Unit) {
    val closeInteraction = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(Res.string.download_manager_title),
                style = MaterialTheme.typography.titleLarge,
            )
            Text(
                text = stringResource(Res.string.download_manager_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        val closeLabel = stringResource(Res.string.close_content_description)
        ZenithTooltip(text = closeLabel) {
            IconButton(
                onClick = onDismissRequest,
                interactionSource = closeInteraction,
                modifier =
                    Modifier
                        .size(48.dp)
                        .zenithPointerHand()
                        .zenithFocusRing(
                            shape = CircleShape,
                            interactionSource = closeInteraction,
                            focusable = false,
                        ),
            ) {
                Icon(
                    Icons.Default.Close,
                    contentDescription = closeLabel,
                )
            }
        }
    }
}
