package com.pilldev.zenith.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import com.pilldev.zenith.ui.haptic.HapticType
import com.pilldev.zenith.ui.haptic.LocalHapticManager
import sh.calvin.reorderable.ReorderableColumn

@Composable
public fun <T> DraggableProviderList(
    items: List<T>,
    onMove: (fromIndex: Int, toIndex: Int) -> Unit,
    onDragEnd: () -> Unit,
    modifier: Modifier = Modifier,
    key: ((item: T) -> Any)? = null,
    itemContent: @Composable (item: T, isDragging: Boolean) -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val hapticManager = LocalHapticManager.current

    ReorderableColumn(
        list = items,
        onSettle = { fromIndex, toIndex ->
            onMove(fromIndex, toIndex)
            onDragEnd()
        },
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) { index, item, isDragging ->
        val itemKey = key?.invoke(item) ?: index
        key(itemKey) {
            ReorderableItem {
                Box(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .longPressDraggableHandle(
                                onDragStarted = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    hapticManager.performHapticFeedback(HapticType.LONG_PRESS)
                                },
                            ),
                ) {
                    itemContent(item, isDragging)
                }
            }
        }
    }
}
