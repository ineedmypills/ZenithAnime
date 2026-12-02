package com.pilldev.zenith.feature.settings.ui

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pilldev.zenith.ui.components.zenithPointerHand

@Composable
internal fun <T> SettingsSegmentedButtonGroup(
    options: List<Pair<T, String>>,
    selectedOption: T,
    onOptionSelected: (T) -> Unit,
    modifier: Modifier = Modifier,
    isOptionEnabled: (T) -> Boolean = { true },
) {
    SingleChoiceSegmentedButtonRow(
        modifier = modifier.fillMaxWidth().padding(vertical = 8.dp),
    ) {
        options.forEachIndexed { index, (option, label) ->
            val enabled = isOptionEnabled(option)
            SegmentedButton(
                selected = option == selectedOption,
                onClick = { onOptionSelected(option) },
                modifier = Modifier.minimumInteractiveComponentSize().zenithPointerHand(enabled = enabled),
                shape = SegmentedButtonDefaults.itemShape(index = index, count = options.size),
                enabled = enabled,
            ) {
                Text(
                    text = label,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
