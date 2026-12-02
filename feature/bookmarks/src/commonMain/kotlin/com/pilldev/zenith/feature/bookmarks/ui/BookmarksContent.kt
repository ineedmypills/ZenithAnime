package com.pilldev.zenith.feature.bookmarks.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.arkivanov.decompose.extensions.compose.subscribeAsState
import com.pilldev.zenith.feature.bookmarks.component.BookmarksComponent
import com.pilldev.zenith.ui.theme.LocalIsLowPerf

@Composable
public fun BookmarksContent(
    component: BookmarksComponent,
    modifier: Modifier = Modifier,
) {
    val state by component.models.subscribeAsState()
    val isLowPerf = LocalIsLowPerf.current

    val filteredBookmarks =
        remember(state.bookmarks, state.selectedStatus) {
            if (state.selectedStatus == "all") {
                state.bookmarks
            } else {
                state.bookmarks.filter { it.status == state.selectedStatus }
            }
        }

    BookmarksScreen(
        component = component,
        state = state,
        filteredBookmarks = filteredBookmarks,
        isLowPerf = isLowPerf,
        modifier = modifier,
    )
}
