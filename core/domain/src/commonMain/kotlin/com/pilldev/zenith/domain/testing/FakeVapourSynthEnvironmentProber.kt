package com.pilldev.zenith.domain.testing

import com.pilldev.zenith.domain.model.VapourSynthEnvironmentProber
import com.pilldev.zenith.domain.model.VapourSynthStatus

public class FakeVapourSynthEnvironmentProber(
    public var status: VapourSynthStatus = VapourSynthStatus(
        isVapourSynthInstalled = true,
        isRifePluginFound = true,
        isMvToolsFound = true,
        diagnosticMessage = "VS_OK",
    ),
) : VapourSynthEnvironmentProber {
    public var lastProbedCustomPluginsPath: String? = null
    public var probeCallCount: Int = 0

    override suspend fun probe(customPluginsPath: String?): VapourSynthStatus {
        probeCallCount++
        lastProbedCustomPluginsPath = customPluginsPath
        return status
    }
}
