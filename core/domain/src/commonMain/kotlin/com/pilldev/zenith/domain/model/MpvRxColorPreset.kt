package com.pilldev.zenith.domain.model

public enum class MpvRxColorPreset(
    public val displayNameRu: String,
    public val descriptionRu: String,
    public val brightness: Int,
    public val saturation: Int,
    public val contrast: Int,
    public val gamma: Int,
    public val hue: Int,
    public val sharpness: Int,
) {
    NONE("Выкл", "Базовое изображение без изменений", 0, 0, 0, 0, 0, 0),
    VIVID("Яркий", "Насыщенные цвета с повышенной чёткостью", 5, 25, 15, 0, 0, 0),
    WARM_TONE("Тёплый тон", "Тёплая палитра с золотистым оттенком", 5, 10, 5, 5, 15, 0),
    COOL_TONE("Холодный тон", "Прохладная палитра с синеватым оттенком", 0, 5, 10, 0, -15, 0),
    SOFT_PASTEL("Пастельный", "Мягкие пастельные цвета с нежным видом", 10, -15, -10, 5, 0, 0),
    CINEMATIC("Кинематографичный", "Фильмовая цветокоррекция с глубокими тенями", -5, -10, 20, -5, 5, 0),
    DRAMATIC("Драматичный", "Высокая контрастность и выразительность", -10, 15, 30, -10, 0, 0),
    NIGHT_MODE("Ночной режим", "Сниженная яркость для темноты", -20, -5, 5, -10, 0, 0),
    NOSTALGIC("Ностальгия", "Эффект винтажной пленки", 5, -20, 10, 0, 20, 0),
    GHIBLI_STYLE("Стиль Ghibli", "Мечтательные сказочные цвета аниме", 8, 15, -5, 5, 5, 0),
    NEON_POP("Неон Поп", "Яркие неоновые цвета", 5, 40, 20, 0, 0, 0),
    DEEP_BLACK("Глубокий черный", "Усиленный чёрный цвет для OLED-дисплеев", -15, 5, 25, -15, 0, 0),
    CUSTOM("Свой", "Индивидуальная ручная настройка параметров", 0, 0, 0, 0, 0, 0),
    ;

    public companion object {
        public fun fromDisplayName(name: String): MpvRxColorPreset = entries.find { it.displayNameRu == name } ?: NONE
    }
}
