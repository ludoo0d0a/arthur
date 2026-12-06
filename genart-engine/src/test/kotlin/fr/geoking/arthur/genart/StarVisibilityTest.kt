package fr.geoking.arthur.genart

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI

class StarVisibilityTest {
    @Test
    fun slowFadeVisibility_loopsSeamlesslyAndCoversZeroToOne() {
        val twoPi = 2f * PI.toFloat()
        for (cycles in 1..5) {
            val start = slowFadeVisibility(0f, cycles, phaseOffset = 0.7f, threshold = 0.30f)
            val end = slowFadeVisibility(twoPi, cycles, phaseOffset = 0.7f, threshold = 0.30f)
            assertEquals("cycle seam mismatch for cycles=$cycles", start, end, 1e-4f)
        }

        val samples = (0 until 120).map { i ->
            val angle = (i / 120f) * twoPi
            slowFadeVisibility(angle, cycles = 2, phaseOffset = 0f, threshold = 0.30f)
        }
        assertTrue("expected slow-fade star to stay within [0, 1]", samples.all { it in 0f..1f })
        assertTrue("expected slow-fade star to fully disappear", samples.any { it == 0f })
        assertTrue("expected slow-fade star to reach peak brightness", samples.any { it > 0.99f })
    }

    @Test
    fun twinkleVisibility_loopsSeamlesslyAndStaysAboveFloor() {
        val twoPi = 2f * PI.toFloat()
        val floor = 0.15f
        for (cycles in 2..6) {
            val start = twinkleVisibility(0f, cycles, phaseOffset = 1.2f, floor = floor)
            val end = twinkleVisibility(twoPi, cycles, phaseOffset = 1.2f, floor = floor)
            assertEquals("cycle seam mismatch for cycles=$cycles", start, end, 1e-4f)
        }

        val samples = (0 until 120).map { i ->
            val angle = (i / 120f) * twoPi
            twinkleVisibility(angle, cycles = 3, phaseOffset = 0.4f, floor = floor)
        }
        assertTrue("expected twinkling star to stay in [floor, 1]", samples.all { it in floor..1f })
        assertTrue("expected twinkling star to vary visibly", (samples.max() - samples.min()) > 0.5f)
    }
}
