package com.pilldev.zenith.domain.usecase.bookmark

import com.pilldev.zenith.domain.model.Anime
import com.pilldev.zenith.domain.model.AnimeTitleMatcher
import me.tatarka.inject.annotations.Inject

@Inject
public class BookmarkCandidateRanker {
    public fun pickBestCandidate(
        candidates: List<Anime>,
        targetNames: List<String>,
        targetSeason: Int?,
        sessionImportedIds: Set<Int>,
    ): Anime? {
        if (candidates.isEmpty()) return null

        val normTargetNames = targetNames.map { normalize(it) }.filter { it.isNotEmpty() }
        var bestAnime: Anime? = null
        var highestScore = Int.MIN_VALUE

        for (candidate in candidates) {
            if (sessionImportedIds.contains(candidate.id)) {
                continue
            }

            var score = 0
            val candOrig = normalize(candidate.name)
            val candRus = candidate.russian?.let(::normalize) ?: ""

            val candSeason =
                extractSeasonNumber(candidate.russian ?: "") ?: extractSeasonNumber(candidate.name)

            val isExactRussian = normTargetNames.any { it.isNotEmpty() && it == candRus }
            val isExactOrig = normTargetNames.any { it.isNotEmpty() && it == candOrig }

            if (isExactRussian || isExactOrig) {
                score += 500
            } else {
                val isSubRussian =
                    normTargetNames.any {
                        it.isNotEmpty() && candRus.isNotEmpty() && (candRus.contains(it) || it.contains(candRus))
                    }
                val isSubOrig =
                    normTargetNames.any {
                        it.isNotEmpty() && candOrig.isNotEmpty() && (candOrig.contains(it) || it.contains(candOrig))
                    }
                if (isSubRussian || isSubOrig) {
                    score += 150
                } else {
                    continue
                }
            }

            if (targetSeason != null) {
                if (candSeason == targetSeason) {
                    score += 200
                } else if (candSeason != null && candSeason != targetSeason) {
                    score -= 300
                } else {
                    score -= 50
                }
            } else {
                if (candSeason != null && candSeason > 1) {
                    score -= 200
                } else {
                    score += 50
                }
            }

            if (score > highestScore && score >= 100) {
                highestScore = score
                bestAnime = candidate
            }
        }

        return bestAnime
    }

    public fun extractSeasonNumber(title: String): Int? = AnimeTitleMatcher.extractSeasonNumber(title)

    public fun normalize(text: String): String =
        text
            .lowercase()
            .replace(Regex("""[^\p{L}\p{Nd}\s]"""), " ")
            .replace(Regex("""\s+"""), " ")
            .trim()
}
