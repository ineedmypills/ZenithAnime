package com.pilldev.zenith.domain.model

/**
 * Утвержденные канонические тестовые тайтлы для модульных, интеграционных и UI-тестов.
 */
public object CanonicalAnimeFixtures {
    /** 1. Хоримия: Кусочек (ID: 54856, RomCom/Slice of Life) */
    public val HORIMIYA: Anime =
        Anime(
            id = 54856,
            malId = 54856,
            name = "Horimiya: Piece",
            russian = "Хоримия: Кусочек",
            score = "8.2",
            episodes = 13,
            status = "released",
            rating = "pg_13",
            poster =
                GraphQLPoster(
                    originalUrl = "https://example.com/posters/original/54856.jpg",
                    previewUrl = "https://example.com/posters/preview/54856.jpg",
                ),
        )

    /** 2. Обещанный Неверленд (ID: 37779, Mystery/Thriller) */
    public val NEVERLAND: Anime =
        Anime(
            id = 37779,
            malId = 37779,
            name = "Yakusoku no Neverland",
            russian = "Обещанный Неверленд",
            score = "8.5",
            episodes = 12,
            status = "released",
            rating = "r_17",
            poster =
                GraphQLPoster(
                    originalUrl = "https://example.com/posters/original/37779.jpg",
                    previewUrl = "https://example.com/posters/preview/37779.jpg",
                ),
        )

    /** 3. Одинокий рокер! (ID: 47917, Comedy/Music) */
    public val BOCCHI: Anime =
        Anime(
            id = 47917,
            malId = 47917,
            name = "Bocchi the Rock!",
            russian = "Одинокий рокер!",
            score = "8.8",
            episodes = 12,
            status = "released",
            rating = "pg_13",
            poster =
                GraphQLPoster(
                    originalUrl = "https://example.com/posters/original/47917.jpg",
                    previewUrl = "https://example.com/posters/preview/47917.jpg",
                ),
        )

    /** Список всех канонических тестовых аниме. */
    public val ALL: List<Anime> = listOf(HORIMIYA, NEVERLAND, BOCCHI)
}
