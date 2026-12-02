package com.pilldev.zenith.navigation

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.pilldev.zenith.ui.components.ZenithScaffold
import com.pilldev.zenith.ui.components.ZenithTooltip
import com.pilldev.zenith.ui.components.zenithFocusRing
import com.pilldev.zenith.ui.components.zenithPointerHand
import com.pilldev.zenith.ui.theme.LocalEmphasizedTypography
import org.jetbrains.compose.resources.stringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.back_content_description

public fun isSafeWebUrl(url: String?): Boolean {
    if (url.isNullOrBlank()) return false
    val lowercase = url.trim().lowercase()
    return lowercase.startsWith("https://") || lowercase.startsWith("http://")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
public fun WebAuthContent(
    component: WebAuthComponent,
    onBack: () -> Unit,
    onAuthSuccess: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val backInteraction = remember { MutableInteractionSource() }
    ZenithScaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        component.providerId,
                        style = LocalEmphasizedTypography.current.titleLarge,
                    )
                },
                navigationIcon = {
                    val backDescription = stringResource(Res.string.back_content_description)
                    ZenithTooltip(text = backDescription) {
                        IconButton(
                            onClick = onBack,
                            interactionSource = backInteraction,
                            modifier =
                                Modifier
                                    .minimumInteractiveComponentSize()
                                    .zenithPointerHand()
                                    .zenithFocusRing(
                                        shape = CircleShape,
                                        interactionSource = backInteraction,
                                        focusable = false,
                                    ),
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = backDescription,
                                tint = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                },
                colors =
                    TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        titleContentColor = MaterialTheme.colorScheme.onSurface,
                    ),
            )
        },
    ) { padding ->
        PlatformWebAuthBody(
            component = component,
            onAuthSuccess = onAuthSuccess,
            modifier = Modifier.padding(padding),
        )
    }
}

@Composable
internal expect fun PlatformWebAuthBody(
    component: WebAuthComponent,
    onAuthSuccess: () -> Unit,
    modifier: Modifier,
)
