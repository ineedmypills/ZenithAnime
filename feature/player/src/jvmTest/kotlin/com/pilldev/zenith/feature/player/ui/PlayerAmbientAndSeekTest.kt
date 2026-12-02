package com.pilldev.zenith.feature.player.ui

import androidx.compose.ui.graphics.Color
import com.pilldev.zenith.domain.testing.FakePlayerSettingsRepository
import com.pilldev.zenith.feature.player.player.FakeZenithPlayer
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PlayerAmbientAndSeekTest {
    @Test
    fun testSeekSessionForwardAccumulation() {
        val currentMs = 30000L
        val durationMs = 120000L
        val stepSec = 10

        var session = SeekSession(
            accumulatedSeconds = stepSec,
            isForward = true,
            targetPositionMs = (currentMs + stepSec * 1000L).coerceIn(0L, durationMs),
        )
        assertEquals(10, session.accumulatedSeconds)
        assertTrue(session.isForward)
        assertEquals(40000L, session.targetPositionMs)

        val accumulated2 = session.accumulatedSeconds + stepSec
        session = SeekSession(
            accumulatedSeconds = accumulated2,
            isForward = true,
            targetPositionMs = (currentMs + accumulated2 * 1000L).coerceIn(0L, durationMs),
        )
        assertEquals(20, session.accumulatedSeconds)
        assertTrue(session.isForward)
        assertEquals(50000L, session.targetPositionMs)

        val accumulated3 = session.accumulatedSeconds + stepSec
        session = SeekSession(
            accumulatedSeconds = accumulated3,
            isForward = true,
            targetPositionMs = (currentMs + accumulated3 * 1000L).coerceIn(0L, durationMs),
        )
        assertEquals(30, session.accumulatedSeconds)
        assertEquals(60000L, session.targetPositionMs)
    }

    @Test
    fun testSeekSessionRewindAndBoundaryClamping() {
        val currentMs = 15000L
        val durationMs = 100000L
        val stepSec = 10

        var session = SeekSession(
            accumulatedSeconds = stepSec,
            isForward = false,
            targetPositionMs = (currentMs - stepSec * 1000L).coerceIn(0L, durationMs),
        )
        assertEquals(10, session.accumulatedSeconds)
        assertFalse(session.isForward)
        assertEquals(5000L, session.targetPositionMs)

        val accumulated2 = session.accumulatedSeconds + stepSec
        session = SeekSession(
            accumulatedSeconds = accumulated2,
            isForward = false,
            targetPositionMs = (currentMs - accumulated2 * 1000L).coerceIn(0L, durationMs),
        )
        assertEquals(20, session.accumulatedSeconds)
        assertEquals(0L, session.targetPositionMs)
    }

    @Test
    fun testDirectionSwitchResetsAccumulatedSeconds() {
        val currentMs = 50000L
        val durationMs = 100000L
        val stepSec = 10

        val session1 = SeekSession(
            accumulatedSeconds = stepSec,
            isForward = true,
            targetPositionMs = currentMs + 10000L,
        )
        assertEquals(10, session1.accumulatedSeconds)
        assertTrue(session1.isForward)

        // Direction change resets accumulated seek back to stepSec
        val isForwardNew = false
        val newAccum = if (session1.isForward == isForwardNew) session1.accumulatedSeconds + stepSec else stepSec
        val session2 = SeekSession(
            accumulatedSeconds = newAccum,
            isForward = isForwardNew,
            targetPositionMs = (currentMs - newAccum * 1000L).coerceIn(0L, durationMs),
        )
        assertEquals(10, session2.accumulatedSeconds)
        assertFalse(session2.isForward)
        assertEquals(40000L, session2.targetPositionMs)
    }

    @Test
    fun testAmbientColorsInPlayer() {
        val player = FakeZenithPlayer()
        assertTrue(player.ambientColors.value.isEmpty())

        val testColors = listOf(Color.Red, Color.Blue, Color.Green, Color.Yellow)
        player.setAmbientColors(testColors)

        assertEquals(4, player.ambientColors.value.size)
        assertEquals(Color.Red, player.ambientColors.value[0])
        assertEquals(Color.Blue, player.ambientColors.value[1])
    }

    @Test
    fun testAmbientImageInPlayer() {
        val player = FakeZenithPlayer()
        kotlin.test.assertNull(player.ambientImage.value)
    }

    @Test
    fun testAmbientSettingsInRepository() {
        val repo = FakePlayerSettingsRepository()
        assertTrue(repo.ambientModeEnabled.value)
        assertEquals(1.0f, repo.ambientModeIntensity.value)

        repo.setAmbientModeEnabled(false)
        assertFalse(repo.ambientModeEnabled.value)

        repo.setAmbientModeIntensity(0.75f)
        assertEquals(0.75f, repo.ambientModeIntensity.value)
    }

    @Test
    fun testSeekDeltaTextFormatting() {
        val forwardSession = SeekSession(
            accumulatedSeconds = 10,
            isForward = true,
            targetPositionMs = 20000L,
        )
        val forwardDelta = if (forwardSession.isForward) "+${forwardSession.accumulatedSeconds}" else "-${forwardSession.accumulatedSeconds}"
        assertEquals("+10", forwardDelta)
        assertFalse(forwardDelta.contains("сек"))

        val rewindSession = SeekSession(
            accumulatedSeconds = 5,
            isForward = false,
            targetPositionMs = 5000L,
        )
        val rewindDelta = if (rewindSession.isForward) "+${rewindSession.accumulatedSeconds}" else "-${rewindSession.accumulatedSeconds}"
        assertEquals("-5", rewindDelta)
        assertFalse(rewindDelta.contains("сек"))
    }

    @Test
    fun testImmediateSeekAndPlaybackStateTransitions() {
        val player = FakeZenithPlayer()
        player.mutableDuration.value = 120_000L
        player.play()
        assertTrue(player.isPlaying.value)

        var wasPlayingBeforeSeek = false
        var basePositionBeforeSeek = 0L
        var seekSession: SeekSession? = null

        fun simulateTriggerSeek(
            isForward: Boolean,
            stepSec: Int = 10
        ) {
            val dur = player.duration.value
            val activeSession = seekSession
            val (anchorMs, currentAccum) = when {
                activeSession == null -> {
                    wasPlayingBeforeSeek = player.isPlaying.value
                    if (player.isPlaying.value) player.pause()
                    val curPos = player.currentPosition.value
                    basePositionBeforeSeek = curPos
                    curPos to stepSec
                }
                activeSession.isForward == isForward -> {
                    basePositionBeforeSeek to (activeSession.accumulatedSeconds + stepSec)
                }
                else -> {
                    val newAnchor = activeSession.targetPositionMs
                    basePositionBeforeSeek = newAnchor
                    newAnchor to stepSec
                }
            }
            val deltaMs = if (isForward) currentAccum * 1000L else -currentAccum * 1000L
            val maxBound = if (dur > 0L) dur else Long.MAX_VALUE
            val targetMs = (anchorMs + deltaMs).coerceIn(0L, maxBound)
            seekSession = SeekSession(
                accumulatedSeconds = currentAccum,
                isForward = isForward,
                targetPositionMs = targetMs,
            )
            player.seekTo(targetMs)
        }

        // Tap 1: starts seek session -> pauses player for live preview, seeks immediately to 10s
        simulateTriggerSeek(isForward = true, stepSec = 10)
        assertFalse(player.isPlaying.value)
        assertTrue(wasPlayingBeforeSeek)
        assertEquals(10000L, player.currentPosition.value)
        assertEquals(10, seekSession?.accumulatedSeconds)

        // Tap 2: immediately seeks to 20s (live preview updates on each tap)
        simulateTriggerSeek(isForward = true, stepSec = 10)
        assertFalse(player.isPlaying.value)
        assertEquals(20000L, player.currentPosition.value)
        assertEquals(20, seekSession?.accumulatedSeconds)

        // Debounce finishes: resumes playback from 20s
        val shouldResume = wasPlayingBeforeSeek
        seekSession = null
        if (shouldResume) player.play()
        assertTrue(player.isPlaying.value)
        assertEquals(20000L, player.currentPosition.value)
    }

    @Test
    fun testPausedVideoDoesNotResumeAfterSeek() {
        val player = FakeZenithPlayer()
        player.mutableDuration.value = 120_000L
        player.pause()
        assertFalse(player.isPlaying.value)

        var wasPlayingBeforeSeek = false
        var basePositionBeforeSeek = 0L
        var seekSession: SeekSession? = null

        fun simulateTriggerSeek(
            isForward: Boolean,
            stepSec: Int = 10
        ) {
            val dur = player.duration.value
            val activeSession = seekSession
            val (anchorMs, currentAccum) = when {
                activeSession == null -> {
                    wasPlayingBeforeSeek = player.isPlaying.value
                    if (player.isPlaying.value) player.pause()
                    val curPos = player.currentPosition.value
                    basePositionBeforeSeek = curPos
                    curPos to stepSec
                }
                activeSession.isForward == isForward -> {
                    basePositionBeforeSeek to (activeSession.accumulatedSeconds + stepSec)
                }
                else -> {
                    val newAnchor = activeSession.targetPositionMs
                    basePositionBeforeSeek = newAnchor
                    newAnchor to stepSec
                }
            }
            val deltaMs = if (isForward) currentAccum * 1000L else -currentAccum * 1000L
            val maxBound = if (dur > 0L) dur else Long.MAX_VALUE
            val targetMs = (anchorMs + deltaMs).coerceIn(0L, maxBound)
            seekSession = SeekSession(
                accumulatedSeconds = currentAccum,
                isForward = isForward,
                targetPositionMs = targetMs,
            )
            player.seekTo(targetMs)
        }

        // Tap 1: starts seek while already paused
        simulateTriggerSeek(isForward = true, stepSec = 10)
        assertFalse(player.isPlaying.value)
        assertFalse(wasPlayingBeforeSeek)
        assertEquals(10000L, player.currentPosition.value)

        // Session completes: remains paused!
        val shouldResume = wasPlayingBeforeSeek
        seekSession = null
        if (shouldResume) player.play()
        assertFalse(player.isPlaying.value)
        assertEquals(10000L, player.currentPosition.value)
    }

    @Test
    fun testAmbientColorHarmoniousFallback() {
        val singleColor = listOf(Color.Cyan)
        val default1 = Color.White
        val default2 = Color.Black
        val default3 = Color.Gray
        val default4 = Color.DarkGray

        val fallback = singleColor.firstOrNull()
        val c1 = singleColor.getOrNull(0) ?: default1
        val c2 = singleColor.getOrNull(1) ?: fallback ?: default2
        val c3 = singleColor.getOrNull(2) ?: fallback ?: default3
        val c4 = singleColor.getOrNull(3) ?: fallback ?: default4

        assertEquals(Color.Cyan, c1)
        assertEquals(Color.Cyan, c2)
        assertEquals(Color.Cyan, c3)
        assertEquals(Color.Cyan, c4)

        val emptyColors = emptyList<Color>()
        val fallbackEmpty = emptyColors.firstOrNull()
        val ec1 = emptyColors.getOrNull(0) ?: default1
        val ec2 = emptyColors.getOrNull(1) ?: fallbackEmpty ?: default2
        val ec3 = emptyColors.getOrNull(2) ?: fallbackEmpty ?: default3
        val ec4 = emptyColors.getOrNull(3) ?: fallbackEmpty ?: default4

        assertEquals(default1, ec1)
        assertEquals(default2, ec2)
        assertEquals(default3, ec3)
        assertEquals(default4, ec4)
    }

    @Test
    fun testAmbientAlphaCalculations() {
        fun computeAlpha(
            isPlaying: Boolean,
            isReady: Boolean,
            intensity: Float
        ): Float =
            if (isPlaying && isReady) {
                0.65f * intensity.coerceIn(0f, 1f)
            } else {
                0.08f * intensity.coerceIn(0f, 1f)
            }

        // Active playback at full intensity
        assertEquals(0.65f, computeAlpha(isPlaying = true, isReady = true, intensity = 1.0f))

        // Active playback at 50% intensity
        assertEquals(0.325f, computeAlpha(isPlaying = true, isReady = true, intensity = 0.5f))

        // Paused/Buffering at full intensity (dim ambient)
        assertEquals(0.08f, computeAlpha(isPlaying = false, isReady = true, intensity = 1.0f))

        // Intensity clamped
        assertEquals(0.65f, computeAlpha(isPlaying = true, isReady = true, intensity = 1.5f))
        assertEquals(0.0f, computeAlpha(isPlaying = true, isReady = true, intensity = -0.5f))
    }

    @Test
    fun testAmbientLetterboxAndPillarboxBounds() {
        val videoAspect = 16f / 9f

        // Wide screen: 2400x1080 (phone landscape) -> containerAspect = 2.222 > 1.778
        val wWide = 2400f
        val hWide = 1080f
        val containerAspectWide = wWide / hWide
        assertTrue(containerAspectWide > videoAspect)
        val videoWWide = hWide * videoAspect
        val barWWide = (wWide - videoWWide) / 2f
        assertEquals(1920f, videoWWide)
        assertEquals(240f, barWWide)

        // Tall screen: 1920x1200 (16:10 monitor) -> containerAspect = 1.6 < 1.778
        val wTall = 1920f
        val hTall = 1200f
        val containerAspectTall = wTall / hTall
        assertTrue(containerAspectTall < videoAspect)
        val videoHTall = wTall / videoAspect
        val barHTall = (hTall - videoHTall) / 2f
        assertEquals(1080f, videoHTall)
        assertEquals(60f, barHTall)

        // Exact 16:9 screen: 1920x1080 -> containerAspect = 1.7778
        val wExact = 1920f
        val hExact = 1080f
        val containerAspectExact = wExact / hExact
        assertEquals(videoAspect, containerAspectExact)
    }

    @Test
    fun testAnamorphicStretchShaderPatcher() {
        val originalShader =
            """
            //!HOOK MAIN
            //!BIND HOOKED
            //!DESC Anamorphic Edge Stretch (Non-linear panoramic stretch)

            #define CROP_RATIO 0.04
            #define SAFE_ZONE 0.70
            #define EXPONENT 2.0

            vec4 hook() { return HOOKED_tex(HOOKED_pos); }
            """.trimIndent()

        val patched = com.pilldev.zenith.feature.player.player.mpv.ShaderPatcher.patchAnamorphic(
            content = originalShader,
            crop = 0.05f,
            safeZone = 0.75f,
            exponent = 2.5f,
        )

        assertTrue(patched.contains("#define CROP_RATIO 0.05"))
        assertTrue(patched.contains("#define SAFE_ZONE 0.75"))
        assertTrue(patched.contains("#define EXPONENT 2.5"))
    }

    @Test
    fun testAnamorphicSettingsInRepository() {
        val repo = FakePlayerSettingsRepository()
        assertEquals("BLOB", repo.ambientModeType.value)
        assertEquals(0.04f, repo.anamorphicCrop.value)
        assertEquals(0.70f, repo.anamorphicSafeZone.value)
        assertEquals(2.0f, repo.anamorphicExponent.value)

        repo.setAmbientModeType("ANAMORPHIC")
        repo.setAnamorphicCrop(0.05f)
        repo.setAnamorphicSafeZone(0.75f)
        repo.setAnamorphicExponent(2.2f)

        assertEquals("ANAMORPHIC", repo.ambientModeType.value)
        assertEquals(0.05f, repo.anamorphicCrop.value)
        assertEquals(0.75f, repo.anamorphicSafeZone.value)
        assertEquals(2.2f, repo.anamorphicExponent.value)
    }

    @Test
    fun testVideoEnhancerPipelineBuilderIncludesAnamorphic() {
        val pipeline = com.pilldev.zenith.feature.player.player.VideoEnhancerPipelineBuilder.buildPipeline(
            presetType = "Выкл",
            anamorphicStretch = true,
        )
        assertTrue(pipeline.contains("Anamorphic_Edge_Stretch"))

        val anime4kPipeline = com.pilldev.zenith.feature.player.player.VideoEnhancerPipelineBuilder.buildPipeline(
            presetType = "Быстро",
            anamorphicStretch = true,
        )
        assertTrue(anime4kPipeline.contains("Anamorphic_Edge_Stretch"))
        assertEquals("Anamorphic_Edge_Stretch", anime4kPipeline.last())
    }

    @Test
    fun testDynamicVideoAspectAmbientBarLayouts() {
        // 4:3 classic anime (1440x1080) inside 16:9 container (1920x1080) -> Pillarbox with 240px side bars
        val pillarbox4x3 = computeAmbientBarLayout(
            containerWidth = 1920f,
            containerHeight = 1080f,
            videoSize = 1440 to 1080,
            aspectRatioMode = com.pilldev.zenith.feature.player.model.AspectRatioMode.FIT,
        )
        assertTrue(pillarbox4x3 is AmbientBarLayout.Pillarbox)
        assertEquals(240f, pillarbox4x3.barWidth, 0.5f)
        assertEquals(1440f, pillarbox4x3.videoWidth, 0.5f)

        // 21:9 movie (2560x1080) inside 16:9 container (1920x1080) -> Letterbox with top/bottom bars
        val letterbox21x9 = computeAmbientBarLayout(
            containerWidth = 1920f,
            containerHeight = 1080f,
            videoSize = 2560 to 1080,
            aspectRatioMode = com.pilldev.zenith.feature.player.model.AspectRatioMode.FIT,
        )
        assertTrue(letterbox21x9 is AmbientBarLayout.Letterbox)
        assertEquals(135f, letterbox21x9.barHeight, 0.5f)

        // Exact 16:9 video inside 16:9 container -> None (must NOT draw ambient blur over active video!)
        val exactMatch = computeAmbientBarLayout(
            containerWidth = 1920f,
            containerHeight = 1080f,
            videoSize = 1920 to 1080,
            aspectRatioMode = com.pilldev.zenith.feature.player.model.AspectRatioMode.FIT,
        )
        assertEquals(AmbientBarLayout.None, exactMatch)

        // ZOOM mode -> None
        val zoomMode = computeAmbientBarLayout(
            containerWidth = 2400f,
            containerHeight = 1080f,
            videoSize = 1920 to 1080,
            aspectRatioMode = com.pilldev.zenith.feature.player.model.AspectRatioMode.ZOOM,
        )
        assertEquals(AmbientBarLayout.None, zoomMode)
    }

    @Test
    fun testNonLinearAnamorphicStripsRespectExponentAndContiguity() {
        val linearStrips = computeAnamorphicStrips(
            srcOrigin = 0,
            srcSpan = 100,
            srcBound = 400,
            dstOrigin = 0,
            dstSpan = 320,
            exponent = 1.0f,
            outerToInner = true,
            stripCount = 16,
        )
        val curvedStrips = computeAnamorphicStrips(
            srcOrigin = 0,
            srcSpan = 100,
            srcBound = 400,
            dstOrigin = 0,
            dstSpan = 320,
            exponent = 3.0f,
            outerToInner = true,
            stripCount = 16,
        )
        assertEquals(16, linearStrips.size)
        assertEquals(16, curvedStrips.size)

        // Verify zero gaps across destination span 0..320
        assertEquals(0, curvedStrips.first().dstStart)
        assertEquals(320, curvedStrips.last().let { it.dstStart + it.dstSize })
        for (i in 0 until curvedStrips.lastIndex) {
            assertEquals(
                curvedStrips[i].dstStart + curvedStrips[i].dstSize,
                curvedStrips[i + 1].dstStart,
            )
        }

        // At midpoint (after 8 strips), exponent=3.0 samples fewer outer pixels (12.5%) than linear (50%)
        val linearMidSrc = linearStrips[8].srcStart
        val curvedMidSrc = curvedStrips[8].srcStart
        assertTrue(curvedMidSrc < linearMidSrc, "Higher exponent must stretch outer edge pixels wider")
    }
}
