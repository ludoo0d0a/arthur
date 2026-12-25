package fr.geoking.arthur.genart

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Build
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
import kotlin.system.measureNanoTime

/**
 * Measures real Canvas still-bake cost for shader-wave engines at TV internal
 * resolutions (1080p / 4K × Low/Medium/High).
 *
 * Enabled when `shaderwave.tvperf.outputDir` is set
 * (`./gradlew measureShaderTvPerf`).
 *
 * Environment: Robolectric `@GraphicsMode(NATIVE)` on JVM (Cloud Agent / CI VM).
 * This is **Canvas still-bake wall time**, not live AGSL/`RuntimeShader` FPS on a
 * TV SoC. Live AGSL FPS on device = **not measured** here (see tv-perf.md for
 * adb instructions).
 *
 * Writes `tv-perf.tsv` + `tv-perf.md` (and copies into docs/shaders when docsDir set).
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = Application::class)
class ShaderWaveTvPerfTest {

    @Test
    fun measureShaderWaveTvBakeCosts() {
        val outProp = System.getProperty("shaderwave.tvperf.outputDir")
        assumeTrue("shaderwave.tvperf.outputDir not set — skip", !outProp.isNullOrBlank())
        val outRoot = File(outProp!!)
        outRoot.mkdirs()
        assertTrue(outRoot.isDirectory)

        val generation = System.getProperty("shaderwave.tvperf.generation")?.toLongOrNull()
            ?: 12L // Neon Spectrum — vivid palette sample
        val framesPerCell = System.getProperty("shaderwave.tvperf.frames")?.toIntOrNull() ?: 3
        val displaySides = listOf(1080, 2160) // 1080p / 4K min-side
        val qualities = listOf(GenartQuality.Low, GenartQuality.Medium, GenartQuality.High)

        // Warm JIT / Robolectric graphics.
        run {
            val warmId = ShaderWaveWatchFaces.engineIds.first()
            val size = GenartPerf.internalSizePx(1080, GenartQuality.Medium)
            bakeStill(warmId, size, generation).recycle()
        }

        val rows = mutableListOf<PerfRow>()
        val methodNotes = buildString {
            appendLine("## Measuring method")
            appendLine()
            appendLine("- **Host:** Robolectric `GraphicsMode.NATIVE`, SDK 34, JVM unit test")
            appendLine("  (`:androidApp` / `ShaderWaveTvPerfTest`).")
            appendLine("- **What is measured:** wall-clock `System.nanoTime` around")
            appendLine("  `GenartStillRenderer.draw` (Canvas CPU still path / Auto-style bake).")
            appendLine("- **Internal sizes:** for each display min-side (1080 = 1080p panel,")
            appendLine("  2160 = 4K panel) and each [GenartQuality], bake at")
            appendLine("  `GenartPerf.internalSizePx(displayMin, quality)` — the live TV")
            appendLine("  buffer size before smooth upscale.")
            appendLine("- **Samples:** $framesPerCell timed draws after one warmup per cell;")
            appendLine("  report mean ms.")
            appendLine("- **Palette:** generation=$generation (vivid Neon Spectrum sample).")
            appendLine("- **AGSL live / RuntimeShader FPS:** **not measured** on this JVM host")
            appendLine("  (still bakers are Canvas). Device TV FPS: see “Real TV box” below.")
            appendLine("- **Not measured:** Chromecast / Google TV box FPS, thermal throttling,")
            appendLine("  dual-engine crossfade cost, pairing push latency.")
            appendLine()
        }

        for (engineId in ShaderWaveWatchFaces.engineIds) {
            val desc = GenartRegistry.descriptorFor(engineId)
            val slug = desc.stableId.removePrefix("genart.")
            for (displayMin in displaySides) {
                for (quality in qualities) {
                    val size = GenartPerf.internalSizePx(displayMin, quality)
                    // Warmup
                    bakeStill(engineId, size, generation).recycle()
                    var totalNs = 0L
                    repeat(framesPerCell) {
                        lateinit var bmp: Bitmap
                        totalNs += measureNanoTime {
                            bmp = bakeStill(engineId, size, generation)
                        }
                        bmp.recycle()
                    }
                    val meanMs = (totalNs / framesPerCell.toDouble()) / 1_000_000.0
                    rows.add(
                        PerfRow(
                            slug = slug,
                            displayMinPx = displayMin,
                            quality = quality,
                            internalSizePx = size,
                            canvasBakeMs = meanMs,
                            agslLiveMs = Double.NaN, // not measured on Robolectric
                        ),
                    )
                    println(
                        "tv-perf $slug ${displayMin}p ${quality.name} " +
                            "internal=${size}px mean=${"%.1f".format(Locale.US, meanMs)}ms",
                    )
                }
            }
        }

        // Derive cost tiers from 1080p Medium bake times and rewrite preset suggestions.
        val medium1080 = rows
            .filter { it.displayMinPx == 1080 && it.quality == GenartQuality.Medium }
            .associate { it.slug to it.canvasBakeMs }

        val tsv = File(outRoot, "tv-perf.tsv")
        tsv.writeText(
            buildString {
                appendLine(
                    listOf(
                        "slug",
                        "displayMinPx",
                        "quality",
                        "internalSizePx",
                        "canvasBakeMs",
                        "agslLiveMs",
                        "costTier",
                        "recommendedCeiling",
                    ).joinToString("\t"),
                )
                for (r in rows) {
                    val tier = ShaderWaveTvPresets.classifyFromBakeMs(
                        medium1080[r.slug] ?: Double.NaN,
                    )
                    val ceiling = when (tier) {
                        ShaderWaveTvPresets.CostTier.Light -> GenartQuality.High
                        ShaderWaveTvPresets.CostTier.Moderate -> GenartQuality.Medium
                        ShaderWaveTvPresets.CostTier.Heavy -> GenartQuality.Low
                    }
                    appendLine(
                        listOf(
                            r.slug,
                            r.displayMinPx,
                            r.quality.name,
                            r.internalSizePx,
                            fmt(r.canvasBakeMs),
                            fmt(r.agslLiveMs),
                            tier.name,
                            ceiling.name,
                        ).joinToString("\t"),
                    )
                }
            },
        )

        val md = File(outRoot, "tv-perf.md")
        md.writeText(
            buildString {
                append(methodNotes)
                appendLine("## Classification (from 1080p Medium Canvas bake)")
                appendLine()
                appendLine("| Id | 1080p Med bake ms | Cost tier | TV ceiling |")
                appendLine("|----|------------------:|-----------|------------|")
                for (slug in ShaderWaveWatchFaces.engineIds.map {
                    GenartRegistry.descriptorFor(it).stableId.removePrefix("genart.")
                }) {
                    val ms = medium1080[slug] ?: Double.NaN
                    val tier = ShaderWaveTvPresets.classifyFromBakeMs(ms)
                    val ceiling = when (tier) {
                        ShaderWaveTvPresets.CostTier.Light -> "High"
                        ShaderWaveTvPresets.CostTier.Moderate -> "Medium"
                        ShaderWaveTvPresets.CostTier.Heavy -> "Low"
                    }
                    appendLine("| `$slug` | ${fmt(ms)} | ${tier.name} | $ceiling |")
                }
                appendLine()
                appendLine("## Perf table (measured Canvas bake ms)")
                appendLine()
                appendLine(
                    "| Id | 1080 Low | 1080 Med | 1080 High | 4K Low | 4K Med | 4K High | " +
                        "AGSL live |",
                )
                appendLine(
                    "|----|---------:|---------:|----------:|-------:|-------:|--------:|----------|",
                )
                for (slug in ShaderWaveWatchFaces.engineIds.map {
                    GenartRegistry.descriptorFor(it).stableId.removePrefix("genart.")
                }) {
                    fun cell(display: Int, q: GenartQuality): String =
                        fmt(
                            rows.firstOrNull {
                                it.slug == slug && it.displayMinPx == display && it.quality == q
                            }?.canvasBakeMs ?: Double.NaN,
                        )
                    appendLine(
                        "| `$slug` | ${cell(1080, GenartQuality.Low)} | " +
                            "${cell(1080, GenartQuality.Medium)} | " +
                            "${cell(1080, GenartQuality.High)} | " +
                            "${cell(2160, GenartQuality.Low)} | " +
                            "${cell(2160, GenartQuality.Medium)} | " +
                            "${cell(2160, GenartQuality.High)} | not measured |",
                    )
                }
                appendLine()
                appendLine("## Real TV box (fill the gaps)")
                appendLine()
                appendLine("Live AGSL FPS on a Chromecast with Google TV (or similar) is **not")
                appendLine("measured** in this harness. To capture it via adb:")
                appendLine()
                appendLine("```bash")
                appendLine("# 1. Install a fullDebug APK on the TV")
                appendLine("./gradlew :androidApp:installFullDebug")
                appendLine("adb connect <tv-ip>")
                appendLine()
                appendLine("# 2. Start ambient with a genart rotation (Dream or AmbientActivity)")
                appendLine("adb shell am start -n fr.geoking.arthur/.tv.AmbientActivity")
                appendLine()
                appendLine("# 3. GFX info while ambient runs (package may need to be resumed)")
                appendLine("adb shell dumpsys gfxinfo fr.geoking.arthur framestats")
                appendLine("# or continuous:")
                appendLine("adb shell dumpsys gfxinfo fr.geoking.arthur reset")
                appendLine("# …wait 10s…")
                appendLine("adb shell dumpsys gfxinfo fr.geoking.arthur")
                appendLine()
                appendLine("# 4. Optional systrace / Perfetto for GPU time")
                appendLine("```")
                appendLine()
                appendLine("Record p50/p95 frame ms at 1080p and 4K, per quality preset and")
                appendLine("target FPS (30/60), then paste into this doc and catalog entries.")
                appendLine()
                appendLine("Raw TSV: `tv-perf.tsv`")
                appendLine()
                appendLine("SDK_INT on host: ${Build.VERSION.SDK_INT}")
            },
        )

        System.getProperty("shaderwave.tvperf.docsDir")?.takeIf { it.isNotBlank() }?.let { docs ->
            val docsDir = File(docs)
            docsDir.mkdirs()
            tsv.copyTo(File(docsDir, "tv-perf.tsv"), overwrite = true)
            md.copyTo(File(docsDir, "tv-perf.md"), overwrite = true)
        }

        assertEquals(26 * displaySides.size * qualities.size, rows.size)
        assertTrue(tsv.isFile && tsv.length() > 0L)
        assertTrue(md.isFile && md.length() > 0L)
    }

    private data class PerfRow(
        val slug: String,
        val displayMinPx: Int,
        val quality: GenartQuality,
        val internalSizePx: Int,
        val canvasBakeMs: Double,
        val agslLiveMs: Double,
    )

    private fun bakeStill(engineId: GenartEngineId, size: Int, generation: Long): Bitmap {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        GenartStillRenderer.draw(canvas, engineId, size, generation)
        return bmp
    }

    private fun fmt(v: Double): String =
        if (v.isNaN()) "not measured" else String.format(Locale.US, "%.1f", v)
}
