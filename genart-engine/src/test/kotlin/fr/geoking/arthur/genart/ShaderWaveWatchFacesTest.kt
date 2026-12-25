package fr.geoking.arthur.genart

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ShaderWaveWatchFacesTest {
    @Test
    fun waveCapabilities_coverTwentySixEngines_andMatchRegistry() {
        assertEquals(26, ShaderWaveWatchFaces.engineIds.size)
        assertEquals(26, ShaderWaveWatchFaces.capabilities.size)
        for (id in ShaderWaveWatchFaces.engineIds) {
            val desc = GenartRegistry.descriptorFor(id)
            val slug = desc.stableId.removePrefix("genart.")
            assertEquals(
                ShaderWaveWatchFaces.capabilities.getValue(slug),
                desc.watchFaceCapability,
            )
            assertTrue(desc.watchSafe)
        }
        val counts = ShaderWaveWatchFaces.counts()
        assertEquals(4, counts.getValue(WatchFaceCapability.StillOnly))
        assertEquals(18, counts.getValue(WatchFaceCapability.StillPlusLightAnimation))
        assertEquals(4, counts.getValue(WatchFaceCapability.FrameSequence))
        assertEquals(0, counts.getValue(WatchFaceCapability.NotSuitable))
    }

    @Test
    fun notSuitable_engines_areNotWatchSafe() {
        val notSuitable = GenartRegistry.all.filter {
            it.watchFaceCapability == WatchFaceCapability.NotSuitable
        }
        assertTrue(notSuitable.isNotEmpty())
        notSuitable.forEach {
            assertEquals(false, it.watchSafe)
        }
    }
}
