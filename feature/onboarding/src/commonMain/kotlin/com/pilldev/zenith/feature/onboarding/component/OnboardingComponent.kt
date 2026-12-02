package com.pilldev.zenith.feature.onboarding.component

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.value.Value
import com.arkivanov.mvikotlin.core.instancekeeper.getStore
import com.arkivanov.mvikotlin.extensions.coroutines.labels
import com.pilldev.zenith.domain.repository.AppDispatchers
import com.pilldev.zenith.domain.repository.DriveSyncRepository
import com.pilldev.zenith.feature.onboarding.store.OnboardingStore
import com.pilldev.zenith.feature.onboarding.store.OnboardingStoreFactory
import com.pilldev.zenith.ui.decompose.asValue
import kotlinx.coroutines.flow.Flow
import me.tatarka.inject.annotations.Assisted
import me.tatarka.inject.annotations.Inject

public interface OnboardingComponent {
    public val models: Value<OnboardingStore.State>
    public val labels: Flow<OnboardingStore.Label>

    public fun onIntent(intent: OnboardingStore.Intent)

    public fun getGoogleAuthUrl(): String?
}

public class DefaultOnboardingComponent
    @Inject
    constructor(
        @Assisted componentContext: ComponentContext,
        storeFactory: OnboardingStoreFactory,
        private val driveSyncRepository: DriveSyncRepository,
        private val appDispatchers: AppDispatchers,
    ) : OnboardingComponent,
        ComponentContext by componentContext {
        private val store = instanceKeeper.getStore { storeFactory.create() }

        override val models: Value<OnboardingStore.State> = asValue(store, appDispatchers.main)

        override val labels: Flow<OnboardingStore.Label> = store.labels

        public override fun onIntent(intent: OnboardingStore.Intent) {
            store.accept(intent)
        }

        public override fun getGoogleAuthUrl(): String? = driveSyncRepository.getAuthorizationRequestUrl()
    }
