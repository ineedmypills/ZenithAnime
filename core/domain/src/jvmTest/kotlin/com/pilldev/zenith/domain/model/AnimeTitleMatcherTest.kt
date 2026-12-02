package com.pilldev.zenith.domain.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class AnimeTitleMatcherTest {
    @Test
    fun normalize_removesPunctuationAndLowercases() {
        val result = AnimeTitleMatcher.normalize("Horimiya: Piece (2023) - [TV]!")
        assertEquals("horimiya piece 2023 tv", result)
    }

    @Test
    fun score_exactMatch_givesMaxScore() {
        val score = AnimeTitleMatcher.score("Horimiya: Piece", "horimiya piece")
        assertTrue(score >= 1_000_000)
    }

    @Test
    fun score_whenEitherQueryOrCandidateIsEmpty_returnsMinValue() {
        assertEquals(Int.MIN_VALUE, AnimeTitleMatcher.score("", "Horimiya"))
        assertEquals(Int.MIN_VALUE, AnimeTitleMatcher.score("Horimiya", ""))
        assertEquals(Int.MIN_VALUE, AnimeTitleMatcher.score("", ""))
    }

    @Test
    fun score_subsetMatch_givesHighBonus() {
        val score = AnimeTitleMatcher.score("Horimiya", "Horimiya: Piece")
        assertTrue(score >= 150_000)
    }

    @Test
    fun score_calculatesExactTokenScoreAndPenalizesLengthDifference() {
        val exactScore = AnimeTitleMatcher.score("naruto", "naruto movie")
        assertEquals(250_000, exactScore)

        val longerMovieScore = AnimeTitleMatcher.score("naruto", "naruto the great movie")
        assertTrue(exactScore > longerMovieScore, "Closer length should produce strictly higher score")
    }

    @Test
    fun score_multiTokenQueryWithPartialMatch_calculatesNormalizedTokenScore() {
        val partialScore = AnimeTitleMatcher.score("naruto shippuden", "naruto classic")
        assertEquals(50_005, partialScore)
    }

    @Test
    fun levenshteinDistance_calculatesCorrectEditDistance() {
        assertEquals(0, AnimeTitleMatcher.levenshteinDistance("horimiya", "horimiya"))
        assertEquals(1, AnimeTitleMatcher.levenshteinDistance("horimiya", "horimiyo"))
        assertEquals(1, AnimeTitleMatcher.levenshteinDistance("bocchi", "bochi"))
        assertEquals(2, AnimeTitleMatcher.levenshteinDistance("bocchi", "boch"))
        assertEquals(1, AnimeTitleMatcher.levenshteinDistance("neverland", "neverlan"))
    }

    @Test
    fun getSimilarityScore_withCanonicalTitlesAndTypos() {
        val horimiya = Anime(id = 54856, name = "Horimiya: Piece", russian = "Хоримия: Кусочек")
        val neverland = Anime(id = 37779, name = "Yakusoku no Neverland", russian = "Обещанный Неверленд")
        val bocchi = Anime(id = 47917, name = "Bocchi the Rock!", russian = "Одинокий рокер!")

        // Exact match -> 1.0
        assertEquals(1.0, AnimeTitleMatcher.getSimilarityScore(horimiya, listOf("Horimiya: Piece")))
        assertEquals(1.0, AnimeTitleMatcher.getSimilarityScore(horimiya, listOf("Хоримия: Кусочек")))

        // Substring query
        val subScore = AnimeTitleMatcher.getSimilarityScore(horimiya, listOf("Horimiya"))
        assertTrue(subScore >= 0.8, "Substring match should score >= 0.8")

        // Typo query
        val typoScore = AnimeTitleMatcher.getSimilarityScore(bocchi, listOf("Bochi the Rock!"))
        assertTrue(typoScore >= 0.5, "Minor typo should have high similarity score")

        // Completely unrelated title
        val unrelatedScore = AnimeTitleMatcher.getSimilarityScore(neverland, listOf("Bleach Thousand-Year Blood War"))
        assertTrue(unrelatedScore < 0.3, "Unrelated anime should have very low score")
    }

    @Test
    fun findBestMatch_withSynonyms_selectsCorrectCandidate() {
        data class AnimeCandidate(
            val id: Int,
            val titles: List<String>
        )

        val candidates = listOf(
            AnimeCandidate(1, listOf("Naruto Shippuuden", "Наруто: Ураганные хроники")),
            AnimeCandidate(2, listOf("Horimiya", "Хоримия")),
            AnimeCandidate(3, listOf("Horimiya: Piece", "Хоримия: Кусочек")),
            AnimeCandidate(4, listOf("Sousou no Frieren", "Провожающая в последний путь Фрирен")),
        )

        val queries = listOf("Хоримия: Кусочек", "Horimiya: Piece", "Horimiya -piece-")

        val match = AnimeTitleMatcher.findBestMatch(queries, candidates) { it.titles }

        assertNotNull(match)
        assertEquals(3, match.id)
    }

    @Test
    fun sortBySimilarity_ranksCloserMatchesFirst() {
        val candidates = listOf("One Piece", "Horimiya", "Horimiya: Piece")
        val queries = listOf("Horimiya: Piece")

        val sorted = AnimeTitleMatcher.sortBySimilarity(queries, candidates) { listOf(it) }

        assertEquals("Horimiya: Piece", sorted.first())
    }

    @Test
    fun extractSeasonNumber_variousFormats_extractsAccurately() {
        assertEquals(2, AnimeTitleMatcher.extractSeasonNumber("Семья шпиона. Часть 2"))
        assertEquals(2, AnimeTitleMatcher.extractSeasonNumber("Spy x Family Part 2"))
        assertEquals(3, AnimeTitleMatcher.extractSeasonNumber("Восхождение героя щита 3"))
        assertEquals(4, AnimeTitleMatcher.extractSeasonNumber("Восхождение героя щита 4"))
        assertEquals(4, AnimeTitleMatcher.extractSeasonNumber("Восхождение героя щита 4 (2024)"))
        assertEquals(4, AnimeTitleMatcher.extractSeasonNumber("Tate no Yuusha no Nariagari Season 4"))
        assertEquals(4, AnimeTitleMatcher.extractSeasonNumber("Tate no Yuusha no Nariagari S4"))
        assertEquals(4, AnimeTitleMatcher.extractSeasonNumber("Восхождение героя щита: Сезон 4"))
        assertEquals(4, AnimeTitleMatcher.extractSeasonNumber("Восхождение героя щита ТВ-4"))
        assertEquals(2, AnimeTitleMatcher.extractSeasonNumber("Моб Психо 100 II"))
        assertEquals(3, AnimeTitleMatcher.extractSeasonNumber("Моб Психо 100 III"))
        assertEquals(4, AnimeTitleMatcher.extractSeasonNumber("Overlord IV"))

        // Standalone words should NOT be extracted as seasons
        assertEquals(null, AnimeTitleMatcher.extractSeasonNumber("Spy x Family"))
        assertEquals(null, AnimeTitleMatcher.extractSeasonNumber("Hunter x Hunter"))
        assertEquals(null, AnimeTitleMatcher.extractSeasonNumber("ViVid Strike!"))
        assertEquals(null, AnimeTitleMatcher.extractSeasonNumber("Vivy: Fluorite Eye's Song"))
        assertEquals(null, AnimeTitleMatcher.extractSeasonNumber(""))
    }
}
