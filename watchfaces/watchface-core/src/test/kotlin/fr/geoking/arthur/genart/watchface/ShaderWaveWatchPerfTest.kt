package fr.geoking.arthur.genart.watchface

import android.app.Application
import android.graphics.Bitmap
import fr.geoking.arthur.genart.GenartRegistry
import fr.geoking.arthur.genart.ShaderWaveWatchFaces
import fr.geoking.arthur.genart.WatchFaceCapability
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.system.measureNanoTime

/**
 * Measures real bake cost / asset size / ambient lit-pixel % for shader-wave engines.
 *
 * Enabled when `shaderwave.perf.outputDir` is set
 * (`./gradlew measureShaderWatchPerf`).
 *
 * Environment: Robolectric `@GraphicsMode(NATIVE)` on JVM (Cloud Agent / CI VM) —
 * **not** a Wear device or emulator FPS measurement. Live AGSL cost is
 * **not measured** (WFF cannot run AGSL).
 *
 * Writes:
 * - `watch-perf.tsv` — machine-readable table
 * - `watch-perf.md` — markdown summary for catalog paste
 * - per-engine still / ambient / frames under `<out>/<slug>/`
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = Application::class)
class ShaderWaveWatchPerfTest {

    @Test
    fun shaderWaveCapabilities_matchRegistry() {
        assertEquals(26, ShaderWaveWatchFaces.engineIds.size)
        assertEquals(26, ShaderWaveWatchFaces.capabilities.size)
        for (id in ShaderWaveWatchFaces.engineIds) {
            val desc = GenartRegistry.descriptorFor(id)
            val slug = desc.stableId.removePrefix("genart.")
            val expected = ShaderWaveWatchFaces.capabilities.getValue(slug)
            assertEquals(
                "capability mismatch for $slug",
                expected,
                desc.watchFaceCapability,
            )
        }
        val counts = ShaderWaveWatchFaces.counts()
        assertEquals(4, counts.getValue(WatchFaceCapability.StillOnly))
        assertEquals(18, counts.getValue(WatchFaceCapability.StillPlusLightAnimation))
        assertEquals(4, counts.getValue(WatchFaceCapability.FrameSequence))
        assertEquals(0, counts.getValue(WatchFaceCapability.NotSuitable))
    }

    @Test
    fun measureAndBakeShaderWaveWatchAssets() {
        val outProp = System.getProperty("shaderwave.perf.outputDir")
        assumeTrue("shaderwave.perf.outputDir not set — skip", !outProp.isNullOrBlank())
        val outRoot = File(outProp!!)
        outRoot.mkdirs()
        assertTrue(outRoot.isDirectory)

        val size = System.getProperty("shaderwave.perf.size")?.toIntOrNull()
            ?: ShaderWaveWatchBakeConfig.SIZE_PX
        val shortFrames = System.getProperty("shaderwave.perf.frames")?.toIntOrNull()
            ?: ShaderWaveWatchBakeConfig.SHORT_FRAME_COUNT
        val interactiveGen = System.getProperty("shaderwave.perf.generation")?.toLongOrNull()
            ?: 12L // Neon Spectrum — vivid interactive sample
        val encodeWebp = System.getProperty("shaderwave.perf.encodeWebp") != "false"

        // Warm JIT / Robolectric graphics so the first engine is not cold-start skewed.
        run {
            val warm = GenartWatchFaceConfig(
                engineId = ShaderWaveWatchFaces.engineIds.first(),
                paletteGenerations = listOf(12L, 0L, 18L),
            )
            GenartWatchFacePreviewBaker.bakeWffInteractiveFrame(warm, 0.1f, size).recycle()
            GenartWatchFacePreviewBaker.bakeWffAmbientOled(warm, size).recycle()
        }

        val rows = mutableListOf<PerfRow>()
        val methodNotes = buildString {
            appendLine("## Measuring method")
            appendLine()
            appendLine("- **Host:** Robolectric `GraphicsMode.NATIVE`, SDK 34, JVM unit test")
            appendLine("  (`:watchfaces:watchface-core` / `ShaderWaveWatchPerfTest`).")
            appendLine("- **Not measured:** live AGSL/`RuntimeShader` FPS on Wear (WFF cannot run")
            appendLine("  custom shaders — motion is baked WebP/PNG only).")
            appendLine("- **Resolution:** ${size}×${size} px (WFF dial bake size).")
            appendLine("- **Interactive still:** one `GenartWatchFacePreviewBaker.bakeWffInteractiveFrame`")
            appendLine("  at progress 0.15, generation=$interactiveGen (vivid palette sample).")
            appendLine("- **Ambient OLED still:** `bakeWffAmbientOled` with Night Ambient generation")
            appendLine("  (${ShaderWaveWatchBakeConfig.NIGHT_AMBIENT_GENERATION}) + dim alpha")
            appendLine("  ${ShaderWaveWatchBakeConfig.AMBIENT_DIM_ALPHA}.")
            appendLine("- **Lit-pixel %:** share of pixels with Rec.601 luma >")
            appendLine("  ${ShaderWaveWatchBakeConfig.LIT_LUMA_THRESHOLD}/255 on the ambient bitmap.")
            appendLine("- **Sequence:** ${shortFrames} frames evenly spaced on [0,1) for capabilities")
            appendLine("  that bake animation; still-only → no sequence.")
            appendLine("- **WebP:** ffmpeg `libwebp_anim` when available (quality 72); else")
            appendLine("  `sequenceWebpKb=not measured`.")
            appendLine("- **Bake time:** wall-clock `System.nanoTime` around still CPU bake")
            appendLine("  (per-frame mean for sequences), after a one-shot JIT/Robolectric warmup.")
            appendLine("- **Est. memory:** uncompressed ARGB_8888 ≈ size² × 4 × frameCount bytes")
            appendLine("  for a decoded sequence (upper bound; Wear decoder may differ).")
            appendLine()
        }

        for (engineId in ShaderWaveWatchFaces.engineIds) {
            val desc = GenartRegistry.descriptorFor(engineId)
            val slug = desc.stableId.removePrefix("genart.")
            val capability = desc.watchFaceCapability
            val engineDir = File(outRoot, slug)
            engineDir.mkdirs()

            val config = GenartWatchFaceConfig(
                engineId = engineId,
                paletteGenerations = listOf(interactiveGen, 0L, 18L, 20L, 2L),
            )

            val stillFile = File(engineDir, "interactive_still.png")
            val stillMs: Double
            val stillBmp: Bitmap
            val stillNanos = measureNanoTime {
                stillBmp = GenartWatchFacePreviewBaker.bakeWffInteractiveFrame(
                    config = config,
                    progress01 = 0.15f,
                    sizePx = size,
                )
            }
            stillMs = stillNanos / 1_000_000.0
            writePng(stillFile, stillBmp)
            val stillKb = stillFile.length() / 1024.0

            val ambientFile = File(engineDir, "ambient_oled.png")
            val ambientBmp = GenartWatchFacePreviewBaker.bakeWffAmbientOled(
                config = config,
                sizePx = size,
            )
            writePng(ambientFile, ambientBmp)
            val ambientKb = ambientFile.length() / 1024.0
            val litRatio = GenartWatchFacePreviewBaker.litPixelRatio(ambientBmp)
            ambientBmp.recycle()

            val frameCount = if (capability.bakesAnimationSequence) shortFrames else 0
            var meanFrameMs = Double.NaN
            var seqPngKb = Double.NaN
            var seqWebpKb = Double.NaN
            var estMemMb = Double.NaN

            if (frameCount > 0) {
                val framesDir = File(engineDir, "frames")
                framesDir.mkdirs()
                var totalNanos = 0L
                for (i in 0 until frameCount) {
                    val progress = i.toFloat() / frameCount
                    lateinit var frame: Bitmap
                    totalNanos += measureNanoTime {
                        frame = GenartWatchFacePreviewBaker.bakeWffInteractiveFrame(
                            config = config,
                            progress01 = progress,
                            sizePx = size,
                        )
                    }
                    writePng(File(framesDir, "%03d.png".format(i)), frame)
                    frame.recycle()
                }
                meanFrameMs = (totalNanos / frameCount.toDouble()) / 1_000_000.0
                seqPngKb = framesDir.listFiles { f -> f.extension == "png" }
                    ?.sumOf { it.length() }?.div(1024.0) ?: Double.NaN
                estMemMb = (size.toLong() * size * 4L * frameCount) / (1024.0 * 1024.0)

                if (encodeWebp) {
                    val webp = File(engineDir, "interactive_short.webp")
                    val ok = encodeAnimatedWebp(
                        framesDir = framesDir,
                        webpOut = webp,
                        fps = ShaderWaveWatchBakeConfig.SHORT_FPS,
                    )
                    seqWebpKb = if (ok && webp.isFile) webp.length() / 1024.0 else Double.NaN
                }
            }

            stillBmp.recycle()

            rows.add(
                PerfRow(
                    slug = slug,
                    title = desc.title,
                    capability = capability,
                    sizePx = size,
                    frameCount = frameCount,
                    stillBakeMs = stillMs,
                    meanFrameBakeMs = meanFrameMs,
                    stillPngKb = stillKb,
                    ambientPngKb = ambientKb,
                    sequencePngKb = seqPngKb,
                    sequenceWebpKb = seqWebpKb,
                    litPixelPct = litRatio * 100.0,
                    estDecodedMb = estMemMb,
                ),
            )
            println(
                "shader-wave perf $slug: still=${"%.1f".format(stillMs)}ms " +
                    "frames=$frameCount lit=${"%.1f".format(litRatio * 100)}%",
            )
        }

        val tsv = File(outRoot, "watch-perf.tsv")
        tsv.writeText(buildString {
            appendLine(
                listOf(
                    "slug",
                    "capability",
                    "sizePx",
                    "frameCount",
                    "stillBakeMs",
                    "meanFrameBakeMs",
                    "stillPngKb",
                    "ambientPngKb",
                    "sequencePngKb",
                    "sequenceWebpKb",
                    "ambientLitPixelPct",
                    "estDecodedSequenceMb",
                ).joinToString("\t"),
            )
            for (r in rows) {
                appendLine(
                    listOf(
                        r.slug,
                        r.capability.name,
                        r.sizePx,
                        r.frameCount,
                        fmt(r.stillBakeMs),
                        fmt(r.meanFrameBakeMs),
                        fmt(r.stillPngKb),
                        fmt(r.ambientPngKb),
                        fmt(r.sequencePngKb),
                        fmt(r.sequenceWebpKb),
                        fmt(r.litPixelPct),
                        fmt(r.estDecodedMb),
                    ).joinToString("\t"),
                )
            }
        })

        val md = File(outRoot, "watch-perf.md")
        md.writeText(buildString {
            append(methodNotes)
            appendLine("## Classification counts")
            appendLine()
            for ((cap, n) in ShaderWaveWatchFaces.counts()) {
                appendLine("- **${cap.catalogLabel}:** $n")
            }
            appendLine()
            appendLine("## Perf table (measured)")
            appendLine()
            appendLine(
                "| Id | Capability | Still bake ms | Mean frame ms | Still KB | Ambient KB | " +
                    "Seq WebP KB | Frames | Ambient lit % | Est. decoded MB |",
            )
            appendLine("|----|------------|--------------:|--------------:|---------:|-----------:|----------:|-------:|--------------:|----------------:|")
            for (r in rows) {
                appendLine(
                    "| `${r.slug}` | ${r.capability.catalogLabel} | ${fmt(r.stillBakeMs)} | " +
                        "${fmtOrNa(r.meanFrameBakeMs)} | ${fmt(r.stillPngKb)} | ${fmt(r.ambientPngKb)} | " +
                        "${fmtOrNa(r.sequenceWebpKb)} | ${r.frameCount} | ${fmt(r.litPixelPct)} | " +
                        "${fmtOrNa(r.estDecodedMb)} |",
                )
            }
            appendLine()
            appendLine("Raw TSV: `watch-perf.tsv`")
        })

        // Also copy markdown summary next to catalog when docs path requested.
        System.getProperty("shaderwave.perf.docsDir")?.takeIf { it.isNotBlank() }?.let { docs ->
            val docsDir = File(docs)
            docsDir.mkdirs()
            tsv.copyTo(File(docsDir, "watch-perf.tsv"), overwrite = true)
            md.copyTo(File(docsDir, "watch-perf.md"), overwrite = true)
        }

        assertEquals(26, rows.size)
        assertTrue(tsv.isFile && tsv.length() > 0L)
        assertTrue(md.isFile && md.length() > 0L)
    }

    private data class PerfRow(
        val slug: String,
        val title: String,
        val capability: WatchFaceCapability,
        val sizePx: Int,
        val frameCount: Int,
        val stillBakeMs: Double,
        val meanFrameBakeMs: Double,
        val stillPngKb: Double,
        val ambientPngKb: Double,
        val sequencePngKb: Double,
        val sequenceWebpKb: Double,
        val litPixelPct: Double,
        val estDecodedMb: Double,
    )

    private fun fmt(v: Double): String =
        if (v.isNaN()) "not measured" else String.format(Locale.US, "%.1f", v)

    private fun fmtOrNa(v: Double): String = fmt(v)

    private fun writePng(file: File, bitmap: Bitmap) {
        file.parentFile?.mkdirs()
        file.outputStream().use { out ->
            assertTrue(
                "compress failed for $file",
                bitmap.compress(Bitmap.CompressFormat.PNG, 92, out),
            )
        }
        assertTrue("missing $file", file.isFile && file.length() > 0L)
    }

    private fun encodeAnimatedWebp(framesDir: File, webpOut: File, fps: Int): Boolean {
        val frames = framesDir.listFiles { f -> f.extension == "png" }?.sortedBy { it.name }
            ?: return false
        if (frames.isEmpty()) return false
        return try {
            val pb = ProcessBuilder(
                "ffmpeg", "-y", "-hide_banner", "-loglevel", "error",
                "-framerate", fps.toString(),
                "-i", File(framesDir, "%03d.png").absolutePath,
                "-c:v", "libwebp", "-lossless", "0", "-compression_level", "4",
                "-quality", "72",
                "-loop", "0",
                "-an",
                webpOut.absolutePath,
            )
            val proc = pb.start()
            val finished = proc.waitFor(120, TimeUnit.SECONDS)
            finished && proc.exitValue() == 0 && webpOut.isFile && webpOut.length() > 0L
        } catch (_: Exception) {
            false
        }
    }
}
