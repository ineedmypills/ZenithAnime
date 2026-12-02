package com.pilldev.zenith.ui.components

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Единые стандарты пропорций и размеров постеров и скелетонов приложения Zenith.
 * Стандартное соотношение сторон постеров: 2:3 (0.6667f).
 */
public object ZenithPosterDefaults {
    /**
     * Каноническое соотношение сторон обложек (ширина / высота).
     */
    public const val ASPECT_RATIO: Float = 2f / 3f

    /**
     * Стандартная ширина миниатюры обложки в списках поиска.
     */
    public val SearchThumbnailWidth: Dp = 80.dp

    /**
     * Стандартная высота миниатюры обложки в списках поиска (80 * 1.5 = 120dp).
     */
    public val SearchThumbnailHeight: Dp = 120.dp

    /**
     * Стандартная ширина карточки в горизонтальных рядах (тренды).
     */
    public val SmallCardWidth: Dp = 160.dp

    /**
     * Стандартная высота постера на детальном экране тайтла.
     */
    public val DetailsPosterHeight: Dp = 380.dp
}
