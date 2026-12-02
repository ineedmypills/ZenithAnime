package com.pilldev.zenith.feature.settings.ui.provider

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.dp
import com.pilldev.zenith.feature.settings.component.ProviderSettingsComponent
import com.pilldev.zenith.feature.settings.ui.SettingsHeader
import com.pilldev.zenith.provider.model.toSettingsSchema
import com.pilldev.zenith.ui.components.ExpressiveSectionHeader
import com.pilldev.zenith.ui.components.ZenithGlassCard
import com.pilldev.zenith.ui.components.ZenithScaffold
import com.pilldev.zenith.ui.layout.LocalZenithWidthSizeClass
import com.pilldev.zenith.ui.layout.horizontalMargin
import org.jetbrains.compose.resources.stringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.provider_settings_info_title
import zenith.core.ui.generated.resources.provider_settings_no_custom_desc
import zenith.core.ui.generated.resources.provider_settings_title_format

@OptIn(ExperimentalMaterial3Api::class)
@Composable
public fun ProviderSettingsScreen(
    component: ProviderSettingsComponent,
    onBack: () -> Unit,
    onNavigateToProviderSettings: (String) -> Unit,
    onNavigateToWebAuth: (String, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val providerId = component.providerId
    val widthSizeClass = LocalZenithWidthSizeClass.current
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()

    ZenithScaffold(
        modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            val displayTitle = component.provider?.manifest?.name ?: providerId
            SettingsHeader(
                title = stringResource(Res.string.provider_settings_title_format, displayTitle),
                onBack = onBack,
                scrollBehavior = scrollBehavior,
            )
        },
    ) { padding ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(top = padding.calculateTopPadding())
                    .padding(horizontal = widthSizeClass.horizontalMargin)
                    .verticalScroll(rememberScrollState()),
        ) {
            Spacer(modifier = Modifier.height(8.dp))

            val mirrors = component.getMirrors()
            val schema = component.provider?.settingsSchema
                ?: component.provider?.manifest?.toSettingsSchema()
            val supportedModes = component.provider
                ?.manifest
                ?.supportedModes
                .orEmpty()

            if (schema != null || mirrors.isNotEmpty() || supportedModes.size > 1) {
                DynamicProviderSettingsView(
                    component = component,
                )
            } else {
                ExpressiveSectionHeader(
                    text = stringResource(Res.string.provider_settings_info_title),
                )
                ZenithGlassCard(modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text(
                            text = stringResource(Res.string.provider_settings_no_custom_desc),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }

            if (component.isDebug) {
                Spacer(modifier = Modifier.height(24.dp))
                ProviderSelfTestCard(component = component)
            }

            Spacer(modifier = Modifier.height(48.dp))
        }
    }
}
