package com.pilldev.zenith.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RepoDeepLinkHandlerTest {
    @Test
    fun parse_validAddRepoDeepLink_returnsAddRepositoryResult() {
        val encodedUri = "zenith://repo/add?url=https%3A%2F%2Frepo.example.com%2Findex.json"
        val result1 = RepoDeepLinkHandler.parse(encodedUri)
        assertTrue(result1 is RepoDeepLinkHandler.DeepLinkResult.AddRepository)
        assertEquals("https://repo.example.com/index.json", (result1 as RepoDeepLinkHandler.DeepLinkResult.AddRepository).url)

        val rawUri = "zenith://repo/add?url=https://repo.example.com/index.json"
        val result2 = RepoDeepLinkHandler.parse(rawUri)
        assertTrue(result2 is RepoDeepLinkHandler.DeepLinkResult.AddRepository)
        assertEquals("https://repo.example.com/index.json", (result2 as RepoDeepLinkHandler.DeepLinkResult.AddRepository).url)

        val httpUri = "zenith://repo/add?url=http://example.com/plugins/index.json"
        val result3 = RepoDeepLinkHandler.parse(httpUri)
        assertTrue(result3 is RepoDeepLinkHandler.DeepLinkResult.AddRepository)
        assertEquals("http://example.com/plugins/index.json", (result3 as RepoDeepLinkHandler.DeepLinkResult.AddRepository).url)
    }

    @Test
    fun parse_urlWithComplexQueryAndPlusSigns_decodesAccurately() {
        val complexUriWithPercentPlus = "zenith://repo/add?url=https%3A%2F%2Fexample.com%2Frepo%2Findex.json%3Ftoken%3Dabc%2Bdef"
        val result1 = RepoDeepLinkHandler.parse(complexUriWithPercentPlus)
        assertTrue(result1 is RepoDeepLinkHandler.DeepLinkResult.AddRepository)
        assertEquals("https://example.com/repo/index.json?token=abc+def", (result1 as RepoDeepLinkHandler.DeepLinkResult.AddRepository).url)

        val complexUriWithLiteralPlus = "zenith://repo/add?url=https%3A%2F%2Fexample.com%2Frepo%2Findex.json%3Ftitle%3DMy+Plugin"
        val result2 = RepoDeepLinkHandler.parse(complexUriWithLiteralPlus)
        assertTrue(result2 is RepoDeepLinkHandler.DeepLinkResult.AddRepository)
        assertEquals("https://example.com/repo/index.json?title=My Plugin", (result2 as RepoDeepLinkHandler.DeepLinkResult.AddRepository).url)
    }

    @Test
    fun parse_multibyteUtf8PercentEncodedUrl_decodesCorrectly() {
        val cyrillicUri = "zenith://repo/add?url=https%3A%2F%2Frepo.example.com%2F%D0%BA%D0%B0%D1%82%D0%B0%D0%BB%D0%BE%D0%B3%2Findex.json"
        val result = RepoDeepLinkHandler.parse(cyrillicUri)
        assertTrue(result is RepoDeepLinkHandler.DeepLinkResult.AddRepository)
        assertEquals("https://repo.example.com/каталог/index.json", (result as RepoDeepLinkHandler.DeepLinkResult.AddRepository).url)
    }

    @Test
    fun parse_urlWithUnencodedAmpersandsInQuery_preservesEntireUrl() {
        val uriWithAmpersands = "zenith://repo/add?url=https://example.com/repo/index.json?token=123&branch=main&auth=ok"
        val result = RepoDeepLinkHandler.parse(uriWithAmpersands)
        assertTrue(result is RepoDeepLinkHandler.DeepLinkResult.AddRepository)
        assertEquals("https://example.com/repo/index.json?token=123&branch=main&auth=ok", (result as RepoDeepLinkHandler.DeepLinkResult.AddRepository).url)
    }

    @Test
    fun parse_whitespaceAndMixedCaseScheme_handledGracefully() {
        val mixedCaseUri = "  ZENITH://Repo/Add?URL=https://repo.example.com/index.json  "
        val result = RepoDeepLinkHandler.parse(mixedCaseUri)
        assertTrue(result is RepoDeepLinkHandler.DeepLinkResult.AddRepository)
        assertEquals("https://repo.example.com/index.json", (result as RepoDeepLinkHandler.DeepLinkResult.AddRepository).url)
    }

    @Test
    fun parse_unknownActionOrScheme_returnsUnknown() {
        assertEquals(RepoDeepLinkHandler.DeepLinkResult.Unknown, RepoDeepLinkHandler.parse("https://repo.example.com/index.json"))
        assertEquals(RepoDeepLinkHandler.DeepLinkResult.Unknown, RepoDeepLinkHandler.parse("zenith://invalid/path"))
        assertEquals(RepoDeepLinkHandler.DeepLinkResult.Unknown, RepoDeepLinkHandler.parse("zenith://repo/remove?url=https://example.com"))
        assertEquals(RepoDeepLinkHandler.DeepLinkResult.Unknown, RepoDeepLinkHandler.parse(""))
    }

    @Test
    fun parse_missingOrNonHttpUrl_returnsUnknown() {
        assertEquals(RepoDeepLinkHandler.DeepLinkResult.Unknown, RepoDeepLinkHandler.parse("zenith://repo/add"))
        assertEquals(RepoDeepLinkHandler.DeepLinkResult.Unknown, RepoDeepLinkHandler.parse("zenith://repo/add?url="))
        assertEquals(RepoDeepLinkHandler.DeepLinkResult.Unknown, RepoDeepLinkHandler.parse("zenith://repo/add?foo=bar"))
        assertEquals(RepoDeepLinkHandler.DeepLinkResult.Unknown, RepoDeepLinkHandler.parse("zenith://repo/add?url=ftp://evil.com/repo"))
        assertEquals(RepoDeepLinkHandler.DeepLinkResult.Unknown, RepoDeepLinkHandler.parse("zenith://repo/add?url=file:///etc/passwd"))
        assertEquals(RepoDeepLinkHandler.DeepLinkResult.Unknown, RepoDeepLinkHandler.parse("zenith://repo/add?url=javascript:alert(1)"))
    }

    @Test
    fun parse_validOpenAnimeDeepLinks_returnsOpenAnimeResult() {
        val res1 = RepoDeepLinkHandler.parse("zenith://anime/12345")
        assertTrue(res1 is RepoDeepLinkHandler.DeepLinkResult.OpenAnime)
        assertEquals(12345, (res1 as RepoDeepLinkHandler.DeepLinkResult.OpenAnime).animeId)
        assertEquals(null, res1.episode)

        val res2 = RepoDeepLinkHandler.parse("zenith://anime/12345?episode=3")
        assertTrue(res2 is RepoDeepLinkHandler.DeepLinkResult.OpenAnime)
        assertEquals(12345, (res2 as RepoDeepLinkHandler.DeepLinkResult.OpenAnime).animeId)
        assertEquals(3, res2.episode)

        val res3 = RepoDeepLinkHandler.parse("zenith://anime?id=999")
        assertTrue(res3 is RepoDeepLinkHandler.DeepLinkResult.OpenAnime)
        assertEquals(999, (res3 as RepoDeepLinkHandler.DeepLinkResult.OpenAnime).animeId)
        assertEquals(null, res3.episode)

        val res4 = RepoDeepLinkHandler.parse("zenith://anime?id=999&episode=12")
        assertTrue(res4 is RepoDeepLinkHandler.DeepLinkResult.OpenAnime)
        assertEquals(999, (res4 as RepoDeepLinkHandler.DeepLinkResult.OpenAnime).animeId)
        assertEquals(12, res4.episode)

        val res5 = RepoDeepLinkHandler.parse("  ZENITH://anime/54321/  ")
        assertTrue(res5 is RepoDeepLinkHandler.DeepLinkResult.OpenAnime)
        assertEquals(54321, (res5 as RepoDeepLinkHandler.DeepLinkResult.OpenAnime).animeId)
    }

    @Test
    fun parse_invalidOpenAnimeDeepLinks_returnsUnknownOrSanitizes() {
        // Zero or negative anime ID
        assertEquals(RepoDeepLinkHandler.DeepLinkResult.Unknown, RepoDeepLinkHandler.parse("zenith://anime/0"))
        assertEquals(RepoDeepLinkHandler.DeepLinkResult.Unknown, RepoDeepLinkHandler.parse("zenith://anime/-10"))
        assertEquals(RepoDeepLinkHandler.DeepLinkResult.Unknown, RepoDeepLinkHandler.parse("zenith://anime?id=0"))
        assertEquals(RepoDeepLinkHandler.DeepLinkResult.Unknown, RepoDeepLinkHandler.parse("zenith://anime?id=-5"))

        // Missing or non-numeric ID
        assertEquals(RepoDeepLinkHandler.DeepLinkResult.Unknown, RepoDeepLinkHandler.parse("zenith://anime"))
        assertEquals(RepoDeepLinkHandler.DeepLinkResult.Unknown, RepoDeepLinkHandler.parse("zenith://anime/"))
        assertEquals(RepoDeepLinkHandler.DeepLinkResult.Unknown, RepoDeepLinkHandler.parse("zenith://anime/abc"))
        assertEquals(RepoDeepLinkHandler.DeepLinkResult.Unknown, RepoDeepLinkHandler.parse("zenith://anime?episode=1"))

        // Non-positive episode is sanitized to null
        val nonPosEpisode = RepoDeepLinkHandler.parse("zenith://anime/100?episode=0")
        assertTrue(nonPosEpisode is RepoDeepLinkHandler.DeepLinkResult.OpenAnime)
        assertEquals(null, (nonPosEpisode as RepoDeepLinkHandler.DeepLinkResult.OpenAnime).episode)
    }
}
