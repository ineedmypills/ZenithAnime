package com.pilldev.zenith.data.repository.hls

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class HlsPlaylistParserTest {
    @Test
    fun masterPlaylist_variantSelection_highestBandwidthByDefault() {
        val masterContent =
            """
            #EXTM3U
            #EXT-X-VERSION:4
            #EXT-X-STREAM-INF:BANDWIDTH=1280000,AVERAGE-BANDWIDTH=1000000,RESOLUTION=768x432,CODECS="avc1.4d401e,mp4a.40.2"
            432p.m3u8
            #EXT-X-STREAM-INF:BANDWIDTH=7680000,AVERAGE-BANDWIDTH=6000000,RESOLUTION=1920x1080,CODECS="avc1.640028,mp4a.40.2"
            1080p.m3u8
            #EXT-X-STREAM-INF:BANDWIDTH=2560000,AVERAGE-BANDWIDTH=2000000,RESOLUTION=1280x720,CODECS="avc1.4d401f,mp4a.40.2"
            720p.m3u8
            """.trimIndent()

        val parsed = HlsPlaylistParser.parse(masterContent, "https://example.com/hls/master.m3u8")
        assertTrue(parsed is HlsMasterPlaylist)
        val master = parsed as HlsMasterPlaylist
        assertEquals(3, master.variants.size)

        val best = HlsPlaylistParser.selectBestVariant(master)
        assertNotNull(best)
        assertEquals("https://example.com/hls/1080p.m3u8", best?.uri)
        assertEquals(7680000L, best?.bandwidth)
        assertEquals(1920, best?.resolution?.width)
        assertEquals(1080, best?.resolution?.height)
    }

    @Test
    fun masterPlaylist_variantSelection_prefersRequestedQuality() {
        val masterContent =
            """
            #EXTM3U
            #EXT-X-STREAM-INF:BANDWIDTH=1280000,RESOLUTION=768x432
            432p.m3u8
            #EXT-X-STREAM-INF:BANDWIDTH=2560000,RESOLUTION=1280x720
            720p.m3u8
            #EXT-X-STREAM-INF:BANDWIDTH=7680000,RESOLUTION=1920x1080
            1080p.m3u8
            """.trimIndent()

        val parsed = HlsPlaylistParser.parse(masterContent, "https://example.com/hls/master.m3u8") as HlsMasterPlaylist

        val selected720p = HlsPlaylistParser.selectBestVariant(parsed, "720p")
        assertNotNull(selected720p)
        assertEquals("https://example.com/hls/720p.m3u8", selected720p?.uri)
        assertEquals(720, selected720p?.resolution?.height)

        val selected1080p = HlsPlaylistParser.selectBestVariant(parsed, "1920x1080")
        assertNotNull(selected1080p)
        assertEquals("https://example.com/hls/1080p.m3u8", selected1080p?.uri)

        val fallback = HlsPlaylistParser.selectBestVariant(parsed, "480p")
        assertNotNull(fallback)
        assertEquals("https://example.com/hls/1080p.m3u8", fallback?.uri)
    }

    @Test
    fun masterPlaylist_attributesWithQuotedCommas_parsedCorrectly() {
        val rawAttrs = """BANDWIDTH=4500000,RESOLUTION=1920x1080,CODECS="avc1.4d401f,mp4a.40.2",FRAME-RATE=29.970"""
        val parsedAttrs = HlsPlaylistParser.parseAttributes(rawAttrs)

        assertEquals("4500000", parsedAttrs["BANDWIDTH"])
        assertEquals("1920x1080", parsedAttrs["RESOLUTION"])
        assertEquals("avc1.4d401f,mp4a.40.2", parsedAttrs["CODECS"])
        assertEquals("29.970", parsedAttrs["FRAME-RATE"])
    }

    @Test
    fun masterPlaylist_relativeUris_resolvedAgainstBaseUri() {
        val base = "https://cdn.example.com/stream/v1/master.m3u8"
        assertEquals(
            "https://cdn.example.com/stream/v1/variant.m3u8",
            HlsPlaylistParser.resolveUri(base, "variant.m3u8"),
        )
        assertEquals(
            "https://cdn.example.com/stream/chunks/variant.m3u8",
            HlsPlaylistParser.resolveUri(base, "../chunks/variant.m3u8"),
        )
        assertEquals(
            "https://other.cdn.com/stream/variant.m3u8",
            HlsPlaylistParser.resolveUri(base, "//other.cdn.com/stream/variant.m3u8"),
        )
        assertEquals(
            "https://cdn.example.com/root/variant.m3u8",
            HlsPlaylistParser.resolveUri(base, "/root/variant.m3u8"),
        )
    }

    @Test
    fun mediaPlaylist_segments_parsesMetadataAndSequences() {
        val mediaContent =
            """
            #EXTM3U
            #EXT-X-VERSION:3
            #EXT-X-TARGETDURATION:10
            #EXT-X-MEDIA-SEQUENCE:100
            #EXTINF:9.5,Opening
            segment_100.ts
            #EXT-X-DISCONTINUITY
            #EXTINF:10.0,
            segment_101.ts
            #EXT-X-ENDLIST
            """.trimIndent()

        val parsed = HlsPlaylistParser.parse(mediaContent, "https://example.com/hls/index.m3u8")
        assertTrue(parsed is HlsMediaPlaylist)
        val media = parsed as HlsMediaPlaylist

        assertEquals(10, media.targetDuration)
        assertEquals(100L, media.mediaSequence)
        assertTrue(media.hasEndList)
        assertEquals(2, media.segments.size)

        val seg0 = media.segments[0]
        assertEquals(0, seg0.index)
        assertEquals("https://example.com/hls/segment_100.ts", seg0.uri)
        assertEquals(9.5, seg0.duration, 0.001)
        assertEquals("Opening", seg0.title)
        assertFalse(seg0.discontinuity)

        val seg1 = media.segments[1]
        assertEquals(1, seg1.index)
        assertEquals("https://example.com/hls/segment_101.ts", seg1.uri)
        assertEquals(10.0, seg1.duration, 0.001)
        assertTrue(seg1.discontinuity)
    }

    @Test
    fun mediaPlaylist_encryptionKey_parsesKeyAndResolvesIV() {
        val mediaContent =
            """
            #EXTM3U
            #EXT-X-VERSION:3
            #EXT-X-TARGETDURATION:10
            #EXT-X-MEDIA-SEQUENCE:5
            #EXT-X-KEY:METHOD=AES-128,URI="https://example.com/key.bin",IV=0x0123456789abcdef0123456789abcdef,KEYFORMAT="identity"
            #EXTINF:10.0,
            segment_0.ts
            #EXT-X-ENDLIST
            """.trimIndent()

        val parsed = HlsPlaylistParser.parse(mediaContent, "https://example.com/hls/index.m3u8") as HlsMediaPlaylist
        val key = parsed.keys.firstOrNull()
        assertNotNull(key)
        assertEquals("AES-128", key?.method)
        assertEquals("https://example.com/key.bin", key?.uri)
        assertEquals("0x0123456789abcdef0123456789abcdef", key?.iv)
        assertEquals("identity", key?.keyFormat)

        val segKey = parsed.segments[0].key
        assertNotNull(segKey)
        assertEquals("0x0123456789abcdef0123456789abcdef", segKey?.resolveIV(5L))
    }

    @Test
    fun mediaPlaylist_encryptionKey_computesSequenceIVWhenOmitted() {
        val mediaContent =
            """
            #EXTM3U
            #EXT-X-VERSION:3
            #EXT-X-TARGETDURATION:10
            #EXT-X-MEDIA-SEQUENCE:10
            #EXT-X-KEY:METHOD=AES-128,URI="key.bin"
            #EXTINF:10.0,
            segment_0.ts
            #EXTINF:10.0,
            segment_1.ts
            #EXT-X-ENDLIST
            """.trimIndent()

        val parsed = HlsPlaylistParser.parse(mediaContent, "https://example.com/hls/index.m3u8") as HlsMediaPlaylist
        val key = parsed.keys.firstOrNull()
        assertNotNull(key)
        assertNull(key?.iv)

        // RFC 8216 Section 5.2: sequence number formatted as 32 hex chars with 0x prefix
        val ivSeg0 = key?.resolveIV(10L)
        assertEquals("0x0000000000000000000000000000000a", ivSeg0)

        val ivSeg1 = key?.resolveIV(11L)
        assertEquals("0x0000000000000000000000000000000b", ivSeg1)
    }

    @Test
    fun mediaPlaylist_byteRange_explicitAndImplicitOffsets() {
        val mediaContent =
            """
            #EXTM3U
            #EXT-X-VERSION:4
            #EXT-X-TARGETDURATION:10
            #EXT-X-BYTERANGE:1024@2048
            #EXTINF:10.0,
            video.ts
            #EXT-X-BYTERANGE:512
            #EXTINF:10.0,
            video.ts
            #EXT-X-ENDLIST
            """.trimIndent()

        val parsed = HlsPlaylistParser.parse(mediaContent, "https://example.com/hls/index.m3u8") as HlsMediaPlaylist
        assertEquals(2, parsed.segments.size)

        val seg0 = parsed.segments[0]
        assertNotNull(seg0.byteRange)
        assertEquals(1024L, seg0.byteRange?.length)
        assertEquals(2048L, seg0.byteRange?.offset)
        assertEquals("bytes=2048-3071", seg0.byteRange?.toHttpRangeHeader())

        // Implicit offset begins where previous range ended: 2048 + 1024 = 3072
        val seg1 = parsed.segments[1]
        assertNotNull(seg1.byteRange)
        assertEquals(512L, seg1.byteRange?.length)
        assertEquals(3072L, seg1.byteRange?.offset)
        assertEquals("bytes=3072-3583", seg1.byteRange?.toHttpRangeHeader())
    }

    @Test
    fun mediaPlaylist_fragmentedMp4_parsesInitSegmentMap() {
        val mediaContent =
            """
            #EXTM3U
            #EXT-X-VERSION:6
            #EXT-X-TARGETDURATION:6
            #EXT-X-MAP:URI="init.mp4",BYTERANGE="720@0"
            #EXTINF:6.0,
            seg_1.m4s
            #EXT-X-ENDLIST
            """.trimIndent()

        val parsed = HlsPlaylistParser.parse(mediaContent, "https://example.com/hls/stream.m3u8") as HlsMediaPlaylist
        val seg = parsed.segments.firstOrNull()
        assertNotNull(seg?.initSegment)
        assertEquals("https://example.com/hls/init.mp4", seg?.initSegment?.uri)
        assertEquals(720L, seg?.initSegment?.byteRange?.length)
        assertEquals(0L, seg?.initSegment?.byteRange?.offset)
    }

    @Test
    fun mediaPlaylist_generateLocalPlaylist_omitsIVWhenNotSpecifiedInManifest() {
        val mediaContent =
            """
            #EXTM3U
            #EXT-X-VERSION:4
            #EXT-X-TARGETDURATION:10
            #EXT-X-MEDIA-SEQUENCE:1
            #EXT-X-KEY:METHOD=AES-128,URI="https://example.com/key.bin"
            #EXT-X-BYTERANGE:1024@0
            #EXTINF:10.0,Intro
            video.ts
            #EXT-X-ENDLIST
            """.trimIndent()

        val parsed = HlsPlaylistParser.parse(mediaContent, "https://example.com/hls/index.m3u8") as HlsMediaPlaylist

        val localPlaylist =
            HlsPlaylistWriter.generateLocalMediaPlaylist(
                mediaPlaylist = parsed,
                keyFileMap = mapOf("https://example.com/key.bin" to "enc_key_0.bin"),
                segmentFileNames = listOf("seg_0.ts"),
            )

        assertTrue(localPlaylist.contains("#EXT-X-KEY:METHOD=AES-128,URI=\"enc_key_0.bin\""))
        assertFalse(localPlaylist.contains("IV="))
        assertTrue(localPlaylist.contains("#EXT-X-MEDIA-SEQUENCE:1"))
        assertTrue(localPlaylist.contains("#EXTINF:10.0,Intro"))
        assertTrue(localPlaylist.contains("seg_0.ts"))
        assertFalse(localPlaylist.contains("#EXT-X-BYTERANGE"))
        assertTrue(localPlaylist.contains("#EXT-X-ENDLIST"))
    }

    @Test
    fun mediaPlaylist_generateLocalPlaylist_preservesExplicitIVWhenPresent() {
        val mediaContent =
            """
            #EXTM3U
            #EXT-X-VERSION:4
            #EXT-X-TARGETDURATION:10
            #EXT-X-MEDIA-SEQUENCE:1
            #EXT-X-KEY:METHOD=AES-128,URI="https://example.com/key.bin",IV=0x0123456789abcdef0123456789abcdef,KEYFORMAT="identity",KEYFORMATVERSIONS="1"
            #EXTINF:10.0,Intro
            video.ts
            #EXT-X-ENDLIST
            """.trimIndent()

        val parsed = HlsPlaylistParser.parse(mediaContent, "https://example.com/hls/index.m3u8") as HlsMediaPlaylist

        val localPlaylist =
            HlsPlaylistWriter.generateLocalMediaPlaylist(
                mediaPlaylist = parsed,
                keyFileMap = mapOf("https://example.com/key.bin" to "enc_key_0.bin"),
                segmentFileNames = listOf("seg_0.ts"),
            )

        assertTrue(localPlaylist.contains("#EXT-X-KEY:METHOD=AES-128,URI=\"enc_key_0.bin\",IV=0x0123456789abcdef0123456789abcdef,KEYFORMAT=\"identity\",KEYFORMATVERSIONS=\"1\""))
    }

    @Test
    fun mediaPlaylist_discontinuitySequence_doesNotTriggerSegmentDiscontinuity() {
        val mediaContent =
            """
            #EXTM3U
            #EXT-X-VERSION:3
            #EXT-X-TARGETDURATION:10
            #EXT-X-DISCONTINUITY-SEQUENCE:5
            #EXTINF:10.0,
            seg_0.ts
            #EXT-X-ENDLIST
            """.trimIndent()

        val parsed = HlsPlaylistParser.parse(mediaContent, "https://example.com/hls/index.m3u8") as HlsMediaPlaylist
        assertFalse(parsed.segments[0].discontinuity)
    }

    @Test
    fun parser_rejectsNonM3uManifest() {
        assertThrows(IllegalArgumentException::class.java) {
            HlsPlaylistParser.parse("<html><body>404 Not Found</body></html>", "https://example.com/playlist.m3u8")
        }
    }

    @Test
    fun parser_resolvesUri_whenBaseHasNoPathAfterHost() {
        val resolved = HlsPlaylistParser.resolveUri("https://example.com", "segment_0.ts")
        assertEquals("https://example.com/segment_0.ts", resolved)
    }
}
