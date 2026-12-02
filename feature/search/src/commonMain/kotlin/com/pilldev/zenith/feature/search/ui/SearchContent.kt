package com.pilldev.zenith.feature.search.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import com.arkivanov.decompose.extensions.compose.subscribeAsState
import com.pilldev.zenith.feature.search.component.SearchComponent
import com.pilldev.zenith.ui.theme.LocalIsLowPerf

@Composable
public fun SearchContent(
    component: SearchComponent,
    modifier: Modifier = Modifier,
) {
    val state by component.models.subscribeAsState()
    val isLowPerf = LocalIsLowPerf.current

    SearchScreen(
        component = component,
        state = state,
        isLowPerf = isLowPerf,
        modifier = modifier,
    )
}
