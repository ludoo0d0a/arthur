package fr.geoking.arthur.genart.watchface

import android.app.Application
import android.graphics.Bitmap
import fr.geoking.arthur.genart.AnimationPalettes
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * Bakes WFF source frames (PNG sequence + ambient + thumb + clock colors).
 *
 * Enabled only when `wff.bake.outputDir` is set (`./gradlew bakeWffFramePngs`).
 * Optional `-Dwff.bake.slug=aurora` to bake a single face.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = Application::class)
class WffAssetBakeTest {

    @Test
    fun bakeWffFramePngs() {
        val outProp = System.getProperty("wff.bake.outputDir")
        assumeTrue("wff.bake.outputDir not set — skip", !outProp.isNullOrBlank())
        val outRoot = File(outProp!!)
        outRoot.mkdirs()
        assertTrue(outRoot.isDirectory)

        val slugFilter = System.getProperty("wff.bake.slug")?.trim().orEmpty()
        val entries = WatchFaceScreenshotCatalog.entries.filter {
            slugFilter.isEmpty() || it.slug == slugFilter
        }
        assertTrue("no catalog entries for filter='$slugFilter'", entries.isNotEmpty())

        val frameCount = System.getProperty("wff.bake.frameCount")?.toIntOrNull()
            ?: WffBakeConfig.FRAME_COUNT
        val size = System.getProperty("wff.bake.size")?.toIntOrNull()
            ?: WffBakeConfig.SIZE_PX

        for (entry in entries) {
            val faceDir = File(outRoot, entry.slug)
            val framesDir = File(faceDir, "frames")
            framesDir.mkdirs()

            for (i in 0 until frameCount) {
                val progress = i.toFloat() / frameCount
                val bmp = GenartWatchFacePreviewBaker.bakeWffInteractiveFrame(
                    config = entry.config,
                    progress01 = progress,
                    sizePx = size,
                )
                writePng(File(framesDir, "%03d.png".format(i)), bmp)
            }

            writePng(
                File(faceDir, WffBakeConfig.AMBIENT_PNG),
                GenartWatchFacePreviewBaker.bakeWffAmbient(entry.config, size),
            )
            writePng(
                File(faceDir, WffBakeConfig.THUMB_PNG),
                GenartWatchFacePreviewBaker.bakeWffInteractiveFrame(
                    config = entry.config,
                    progress01 = 0f,
                    sizePx = size,
                ),
            )

            val palette = AnimationPalettes.fromGeneration(entry.config.generation)
            // Plain key=value (avoid java.util.Properties escaping '#' in hex colors).
            File(faceDir, "meta.properties").writeText(
                buildString {
                    appendLine("slug=${entry.slug}")
                    appendLine("frameCount=$frameCount")
                    appendLine("fps=${WffBakeConfig.FPS}")
                    appendLine("frameDurationMs=${WffBakeConfig.FRAME_DURATION_MS}")
                    appendLine("sizePx=$size")
                    appendLine(
                        "clockInteractive=${WatchFaceTimeStyle.interactiveClockColorHex(palette)}",
                    )
                    appendLine(
                        "clockAmbient=${WatchFaceTimeStyle.ambientClockColorHex(palette)}",
                    )
                },
            )

            println("WFF frames baked → ${faceDir.absolutePath} ($frameCount @ ${size}px)")
        }
    }

    private fun writePng(file: File, bitmap: Bitmap) {
        file.outputStream().use { out ->
            assertTrue(
                "compress failed for $file",
                bitmap.compress(Bitmap.CompressFormat.PNG, 92, out),
            )
        }
        bitmap.recycle()
        assertTrue("missing $file", file.isFile && file.length() > 0L)
    }
}
