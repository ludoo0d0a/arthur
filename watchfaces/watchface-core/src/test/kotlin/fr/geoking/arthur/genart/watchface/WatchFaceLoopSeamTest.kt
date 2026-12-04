package fr.geoking.arthur.genart.watchface

import android.app.Application
import android.graphics.Bitmap
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.math.abs

/**
 * Guards the closed-loop contract for WFF baking:
 * - [WatchFaceAnimation.frameAtProgress] wraps so progress 0 ≡ 1
 * - [GenartWatchFacePreviewBaker.bakeWffInteractiveFrame] pixels match at 0 and 1
 * - Discrete samples stay on `[0, 1)` (last frame is adjacent to first, not a duplicate)
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = Application::class)
class WatchFaceLoopSeamTest {

    @Test
    fun frameAtProgress_wrapsZeroAndOne() {
        val a = WatchFaceAnimation.frameAtProgress(0f)
        val b = WatchFaceAnimation.frameAtProgress(1f)
        assertEquals(a.phase, b.phase, 1e-5f)
        assertEquals(a.rotationDeg, b.rotationDeg, 1e-5f)
        assertEquals(a.pulse, b.pulse, 1e-5f)
    }

    @Test
    fun frameAtProgress_midpointDiffersFromStart() {
        val start = WatchFaceAnimation.frameAtProgress(0f)
        val mid = WatchFaceAnimation.frameAtProgress(0.5f)
        assertTrue(
            "mid-loop phase should move",
            abs(mid.phase - start.phase) > 0.5f,
        )
        assertEquals(
            "rotation stays frozen so stills do not double-count phase+spin",
            0f,
            mid.rotationDeg,
            1e-5f,
        )
    }

    @Test
    fun bakeWff_progressZeroAndOne_arePixelIdentical() {
        val entry = WatchFaceScreenshotCatalog.entries.first()
        val size = 64
        val a = GenartWatchFacePreviewBaker.bakeWffInteractiveFrame(
            config = entry.config,
            progress01 = 0f,
            sizePx = size,
        )
        val b = GenartWatchFacePreviewBaker.bakeWffInteractiveFrame(
            config = entry.config,
            progress01 = 1f,
            sizePx = size,
        )
        try {
            assertTrue(a.sameAs(b))
            assertEquals(0, maxAbsPixelDiff(a, b))
        } finally {
            a.recycle()
            b.recycle()
        }
    }

    @Test
    fun bakeWff_lastSampleIsAdjacentNotDuplicateOfFirst() {
        val entry = WatchFaceScreenshotCatalog.entries.first()
        val size = 64
        val n = WffBakeConfig.FRAME_COUNT
        val first = GenartWatchFacePreviewBaker.bakeWffInteractiveFrame(
            config = entry.config,
            progress01 = 0f,
            sizePx = size,
        )
        val last = GenartWatchFacePreviewBaker.bakeWffInteractiveFrame(
            config = entry.config,
            progress01 = (n - 1).toFloat() / n,
            sizePx = size,
        )
        try {
            // Discrete [0,1) grid: last must not be a duplicate of first (that would stutter).
            assertNotEquals(0, maxAbsPixelDiff(first, last))
        } finally {
            first.recycle()
            last.recycle()
        }
    }

    private fun maxAbsPixelDiff(a: Bitmap, b: Bitmap): Int {
        require(a.width == b.width && a.height == b.height)
        var max = 0
        val rowA = IntArray(a.width)
        val rowB = IntArray(b.width)
        for (y in 0 until a.height) {
            a.getPixels(rowA, 0, a.width, 0, y, a.width, 1)
            b.getPixels(rowB, 0, b.width, 0, y, b.width, 1)
            for (x in 0 until a.width) {
                val pa = rowA[x]
                val pb = rowB[x]
                max = maxOf(max, abs(((pa shr 24) and 0xff) - ((pb shr 24) and 0xff)))
                max = maxOf(max, abs(((pa shr 16) and 0xff) - ((pb shr 16) and 0xff)))
                max = maxOf(max, abs(((pa shr 8) and 0xff) - ((pb shr 8) and 0xff)))
                max = maxOf(max, abs((pa and 0xff) - (pb and 0xff)))
            }
        }
        return max
    }
}
