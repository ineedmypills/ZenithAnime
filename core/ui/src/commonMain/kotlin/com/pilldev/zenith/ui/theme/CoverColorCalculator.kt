package com.pilldev.zenith.ui.theme

import androidx.compose.ui.graphics.Color

public interface CoverColorCalculator {
    public suspend fun calculateColor(url: String): Color?
}
