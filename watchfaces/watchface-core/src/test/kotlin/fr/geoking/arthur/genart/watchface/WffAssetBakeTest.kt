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
 * Bakes WFF source frames for each palette variant (PNG sequence + ambient + thumb + colors).
 *
 * Layout: `wff-bake/<slug>/p<i>/frames/` + `meta.properties` at the slug root.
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
            faceDir.mkdirs()

            val meta = StringBuilder().apply {
                appendLine("slug=${entry.slug}")
                appendLine("frameCount=$frameCount")
                appendLine("fps=${WffBakeConfig.FPS}")
                appendLine("frameDurationMs=${WffBakeConfig.FRAME_DURATION_MS}")
                appendLine("sizePx=$size")
                appendLine("paletteCount=${WatchFaceCustomization.PALETTE_COUNT}")
                appendLine("defaultPalette=0")
                appendLine("defaultPosition=${entry.config.defaultTimePosition.optionId}")
                appendLine("defaultDisplay=${entry.config.defaultDisplayStyle.optionId}")
                appendLine("defaultType=${entry.config.defaultTypeScale.optionId}")
                entry.paletteLabels.forEachIndexed { i, label ->
                    appendLine("paletteLabel$i=$label")
                }
            }

            for (p in 0 until WatchFaceCustomization.PALETTE_COUNT) {
                val generation = entry.config.generationAt(p)
                val config = entry.config.forPalette(p)
                val paletteDir = File(faceDir, "p$p")
                val framesDir = File(paletteDir, "frames")
                framesDir.mkdirs()

                for (i in 0 until frameCount) {
                    val progress = i.toFloat() / frameCount
                    val bmp = GenartWatchFacePreviewBaker.bakeWffInteractiveFrame(
                        config = config,
                        progress01 = progress,
                        sizePx = size,
                    )
                    writePng(File(framesDir, "%03d.png".format(i)), bmp)
                }

                writePng(
                    File(paletteDir, WffBakeConfig.AMBIENT_PNG),
                    GenartWatchFacePreviewBaker.bakeWffAmbient(config, size),
                )
                writePng(
                    File(paletteDir, WffBakeConfig.THUMB_PNG),
                    GenartWatchFacePreviewBaker.bakeWffInteractiveFrame(
                        config = config,
                        progress01 = 0f,
                        sizePx = size,
                    ),
                )

                val palette = AnimationPalettes.fromGeneration(generation)
                val clockI = WatchFaceTimeStyle.interactiveClockColorHex(palette)
                val clockA = WatchFaceTimeStyle.ambientClockColorHex(palette)
                meta.appendLine("clockInteractive$p=$clockI")
                meta.appendLine("clockAmbient$p=$clockA")
                meta.appendLine("handColor$p=$clockI")
                meta.appendLine("generation$p=$generation")
                meta.appendLine("engine$p=${config.engineId}")
            }

            File(faceDir, "meta.properties").writeText(meta.toString())
            println(
                "WFF frames baked → ${faceDir.absolutePath} " +
                    "(${WatchFaceCustomization.PALETTE_COUNT} palettes × $frameCount @ ${size}px)",
            )
        }
    }

    private fun writePng(file: File, bitmap: Bitmap) {
        file.parentFile?.mkdirs()
        try {
            file.outputStream().use { out ->
                assertTrue(
                    "compress failed for $file",
                    bitmap.compress(Bitmap.CompressFormat.PNG, 92, out),
                )
            }
        } finally {
            bitmap.recycle()
        }
        assertTrue("missing $file", file.isFile && file.length() > 0L)
    }
}
