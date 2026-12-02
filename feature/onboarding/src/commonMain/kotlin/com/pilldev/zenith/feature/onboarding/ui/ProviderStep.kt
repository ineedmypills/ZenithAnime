package com.pilldev.zenith.feature.onboarding.ui

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.pilldev.zenith.ui.components.ZenithGlassCard
import com.pilldev.zenith.ui.components.ZenithTooltip
import com.pilldev.zenith.ui.components.zenithFocusRing
import com.pilldev.zenith.ui.components.zenithPointerHand
import com.pilldev.zenith.ui.theme.LocalEmphasizedTypography
import com.pilldev.zenith.ui.theme.zenithShapes
import org.jetbrains.compose.resources.stringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.close_content_description
import zenith.core.ui.generated.resources.onboarding_back
import zenith.core.ui.generated.resources.onboarding_repo_connect_and_finish
import zenith.core.ui.generated.resources.onboarding_repo_empty_desc
import zenith.core.ui.generated.resources.onboarding_repo_picker_desc
import zenith.core.ui.generated.resources.onboarding_repo_picker_title
import zenith.core.ui.generated.resources.onboarding_repo_skip_button
import zenith.core.ui.generated.resources.onboarding_repo_url_hint
import zenith.core.ui.generated.resources.onboarding_repo_url_label
import zenith.core.ui.generated.resources.onboarding_repo_with_url_desc
import zenith.core.ui.generated.resources.onboarding_start_zenith

@Composable
public fun ProviderStep(
    repoUrl: String,
    onRepoUrlChange: (String) -> Unit,
    onFinish: () -> Unit,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier,
    onBack: () -> Unit = {},
) {
    val buttonShape = CircleShape
    val inputInteraction = remember { MutableInteractionSource() }
    val clearInteraction = remember { MutableInteractionSource() }
    val backInteraction = remember { MutableInteractionSource() }
    val finishInteraction = remember { MutableInteractionSource() }
    val skipInteraction = remember { MutableInteractionSource() }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(bottom = 8.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.Dns,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(32.dp),
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column {
                Text(
                    text = stringResource(Res.string.onboarding_repo_picker_title),
                    style = LocalEmphasizedTypography.current.titleLarge,
                )
                Text(
                    text = stringResource(Res.string.onboarding_repo_picker_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        OutlinedTextField(
            value = repoUrl,
            onValueChange = onRepoUrlChange,
            label = { Text(stringResource(Res.string.onboarding_repo_url_label)) },
            placeholder = { Text(stringResource(Res.string.onboarding_repo_url_hint)) },
            interactionSource = inputInteraction,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .zenithFocusRing(
                        shape = MaterialTheme.shapes.small,
                        interactionSource = inputInteraction,
                        focusable = false,
                    ),
            singleLine = true,
            colors =
                OutlinedTextFieldDefaults.colors(
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                ),
            trailingIcon = {
                if (repoUrl.isNotBlank()) {
                    val closeLabel = stringResource(Res.string.close_content_description)
                    ZenithTooltip(text = closeLabel) {
                        IconButton(
                            onClick = { onRepoUrlChange("") },
                            interactionSource = clearInteraction,
                            modifier =
                                Modifier
                                    .minimumInteractiveComponentSize()
                                    .zenithPointerHand()
                                    .zenithFocusRing(
                                        shape = CircleShape,
                                        interactionSource = clearInteraction,
                                        focusable = false,
                                    ),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = closeLabel,
                            )
                        }
                    }
                }
            },
        )

        ZenithGlassCard(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.zenithShapes.largeIncreased,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = if (repoUrl.isNotBlank()) Icons.Outlined.CheckCircle else Icons.Outlined.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp),
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = if (repoUrl.isNotBlank()) {
                        stringResource(Res.string.onboarding_repo_with_url_desc)
                    } else {
                        stringResource(Res.string.onboarding_repo_empty_desc)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedButton(
                onClick = onBack,
                interactionSource = backInteraction,
                shape = buttonShape,
                modifier =
                    Modifier
                        .weight(1f)
                        .heightIn(min = 56.dp)
                        .zenithPointerHand()
                        .zenithFocusRing(
                            shape = buttonShape,
                            interactionSource = backInteraction,
                            focusable = false,
                        ),
            ) {
                Text(stringResource(Res.string.onboarding_back))
            }

            Button(
                onClick = onFinish,
                interactionSource = finishInteraction,
                shape = buttonShape,
                modifier =
                    Modifier
                        .weight(2f)
                        .heightIn(min = 56.dp)
                        .zenithPointerHand()
                        .zenithFocusRing(
                            shape = buttonShape,
                            interactionSource = finishInteraction,
                            focusable = false,
                        ),
            ) {
                Text(
                    if (repoUrl.isNotBlank()) {
                        stringResource(Res.string.onboarding_repo_connect_and_finish)
                    } else {
                        stringResource(Res.string.onboarding_start_zenith)
                    },
                )
            }
        }

        if (repoUrl.isNotBlank()) {
            TextButton(
                onClick = onSkip,
                interactionSource = skipInteraction,
                shape = buttonShape,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .zenithPointerHand()
                        .zenithFocusRing(
                            shape = buttonShape,
                            interactionSource = skipInteraction,
                            focusable = false,
                        ),
            ) {
                Text(stringResource(Res.string.onboarding_repo_skip_button))
            }
        }
    }
}
