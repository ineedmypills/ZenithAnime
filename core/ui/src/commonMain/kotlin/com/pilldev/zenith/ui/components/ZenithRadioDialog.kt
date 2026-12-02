package com.pilldev.zenith.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pilldev.zenith.ui.theme.nestedCornerShape
import org.jetbrains.compose.resources.stringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.action_cancel
import zenith.core.ui.generated.resources.dialog_ok

public data class DialogOption(
    val id: String,
    val title: String,
    val description: String? = null,
    val isEnabled: Boolean = true,
    val disabledReason: String? = null,
)

@Composable
public fun ZenithRadioDialog(
    title: String,
    options: List<DialogOption>,
    selectedOptionId: String,
    onOptionSelected: (String) -> Unit,
    onDismissRequest: () -> Unit,
) {
    var pendingSelectedId by remember(selectedOptionId, options) { mutableStateOf(selectedOptionId) }
    val rowShape = nestedCornerShape(outerRadius = 28.dp, padding = 24.dp)

    AlertDialog(
        onDismissRequest = onDismissRequest,
        shape = MaterialTheme.shapes.extraLarge,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
            )
        },
        text = {
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .selectableGroup()
                        .verticalScroll(rememberScrollState()),
            ) {
                options.forEach { option ->
                    val isSelected = option.id == pendingSelectedId
                    val isOptionEnabled = option.isEnabled
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .clip(rowShape)
                                .selectable(
                                    selected = isSelected,
                                    enabled = isOptionEnabled,
                                    role = Role.RadioButton,
                                    onClick = {
                                        if (isOptionEnabled) {
                                            pendingSelectedId = option.id
                                        }
                                    },
                                ).padding(vertical = 10.dp, horizontal = 8.dp),
                    ) {
                        RadioButton(
                            selected = isSelected,
                            enabled = isOptionEnabled,
                            onClick = null,
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Column {
                            Text(
                                text = option.title,
                                style = MaterialTheme.typography.bodyLarge,
                                color = if (isOptionEnabled) {
                                    MaterialTheme.colorScheme.onSurface
                                } else {
                                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                                },
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                            )
                            if (option.description != null) {
                                Text(
                                    text = option.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isOptionEnabled) {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
                                    },
                                )
                            }
                            if (!isOptionEnabled && !option.disabledReason.isNullOrBlank()) {
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = option.disabledReason,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.error,
                                    fontWeight = FontWeight.Medium,
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onOptionSelected(pendingSelectedId)
                    onDismissRequest()
                },
            ) {
                Text(
                    text = stringResource(Res.string.dialog_ok),
                    fontWeight = FontWeight.SemiBold,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismissRequest) {
                Text(
                    text = stringResource(Res.string.action_cancel),
                    fontWeight = FontWeight.Medium,
                )
            }
        },
    )
}
