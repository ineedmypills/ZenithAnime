package com.pilldev.zenith.feature.player.player

import androidx.compose.ui.graphics.ImageBitmap

public interface AmbientFrame {
    public val width: Int
    public val height: Int

    public fun getRgb(
        x: Int,
        y: Int,
    ): Int

    public fun toImageBitmap(): ImageBitmap? = null

    public fun release() {}
}
