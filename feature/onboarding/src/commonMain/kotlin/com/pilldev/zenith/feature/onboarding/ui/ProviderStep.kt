package com.pilldev.zenith.feature.onboarding.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColor
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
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
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.pilldev.zenith.ui.components.ZenithTooltip
import com.pilldev.zenith.ui.components.zenithFocusRing
import com.pilldev.zenith.ui.components.zenithPointerHand
import com.pilldev.zenith.ui.theme.LocalEmphasizedTypography
import com.pilldev.zenith.ui.theme.LocalIsLowPerf
import com.pilldev.zenith.ui.theme.zenithExpressivePress
import com.pilldev.zenith.ui.theme.zenithMotion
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
import zenith.core.ui.generated.resources.onboarding_repo_url_invalid
import zenith.core.ui.generated.resources.onboarding_repo_url_label
import zenith.core.ui.generated.resources.onboarding_repo_with_url_desc
import zenith.core.ui.generated.resources.onboarding_start_zenith

private enum class ProviderStatusState {
    EMPTY,
    VALID,
    INVALID,
}

private fun isValidRepoUrlOrBlank(url: String): Boolean {
    val trimmed = url.trim()
    if (trimmed.isEmpty()) return true
    val lower = trimmed.lowercase()
    return (lower.startsWith("https://") || lower.startsWith("http://")) && trimmed.length > 10 && !trimmed.contains(' ')
}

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
    val cardShape = MaterialTheme.zenithShapes.extraLarge
    val statusShape = MaterialTheme.zenithShapes.largeIncreased
    val inputInteraction = remember { MutableInteractionSource() }
    val clearInteraction = remember { MutableInteractionSource() }
    val backInteraction = remember { MutableInteractionSource() }
    val finishInteraction = remember { MutableInteractionSource() }
    val skipInteraction = remember { MutableInteractionSource() }

    val trimmedUrl = repoUrl.trim()
    val hasUrl = trimmedUrl.isNotEmpty()
    val isUrlValid = isValidRepoUrlOrBlank(repoUrl)
    val hasInvalidUrl = hasUrl && !isUrlValid
    val statusState =
        when {
            hasInvalidUrl -> ProviderStatusState.INVALID
            hasUrl -> ProviderStatusState.VALID
            else -> ProviderStatusState.EMPTY
        }

    val motion = MaterialTheme.zenithMotion
    val reduceMotion = LocalIsLowPerf.current || motion.isReducedMotion
    val colorAnimSpec = if (reduceMotion) snap() else motion.fastEffects<Color>()
    val fadeSpec = if (reduceMotion) snap() else motion.fastEffects<Float>()
    val scaleSpec = if (reduceMotion) snap() else motion.fastSpatial<Float>()
    val expandSpec = if (reduceMotion) snap() else motion.defaultSpatial<IntSize>()

    val statusTransition = updateTransition(targetState = statusState, label = "ProviderStatusTransition")
    val statusContainerColor by statusTransition.animateColor(
        transitionSpec = { colorAnimSpec },
        label = "ProviderStatusContainerColor",
    ) { target ->
        when (target) {
            ProviderStatusState.INVALID -> MaterialTheme.colorScheme.errorContainer
            ProviderStatusState.VALID -> MaterialTheme.colorScheme.primaryContainer
            ProviderStatusState.EMPTY -> MaterialTheme.colorScheme.surfaceContainerLow
        }
    }
    val statusContentColor by statusTransition.animateColor(
        transitionSpec = { colorAnimSpec },
        label = "ProviderStatusContentColor",
    ) { target ->
        when (target) {
            ProviderStatusState.INVALID -> MaterialTheme.colorScheme.onErrorContainer
            ProviderStatusState.VALID -> MaterialTheme.colorScheme.onPrimaryContainer
            ProviderStatusState.EMPTY -> MaterialTheme.colorScheme.onSurfaceVariant
        }
    }
    val statusIconTint by statusTransition.animateColor(
        transitionSpec = { colorAnimSpec },
        label = "ProviderStatusIconTint",
    ) { target ->
        when (target) {
            ProviderStatusState.INVALID -> MaterialTheme.colorScheme.onErrorContainer
            ProviderStatusState.VALID -> MaterialTheme.colorScheme.onPrimaryContainer
            ProviderStatusState.EMPTY -> MaterialTheme.colorScheme.primary
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(Res.string.onboarding_repo_picker_title),
            style = LocalEmphasizedTypography.current.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = stringResource(Res.string.onboarding_repo_picker_desc),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(20.dp))

        Surface(
            modifier = Modifier.fillMaxWidth().animateContentSize(animationSpec = expandSpec),
            shape = cardShape,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Dns,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = stringResource(Res.string.onboarding_repo_url_label),
                        style = LocalEmphasizedTypography.current.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }

                OutlinedTextField(
                    value = repoUrl,
                    onValueChange = onRepoUrlChange,
                    label = { Text(stringResource(Res.string.onboarding_repo_url_label)) },
                    placeholder = { Text(stringResource(Res.string.onboarding_repo_url_hint)) },
                    isError = hasInvalidUrl,
                    supportingText =
                        if (hasInvalidUrl) {
                            { Text(stringResource(Res.string.onboarding_repo_url_invalid)) }
                        } else {
                            null
                        },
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
                        AnimatedVisibility(
                            visible = repoUrl.isNotBlank(),
                            enter = fadeIn(fadeSpec) + scaleIn(scaleSpec, initialScale = 0.8f),
                            exit = fadeOut(fadeSpec) + scaleOut(scaleSpec, targetScale = 0.8f),
                        ) {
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
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Surface(
            modifier = Modifier.fillMaxWidth().animateContentSize(animationSpec = expandSpec),
            shape = statusShape,
            color = statusContainerColor,
        ) {
            AnimatedContent(
                targetState = statusState,
                transitionSpec = { fadeIn(fadeSpec) togetherWith fadeOut(fadeSpec) },
                label = "ProviderStatusContent",
            ) { targetStatus ->
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Icon(
                        imageVector =
                            when (targetStatus) {
                                ProviderStatusState.INVALID -> Icons.Outlined.ErrorOutline
                                ProviderStatusState.VALID -> Icons.Outlined.CheckCircle
                                ProviderStatusState.EMPTY -> Icons.Outlined.Info
                            },
                        contentDescription = null,
                        tint = statusIconTint,
                        modifier = Modifier.padding(top = 1.dp).size(22.dp),
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text =
                            when (targetStatus) {
                                ProviderStatusState.INVALID -> stringResource(Res.string.onboarding_repo_url_invalid)
                                ProviderStatusState.VALID -> stringResource(Res.string.onboarding_repo_with_url_desc)
                                ProviderStatusState.EMPTY -> stringResource(Res.string.onboarding_repo_empty_desc)
                            },
                        style = MaterialTheme.typography.bodyMedium,
                        color = statusContentColor,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FilledTonalButton(
                onClick = onBack,
                interactionSource = backInteraction,
                shape = buttonShape,
                modifier =
                    Modifier
                        .weight(1f)
                        .heightIn(min = 52.dp)
                        .zenithExpressivePress(backInteraction)
                        .zenithPointerHand()
                        .zenithFocusRing(
                            shape = buttonShape,
                            interactionSource = backInteraction,
                            focusable = false,
                        ),
            ) {
                Text(
                    text = stringResource(Res.string.onboarding_back),
                    style = LocalEmphasizedTypography.current.labelLarge,
                )
            }

            Button(
                onClick = onFinish,
                enabled = !hasInvalidUrl,
                interactionSource = finishInteraction,
                shape = buttonShape,
                modifier =
                    Modifier
                        .weight(2f)
                        .heightIn(min = 52.dp)
                        .zenithExpressivePress(finishInteraction, enabled = !hasInvalidUrl)
                        .zenithPointerHand(enabled = !hasInvalidUrl)
                        .zenithFocusRing(
                            shape = buttonShape,
                            interactionSource = finishInteraction,
                            enabled = !hasInvalidUrl,
                            focusable = false,
                        ),
            ) {
                AnimatedContent(
                    targetState = hasUrl,
                    transitionSpec = { fadeIn(fadeSpec) togetherWith fadeOut(fadeSpec) },
                    label = "ProviderPrimaryButtonLabel",
                ) { targetHasUrl ->
                    Text(
                        text =
                            if (targetHasUrl) {
                                stringResource(Res.string.onboarding_repo_connect_and_finish)
                            } else {
                                stringResource(Res.string.onboarding_start_zenith)
                            },
                        style = LocalEmphasizedTypography.current.labelLarge,
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = repoUrl.isNotBlank(),
            enter = fadeIn(fadeSpec) + expandVertically(expandSpec),
            exit = fadeOut(fadeSpec) + shrinkVertically(expandSpec),
        ) {
            TextButton(
                onClick = onSkip,
                interactionSource = skipInteraction,
                shape = buttonShape,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                        .heightIn(min = 48.dp)
                        .zenithExpressivePress(skipInteraction)
                        .zenithPointerHand()
                        .zenithFocusRing(
                            shape = buttonShape,
                            interactionSource = skipInteraction,
                            focusable = false,
                        ),
            ) {
                Text(
                    text = stringResource(Res.string.onboarding_repo_skip_button),
                    style = LocalEmphasizedTypography.current.labelLarge,
                )
            }
        }
    }
}
