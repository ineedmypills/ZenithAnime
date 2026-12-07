package com.pilldev.zenith.feature.onboarding.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColor
import androidx.compose.animation.core.animateDp
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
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
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.pilldev.zenith.ui.components.AppIconVariant
import com.pilldev.zenith.ui.components.ZenithAppLogo
import com.pilldev.zenith.ui.components.zenithFocusRing
import com.pilldev.zenith.ui.components.zenithPointerHand
import com.pilldev.zenith.ui.layout.LocalWindowSizeClass
import com.pilldev.zenith.ui.layout.isCompactHeight
import com.pilldev.zenith.ui.theme.LocalEmphasizedTypography
import com.pilldev.zenith.ui.theme.LocalIsLowPerf
import com.pilldev.zenith.ui.theme.zenithExpressivePress
import com.pilldev.zenith.ui.theme.zenithMotion
import com.pilldev.zenith.ui.theme.zenithShapes
import org.jetbrains.compose.resources.stringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.action_login_google
import zenith.core.ui.generated.resources.app_name_caps
import zenith.core.ui.generated.resources.onboarding_accept_hint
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
    val cardShape = MaterialTheme.zenithShapes.extraLarge
    val infoShape = MaterialTheme.zenithShapes.large
    val buttonShape = CircleShape
    val isCompactHeight = LocalWindowSizeClass.current.isCompactHeight
    val motion = MaterialTheme.zenithMotion
    val reduceMotion = LocalIsLowPerf.current || motion.isReducedMotion
    val colorAnimSpec = if (reduceMotion) snap() else motion.defaultEffects<Color>()
    val cornerAnimSpec = if (reduceMotion) snap() else motion.fastSpatial<Dp>()
    val fadeAnimSpec = if (reduceMotion) snap() else motion.fastEffects<Float>()
    val expandAnimSpec = if (reduceMotion) snap() else motion.defaultSpatial<IntSize>()
    val acceptInteraction = remember { MutableInteractionSource() }
    val googleInteraction = remember { MutableInteractionSource() }
    val localInteraction = remember { MutableInteractionSource() }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.fillMaxWidth(),
    ) {
        ZenithAppLogo(
            size = if (isCompactHeight) 44.dp else 52.dp,
            variant = AppIconVariant.PRIMARY,
        )
        Spacer(modifier = Modifier.height(if (isCompactHeight) 8.dp else 12.dp))
        Text(
            text = stringResource(Res.string.app_name_caps),
            style =
                if (isCompactHeight) {
                    LocalEmphasizedTypography.current.headlineLarge
                } else {
                    LocalEmphasizedTypography.current.displaySmall
                },
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = stringResource(Res.string.onboarding_welcome),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(if (isCompactHeight) 12.dp else 18.dp))

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = cardShape,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Shield,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = stringResource(Res.string.onboarding_disclaimer),
                        style = LocalEmphasizedTypography.current.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                Text(
                    text = stringResource(Res.string.onboarding_disclaimer_text),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        val acceptTransition = updateTransition(targetState = isAccepted, label = "WelcomeAcceptTransition")
        val acceptanceCardContainerColor by acceptTransition.animateColor(
            transitionSpec = { colorAnimSpec },
            label = "WelcomeStepCardContainerColor",
        ) { accepted ->
            if (accepted) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            }
        }
        val acceptanceCardBorderColor by acceptTransition.animateColor(
            transitionSpec = { colorAnimSpec },
            label = "WelcomeStepCardBorderColor",
        ) { accepted ->
            if (accepted) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        }
        val acceptanceCardContentColor by acceptTransition.animateColor(
            transitionSpec = { colorAnimSpec },
            label = "WelcomeStepCardContentColor",
        ) { accepted ->
            if (accepted) {
                MaterialTheme.colorScheme.onPrimaryContainer
            } else {
                MaterialTheme.colorScheme.onSurface
            }
        }
        val acceptanceCornerRadius by acceptTransition.animateDp(
            transitionSpec = { cornerAnimSpec },
            label = "WelcomeStepCardCornerRadius",
        ) { accepted ->
            if (accepted) 22.dp else 16.dp
        }
        val acceptShape = RoundedCornerShape(acceptanceCornerRadius)

        Surface(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .zenithExpressivePress(acceptInteraction)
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
                    color = acceptanceCardContentColor,
                )
            }
        }

        AnimatedVisibility(
            visible = !isAccepted,
            enter = fadeIn(fadeAnimSpec) + expandVertically(expandAnimSpec),
            exit = fadeOut(fadeAnimSpec) + shrinkVertically(expandAnimSpec),
        ) {
            Text(
                text = stringResource(Res.string.onboarding_accept_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp),
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = onContinueLocally,
            interactionSource = localInteraction,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .zenithExpressivePress(localInteraction, enabled = isAccepted)
                    .zenithPointerHand(enabled = isAccepted)
                    .zenithFocusRing(
                        shape = buttonShape,
                        interactionSource = localInteraction,
                        enabled = isAccepted,
                        focusable = false,
                    ),
            shape = buttonShape,
            enabled = isAccepted,
        ) {
            Text(
                text = stringResource(Res.string.onboarding_continue_locally),
                style = LocalEmphasizedTypography.current.labelLarge,
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        FilledTonalButton(
            onClick = onGoogleSignIn,
            interactionSource = googleInteraction,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .zenithExpressivePress(googleInteraction, enabled = isAccepted)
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
            Icon(
                imageVector = Icons.Outlined.CloudSync,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(Res.string.action_login_google),
                style = LocalEmphasizedTypography.current.labelLarge,
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = infoShape,
            color = MaterialTheme.colorScheme.surfaceContainer,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 1.dp).size(18.dp),
                )
                Text(
                    text = stringResource(Res.string.onboarding_provider_backup_warning),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
