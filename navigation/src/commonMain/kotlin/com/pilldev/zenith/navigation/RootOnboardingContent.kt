package com.pilldev.zenith.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.pilldev.zenith.feature.onboarding.ui.OnboardingContent

@Composable
public fun RootOnboardingContent(
    child: RootComponent.Child.Onboarding,
    component: RootComponent,
    modifier: Modifier = Modifier,
) {
    OnboardingContent(
        component = child.component,
        onNavigateToHome = { component.navigateToMain() },
        modifier = modifier,
    )
}
