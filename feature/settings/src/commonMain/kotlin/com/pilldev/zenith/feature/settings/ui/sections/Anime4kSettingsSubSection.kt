package com.pilldev.zenith.feature.settings.ui.sections
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pilldev.zenith.feature.settings.component.SettingsComponent
import org.jetbrains.compose.resources.stringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.settings_anime4k_cnn_upscale_desc
import zenith.core.ui.generated.resources.settings_anime4k_intensity_format
import zenith.core.ui.generated.resources.settings_anime4k_upscale_clarity_title
import kotlin.math.roundToInt

@Composable
public fun Anime4kSettingsSubSection(
    component: SettingsComponent,
    modifier: Modifier = Modifier,
) {
    val playerSettingsManager = component.playerSettingsManager
    val defaultShaders by playerSettingsManager.defaultShaders.collectAsState()
    val anime4kStrength by playerSettingsManager.anime4kStrength.collectAsState()
    val anime4kActive = defaultShaders.contains("Anime4K_Upscale_CNN_M_x2_Deblur")

    Column(modifier = modifier.fillMaxWidth()) {
        ListItem(
            modifier = Modifier,
            leadingContent = null,
            trailingContent = {
                Switch(
                    checked = anime4kActive,
                    onCheckedChange = {
                        playerSettingsManager.toggleDefaultShader(
                            "Anime4K_Upscale_CNN_M_x2_Deblur",
                            it,
                        )
                    },
                )
            },
            overlineContent = null,
            supportingContent = {
                Text(
                    stringResource(Res.string.settings_anime4k_cnn_upscale_desc),
                    style = MaterialTheme.typography.bodySmall,
                )
            },
            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
            headlineContent = {
                Text(
                    stringResource(Res.string.settings_anime4k_upscale_clarity_title),
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
        )
        if (anime4kActive) {
            val formattedStrength = remember(anime4kStrength) { ((anime4kStrength * 10).roundToInt() / 10.0).toString() }
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                Text(
                    text = stringResource(Res.string.settings_anime4k_intensity_format, formattedStrength),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Slider(
                    value = anime4kStrength,
                    onValueChange = {
                        playerSettingsManager.setAnime4kStrength(it)
                    },
                    valueRange = 0.0f..3.0f,
                    steps = 29,
                )
            }
        }
    }
}
