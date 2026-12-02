package com.pilldev.zenith.domain.testing

import com.pilldev.zenith.domain.model.MirrorEvaluation
import com.pilldev.zenith.domain.repository.MirrorRepository
import com.pilldev.zenith.provider.model.ProviderMirrorSpec
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

public class FakeMirrorRepository(
    initialAutoMirror: Boolean = true,
) : MirrorRepository {
    private val autoMirrorStates = mutableMapOf<String, MutableStateFlow<Boolean>>()
    private val manualMirrorStates = mutableMapOf<String, MutableStateFlow<String?>>()
    private val mirrorEvaluationStates = mutableMapOf<String, MutableStateFlow<List<MirrorEvaluation>>>()
    private val customMirrors = mutableMapOf<String, List<ProviderMirrorSpec>>()

    public fun setCustomMirrorsForProvider(
        providerId: String,
        mirrors: List<ProviderMirrorSpec>
    ) {
        customMirrors[providerId] = mirrors
    }

    override fun isAutoMirror(providerId: String): StateFlow<Boolean> = autoMirrorStates.getOrPut(providerId) { MutableStateFlow(true) }.asStateFlow()

    override fun setAutoMirror(
        providerId: String,
        auto: Boolean
    ) {
        autoMirrorStates.getOrPut(providerId) { MutableStateFlow(true) }.value = auto
    }

    override fun getManualMirror(providerId: String): StateFlow<String?> = manualMirrorStates.getOrPut(providerId) { MutableStateFlow(null) }.asStateFlow()

    override fun setManualMirror(
        providerId: String,
        mirror: String?
    ) {
        manualMirrorStates.getOrPut(providerId) { MutableStateFlow(null) }.value = mirror
    }

    override suspend fun getEffectiveMirror(providerId: String): String {
        val manual = getManualMirror(providerId).value
        if (!isAutoMirror(providerId).value && !manual.isNullOrBlank()) {
            return manual
        }
        val evaluations = observeMirrorEvaluations(providerId).value
        val best = evaluations.filter { it.isOnline }.minByOrNull { it.latencyMs }
        if (best != null) {
            return best.url
        }
        val available = getAvailableMirrors(providerId)
        return manual ?: available.firstOrNull()?.url.orEmpty()
    }

    override fun observeMirrorEvaluations(providerId: String): StateFlow<List<MirrorEvaluation>> = mirrorEvaluationStates.getOrPut(providerId) { MutableStateFlow(emptyList()) }.asStateFlow()

    override suspend fun probeMirrors(
        providerId: String,
        forceRefresh: Boolean
    ): List<MirrorEvaluation> {
        val available = getAvailableMirrors(providerId)
        val evals = available.mapIndexed { index, mirror ->
            MirrorEvaluation(
                url = mirror.url,
                displayName = mirror.displayName,
                isOnline = true,
                latencyMs = (index + 1) * 50L,
            )
        }
        mirrorEvaluationStates.getOrPut(providerId) { MutableStateFlow(emptyList()) }.value = evals
        return evals
    }

    override fun getAvailableMirrors(providerId: String): List<ProviderMirrorSpec> = customMirrors[providerId] ?: emptyList()
}
