package com.pilldev.zenith.feature.onboarding.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.pilldev.zenith.ui.components.zenithFocusRing
import com.pilldev.zenith.ui.components.zenithPointerHand
import com.pilldev.zenith.ui.layout.LocalWindowSizeClass
import com.pilldev.zenith.ui.layout.isCompactHeight
import com.pilldev.zenith.ui.theme.LocalEmphasizedTypography
import com.pilldev.zenith.ui.theme.LocalIsLowPerf
import com.pilldev.zenith.ui.theme.zenithMotion
import com.pilldev.zenith.ui.theme.zenithShapes
import org.jetbrains.compose.resources.stringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.action_login_google
import zenith.core.ui.generated.resources.app_name_caps
import zenith.core.ui.generated.resources.onboarding_continue_locally
import zenith.core.ui.generated.resources.onboarding_disclaimer
import zenith.core.ui.generated.resources.onboarding_disclaimer_text
import zenith.core.ui.generated.resources.onboarding_i_accept
import zenith.core.ui.generated.resources.onboarding_provider_backup_warning
import zenith.core.ui.generated.resources.onboarding_welcome

@Composable
public fun WelcomeStep(
    isAccepted: Boolean,
    onAcceptedChange: (Boolean) -> Unit,
    onGoogleSignIn: () -> Unit,
    onContinueLocally: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cardShape = MaterialTheme.zenithShapes.largeIncreased
    val acceptShape = MaterialTheme.zenithShapes.large
    val buttonShape = CircleShape
    val isCompactHeight = LocalWindowSizeClass.current.isCompactHeight
    val colorAnimSpec =
        if (LocalIsLowPerf.current) {
            snap()
        } else {
            MaterialTheme.zenithMotion.defaultEffects<androidx.compose.ui.graphics.Color>()
        }
    val acceptInteraction = remember { MutableInteractionSource() }
    val googleInteraction = remember { MutableInteractionSource() }
    val localInteraction = remember { MutableInteractionSource() }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier,
    ) {
        Text(
            text = stringResource(Res.string.app_name_caps),
            style = if (isCompactHeight) {
                LocalEmphasizedTypography.current.displaySmall
            } else {
                LocalEmphasizedTypography.current.displayLarge
            },
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(bottom = 8.dp),
        )
        Text(
            text = stringResource(Res.string.onboarding_welcome),
            style = if (isCompactHeight) {
                LocalEmphasizedTypography.current.headlineSmall
            } else {
                LocalEmphasizedTypography.current.headlineMedium
            },
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.height(if (isCompactHeight) 16.dp else 32.dp))

        Text(
            text = stringResource(Res.string.onboarding_disclaimer),
            style = LocalEmphasizedTypography.current.labelLarge,
            color = MaterialTheme.colorScheme.primary,
        )
        Spacer(modifier = Modifier.height(12.dp))

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = cardShape,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
            Text(
                text = stringResource(Res.string.onboarding_disclaimer_text),
                modifier = Modifier.padding(24.dp),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        val acceptanceCardContainerColor by animateColorAsState(
            targetValue =
                if (isAccepted) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainerLow
                },
            animationSpec = colorAnimSpec,
            label = "WelcomeStepCardContainerColor",
        )
        val acceptanceCardBorderColor by animateColorAsState(
            targetValue =
                if (isAccepted) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.outlineVariant
                },
            animationSpec = colorAnimSpec,
            label = "WelcomeStepCardBorderColor",
        )

        Surface(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 64.dp)
                    .clip(acceptShape)
                    .zenithPointerHand()
                    .zenithFocusRing(
                        shape = acceptShape,
                        interactionSource = acceptInteraction,
                        focusable = false,
                    ).toggleable(
                        value = isAccepted,
                        role = Role.Checkbox,
                        interactionSource = acceptInteraction,
                        indication = LocalIndication.current,
                        onValueChange = onAcceptedChange,
                    ),
            color = acceptanceCardContainerColor,
            border = BorderStroke(1.dp, acceptanceCardBorderColor),
            shape = acceptShape,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            ) {
                Checkbox(
                    checked = isAccepted,
                    onCheckedChange = null,
                    colors =
                        CheckboxDefaults.colors(
                            checkedColor = MaterialTheme.colorScheme.primary,
                            uncheckedColor = MaterialTheme.colorScheme.outline,
                        ),
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = stringResource(Res.string.onboarding_i_accept),
                    style = LocalEmphasizedTypography.current.titleMedium,
                    color =
                        if (isAccepted) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                )
            }
        }

        Spacer(modifier = Modifier.height(28.dp))

        Text(
            text = stringResource(Res.string.onboarding_provider_backup_warning),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.padding(bottom = 16.dp),
        )

        Button(
            onClick = onGoogleSignIn,
            interactionSource = googleInteraction,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .zenithPointerHand(enabled = isAccepted)
                    .zenithFocusRing(
                        shape = buttonShape,
                        interactionSource = googleInteraction,
                        enabled = isAccepted,
                        focusable = false,
                    ),
            shape = buttonShape,
            enabled = isAccepted,
        ) {
            Text(
                text = stringResource(Res.string.action_login_google),
                style = LocalEmphasizedTypography.current.labelLarge,
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Button(
            onClick = onContinueLocally,
            interactionSource = localInteraction,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .zenithPointerHand(enabled = isAccepted)
                    .zenithFocusRing(
                        shape = buttonShape,
                        interactionSource = localInteraction,
                        enabled = isAccepted,
                        focusable = false,
                    ),
            shape = buttonShape,
            enabled = isAccepted,
            colors =
                ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                ),
        ) {
            Text(
                text = stringResource(Res.string.onboarding_continue_locally),
                style = LocalEmphasizedTypography.current.labelLarge,
            )
        }
    }
}
