package com.pilldev.zenith.domain.usecase.bookmark

import com.pilldev.zenith.domain.model.Anime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class BookmarkCandidateRankerTest {
    private val ranker = BookmarkCandidateRanker()

    @Test
    fun extractSeasonNumber_variousFormats_extractsAccurately() {
        assertEquals(2, ranker.extractSeasonNumber("Семья шпиона. Часть 2"))
        assertEquals(2, ranker.extractSeasonNumber("Spy x Family Part 2"))
        assertEquals(3, ranker.extractSeasonNumber("Восхождение героя щита 3"))
        assertEquals(3, ranker.extractSeasonNumber("Tate no Yuusha no Nariagari Season 3"))
        assertEquals(2, ranker.extractSeasonNumber("Моб Психо 100 II"))
        assertEquals(3, ranker.extractSeasonNumber("Моб Психо 100 III"))
        assertEquals(4, ranker.extractSeasonNumber("Overlord IV"))

        // Standalone words like 'x' or 'V' should NOT be extracted as seasons
        assertNull(ranker.extractSeasonNumber("Spy x Family"))
        assertNull(ranker.extractSeasonNumber("Hunter x Hunter"))
        assertNull(ranker.extractSeasonNumber("ViVid Strike!"))
        assertNull(ranker.extractSeasonNumber("Vivy: Fluorite Eye's Song"))
    }

    @Test
    fun pickBestCandidate_exactRussianAndOriginal_matchesTopScore() {
        val spy1 = Anime(id = 50265, name = "Spy x Family", russian = "Семья шпиона")
        val spy2 = Anime(id = 50602, name = "Spy x Family Part 2", russian = "Семья шпиона. Часть 2")

        val match1 = ranker.pickBestCandidate(
            candidates = listOf(spy2, spy1),
            targetNames = listOf("Семья шпиона", "Spy x Family"),
            targetSeason = null,
            sessionImportedIds = emptySet(),
        )
        assertNotNull(match1)
        assertEquals(spy1.id, match1?.id)

        val match2 = ranker.pickBestCandidate(
            candidates = listOf(spy1, spy2),
            targetNames = listOf("Семья шпиона. Часть 2", "Spy x Family Part 2"),
            targetSeason = 2,
            sessionImportedIds = emptySet(),
        )
        assertNotNull(match2)
        assertEquals(spy2.id, match2?.id)
    }

    @Test
    fun pickBestCandidate_vividStrike_matchesExactOriginalTitle() {
        val vivid = Anime(id = 33589, name = "ViVid Strike!", russian = "Вивид Страйк!")
        val match = ranker.pickBestCandidate(
            candidates = listOf(vivid),
            targetNames = listOf("Решающий удар", "ViVid Strike!"),
            targetSeason = null,
            sessionImportedIds = emptySet(),
        )
        assertNotNull(match)
        assertEquals(vivid.id, match?.id)
    }

    @Test
    fun pickBestCandidate_glassesAnime_matchesExactRussianTitle() {
        val anime = Anime(
            id = 54234,
            name = "Suki na Ko ga Megane wo Wasureta",
            russian = "Моя возлюбленная забыла свои очки",
        )
        val match = ranker.pickBestCandidate(
            candidates = listOf(anime),
            targetNames = listOf(
                "Моя возлюбленная забыла свои очки",
                "возлюбленная забыла свои очки",
                "Sukinako ga Megane wo Wasureta",
                "The Girl I Like Forgot Her Glasses",
                "Любовь, не скрытая очками",
            ),
            targetSeason = null,
            sessionImportedIds = emptySet(),
        )
        assertNotNull(match)
        assertEquals(anime.id, match?.id)
    }

    @Test
    fun pickBestCandidate_noTextOverlap_returnsNull() {
        val anime = Anime(
            id = 1,
            name = "Naruto",
            russian = "Наруто",
        )
        val match = ranker.pickBestCandidate(
            candidates = listOf(anime),
            targetNames = listOf("Блич", "Bleach"),
            targetSeason = null,
            sessionImportedIds = emptySet(),
        )
        assertNull(match)
    }
}
