package com.pilldev.zenith.feature.player.model

import com.pilldev.zenith.domain.testing.FakePlayerSettingsRepository
import com.pilldev.zenith.feature.player.player.mpv.MpvOptions
import com.pilldev.zenith.feature.player.player.mpv.MpvPlatform
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class VideoOptionsPersistenceTest {
    @Test
    fun debandPreset_roundTripPreservesOtherEntriesAndFallsBackOnUnknown() {
        val base = setOf("custom/shader.glsl")
        assertEquals("medium", VideoOptionsPersistence.readDebandPreset(base))

        val updated = VideoOptionsPersistence.writeDebandPreset(base, "strong")
        assertEquals("strong", VideoOptionsPersistence.readDebandPreset(updated))
        assertTrue("custom/shader.glsl" in updated)

        val replaced = VideoOptionsPersistence.writeDebandPreset(updated, "light")
        assertEquals("light", VideoOptionsPersistence.readDebandPreset(replaced))
        assertEquals(2, replaced.size)

        val invalid = VideoOptionsPersistence.writeDebandPreset(replaced, "extreme")
        assertEquals("medium", VideoOptionsPersistence.readDebandPreset(invalid))
    }

    @Test
    fun toneMappingAlgorithm_roundTripPreservesDebandAndFallsBackOnUnknown() {
        val base = VideoOptionsPersistence.writeDebandPreset(setOf("custom/a.glsl"), "strong")
        assertEquals("auto", VideoOptionsPersistence.readToneMappingAlgorithm(base))

        val updated = VideoOptionsPersistence.writeToneMappingAlgorithm(base, "bt.2446a")
        assertEquals("bt.2446a", VideoOptionsPersistence.readToneMappingAlgorithm(updated))
        assertEquals("strong", VideoOptionsPersistence.readDebandPreset(updated))
        assertTrue("custom/a.glsl" in updated)

        val invalid = VideoOptionsPersistence.writeToneMappingAlgorithm(updated, "bogus")
        assertEquals("auto", VideoOptionsPersistence.readToneMappingAlgorithm(invalid))
    }

    @Test
    fun repositoryExtensions_persistThroughFakeSettingsAndFlowIntoMpvInitialOptions() {
        val repo = FakePlayerSettingsRepository()
        repo.setDebandingEnabled(true)
        repo.setDebandPreset("strong")
        repo.setToneMappingAlgorithm("mobius")

        assertEquals("strong", VideoOptionsPersistence.readDebandPreset(repo.defaultShaders.value))
        assertEquals("mobius", VideoOptionsPersistence.readToneMappingAlgorithm(repo.defaultShaders.value))

        val desktopPlatform =
            object : MpvPlatform {
                override val isMobile: Boolean = false
                override val pathListSeparator: Char = ':'

                override fun baseOptions(): List<Pair<String, String>> = emptyList()
            }
        val initial = MpvOptions.initial(repo, desktopPlatform).toMap()
        assertEquals("yes", initial["deband"])
        assertEquals("3", initial["deband-iterations"])
        assertEquals("mobius", initial["tone-mapping"])
    }
}
