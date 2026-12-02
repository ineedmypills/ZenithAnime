package com.pilldev.zenith.feature.home.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import com.arkivanov.decompose.extensions.compose.subscribeAsState
import com.pilldev.zenith.feature.home.component.HomeComponent
import com.pilldev.zenith.ui.theme.LocalIsLowPerf

@Composable
public fun HomeContent(
    component: HomeComponent,
    modifier: Modifier = Modifier,
) {
    val state by component.models.subscribeAsState()
    val isLowPerf = LocalIsLowPerf.current

    HomeScreen(
        component = component,
        state = state,
        isLowPerf = isLowPerf,
        modifier = modifier.fillMaxSize(),
    )
}
