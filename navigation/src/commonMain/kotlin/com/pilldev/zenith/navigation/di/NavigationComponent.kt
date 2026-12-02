package com.pilldev.zenith.navigation.di

import com.arkivanov.decompose.ComponentContext
import com.pilldev.zenith.navigation.DefaultRootComponent

public interface NavigationComponent {
    public val rootComponentFactory: (ComponentContext, onBack: () -> Unit) -> DefaultRootComponent
}
