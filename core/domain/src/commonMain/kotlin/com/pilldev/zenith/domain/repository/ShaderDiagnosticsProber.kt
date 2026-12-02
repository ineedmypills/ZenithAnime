package com.pilldev.zenith.domain.repository

import com.pilldev.zenith.domain.model.DiagnosticItemResult

public interface ShaderDiagnosticsProber {
    public suspend fun probeShaders(): List<DiagnosticItemResult>
}
