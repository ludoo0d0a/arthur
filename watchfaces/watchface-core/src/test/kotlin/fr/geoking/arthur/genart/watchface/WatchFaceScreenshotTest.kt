package fr.geoking.arthur.genart.watchface

import android.app.Application
import android.graphics.Bitmap
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import kotlin.math.abs
import kotlin.io.path.createTempDirectory

/**
 * Bakes interactive + ambient PNGs, plus an animation frame strip that must differ
 * between frames (guards against a frozen interactive face).
 *
 * Output when `screenshot.outputDir` is set (via `./gradlew generateWatchFaceScreenshots`):
 * - `screenshots/watchfaces/<slug>/{interactive,ambient}.png`
 * - `screenshots/watchfaces/<slug>/frames/00.png` … `07.png`
 *
 * Without that property (plain `testDebugUnitTest` / Play release CI), writes under a temp dir
 * so the animation assertions still run.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = Application::class)
class WatchFaceScreenshotTest {

    @Test
    fun generateAllFacePreviews() {
        val configured = System.getProperty("screenshot.outputDir")
        val outRoot = if (!configured.isNullOrBlank()) {
            File(configured)
        } else {
            createTempDirectory("watchface-screenshots").toFile()
        }
        outRoot.mkdirs()
        assertTrue("output dir must exist: $outRoot", outRoot.isDirectory)

        val size = System.getProperty("watchface.screenshot.size")?.toIntOrNull()
            ?: DEFAULT_SIZE
        val entries = WatchFaceScreenshotCatalog.entries
        assertTrue("expected at least one watch face in catalog", entries.isNotEmpty())

        var written = 0
        for (entry in entries) {
            val faceDir = File(outRoot, entry.slug)
            faceDir.mkdirs()

            // Hero interactive + ambient
            for (mode in GenartWatchFacePreviewBaker.Mode.entries) {
                val fileName = when (mode) {
                    GenartWatchFacePreviewBaker.Mode.Interactive -> "interactive.png"
                    GenartWatchFacePreviewBaker.Mode.Ambient -> "ambient.png"
                }
                val progress =
                    if (mode == GenartWatchFacePreviewBaker.Mode.Interactive) 0.15f else 0f
                written += writePng(
                    File(faceDir, fileName),
                    GenartWatchFacePreviewBaker.bake(
                        config = entry.config,
                        sizePx = size,
                        mode = mode,
                        animationProgress01 = progress,
                    ),
                )
            }

            // Animation strip — assert frames are not identical
            val framesDir = File(faceDir, "frames")
            framesDir.mkdirs()
            val frameBitmaps = ArrayList<Bitmap>(ANIM_FRAME_COUNT)
            try {
                for (i in 0 until ANIM_FRAME_COUNT) {
                    val progress = i.toFloat() / ANIM_FRAME_COUNT
                    val bmp = GenartWatchFacePreviewBaker.bake(
                        config = entry.config,
                        sizePx = size,
                        mode = GenartWatchFacePreviewBaker.Mode.Interactive,
                        animationProgress01 = progress,
                    )
                    frameBitmaps += bmp
                    written += writePng(File(framesDir, "%02d.png".format(i)), bmp, recycle = false)
                }
                assertTrue(
                    "${entry.slug}: interactive frames must animate (pixels differ)",
                    framesDiffer(frameBitmaps[0], frameBitmaps[ANIM_FRAME_COUNT / 2]),
                )
                assertTrue(
                    "${entry.slug}: later frames must keep moving",
                    framesDiffer(frameBitmaps[1], frameBitmaps[ANIM_FRAME_COUNT - 1]),
                )
            } finally {
                frameBitmaps.forEach { it.recycle() }
            }
        }
        assertTrue("wrote screenshots", written > 0)
        println("Wrote $written watch face screenshots → ${outRoot.absolutePath}")
    }

    private fun writePng(file: File, bitmap: Bitmap, recycle: Boolean = true): Int {
        file.outputStream().use { out ->
            assertTrue("compress failed for $file", bitmap.compress(Bitmap.CompressFormat.PNG, 92, out))
        }
        if (recycle) bitmap.recycle()
        assertTrue("missing $file", file.isFile && file.length() > 0L)
        return 1
    }

    private fun framesDiffer(a: Bitmap, b: Bitmap): Boolean {
        if (a.width != b.width || a.height != b.height) return true
        var diff = 0L
        val step = 8
        var y = 0
        while (y < a.height) {
            var x = 0
            while (x < a.width) {
                val pa = a.getPixel(x, y)
                val pb = b.getPixel(x, y)
                diff += abs(((pa shr 16) and 0xFF) - ((pb shr 16) and 0xFF))
                diff += abs(((pa shr 8) and 0xFF) - ((pb shr 8) and 0xFF))
                diff += abs((pa and 0xFF) - (pb and 0xFF))
                x += step
            }
            y += step
        }
        // Need a meaningful delta across the sampled grid (not just compression noise).
        return diff > 2_000L
    }

    companion object {
        private const val DEFAULT_SIZE = 450
        private const val ANIM_FRAME_COUNT = 8
    }
}
