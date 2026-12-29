package fr.geoking.arthur.preview

import java.io.File
import javax.imageio.ImageIO

/**
 * Rejects Roborazzi semantics-tree Dump images (coloured rectangles + "Node at …"
 * callouts) so they can never be committed as Play Store TV screenshots.
 *
 * Dump heuristics (all must look like a real raster UI):
 * - Exact 1920×1080
 * - Not dominated by Dump's magenta/pink annotation boxes
 * - Has enough distinct mid-tone colour (real artwork / Material surfaces)
 */
internal object TvScreenshotDumpGuard {
    fun assertNativeResolution(file: File) {
        val image = ImageIO.read(file)
            ?: error("Cannot read screenshot: ${file.absolutePath}")
        check(
            image.width == TvPreviewScreenshotCapture.OutputWidthPx &&
                image.height == TvPreviewScreenshotCapture.OutputHeightPx,
        ) {
            "TV screenshot ${file.name} must be native " +
                "${TvPreviewScreenshotCapture.OutputWidthPx}×" +
                "${TvPreviewScreenshotCapture.OutputHeightPx} px, " +
                "was ${image.width}×${image.height}. Do not upscale dumps or low-res captures."
        }
    }

    fun assertRealScreenshot(file: File) {
        val image = ImageIO.read(file)
            ?: error("Cannot read screenshot: ${file.absolutePath}")
        assertNativeResolution(file)

        val w = image.width
        val h = image.height
        var magentaish = 0
        var yellowish = 0
        var samples = 0
        // Sample a grid — Dump mode paints saturated magenta callouts + yellow/green layers.
        val stepX = (w / 64).coerceAtLeast(1)
        val stepY = (h / 36).coerceAtLeast(1)
        var y = 0
        while (y < h) {
            var x = 0
            while (x < w) {
                val rgb = image.getRGB(x, y)
                val r = (rgb shr 16) and 0xff
                val g = (rgb shr 8) and 0xff
                val b = rgb and 0xff
                samples++
                // Dump annotation boxes: high R+B, low G (magenta/pink labels).
                if (r > 160 && b > 120 && g < 100 && r - g > 60) magentaish++
                // Dump layer fills: high R+G, low B (yellow overlays).
                if (r > 180 && g > 160 && b < 100) yellowish++
                x += stepX
            }
            y += stepY
        }
        val magentaRatio = magentaish.toDouble() / samples
        val yellowRatio = yellowish.toDouble() / samples
        check(magentaRatio < 0.08 && yellowRatio < 0.12) {
            "TV screenshot ${file.name} looks like a Roborazzi semantics Dump " +
                "(magentaRatio=${"%.3f".format(magentaRatio)}, " +
                "yellowRatio=${"%.3f".format(yellowRatio)}). " +
                "Require @GraphicsMode(NATIVE) + CaptureType.Screenshot. " +
                "Path: ${file.absolutePath}"
        }

        // Real UI has some non-near-black pixels; empty/black-only dumps fail too.
        var nonBlack = 0
        y = 0
        while (y < h) {
            var x = 0
            while (x < w) {
                val rgb = image.getRGB(x, y)
                val r = (rgb shr 16) and 0xff
                val g = (rgb shr 8) and 0xff
                val b = rgb and 0xff
                if (r + g + b > 40) nonBlack++
                x += stepX * 2
            }
            y += stepY * 2
        }
        val nonBlackRatio = nonBlack.toDouble() / ((w / (stepX * 2) + 1) * (h / (stepY * 2) + 1))
        check(nonBlackRatio > 0.05) {
            "TV screenshot ${file.name} is nearly blank (nonBlackRatio=${"%.3f".format(nonBlackRatio)})"
        }
    }

    /**
     * When a French capture that contains UI text exists alongside English, they must
     * not be byte-identical (locale must actually be applied).
     */
    fun assertLocalizedDiffersFromEnglishIfPresent(
        file: File,
        root: File,
        fileName: String,
        lang: String,
    ) {
        if (lang != "fr") return
        val enFile = File(ScreenshotLocales.outputDir(root, "en"), fileName)
        if (!enFile.isFile || !file.isFile) return
        check(!file.readBytes().contentEquals(enFile.readBytes())) {
            "FR screenshot $fileName is byte-identical to EN — French locale was not applied. " +
                "FR=${file.absolutePath} EN=${enFile.absolutePath}"
        }
    }

    /** Used by standalone unit test over committed screenshots/tv trees. */
    fun scanDirectory(dir: File): List<String> {
        if (!dir.isDirectory) return emptyList()
        val failures = mutableListOf<String>()
        dir.walkTopDown()
            .filter { it.isFile && it.extension.equals("png", ignoreCase = true) }
            .forEach { file ->
                runCatching { assertRealScreenshot(file) }
                    .onFailure { failures += "${file.relativeTo(dir.parentFile ?: dir)}: ${it.message}" }
            }
        // FR text captures must differ from EN. Pack pages + marketplace are the critical
        // cases (they previously shipped as EN bytes under screenshots/tv/fr/).
        val frRoot = File(dir, "fr")
        val enRoot = File(dir, "en")
        if (frRoot.isDirectory && enRoot.isDirectory) {
            frRoot.walkTopDown()
                .filter { it.isFile && it.extension.equals("png", ignoreCase = true) }
                .forEach { frFile ->
                    val rel = frFile.relativeTo(frRoot).path.replace('\\', '/')
                    val isTextUi = rel.startsWith("packs/") ||
                        rel.contains("marketplace", ignoreCase = true)
                    if (!isTextUi) return@forEach
                    val enFile = File(enRoot, rel)
                    if (!enFile.isFile) return@forEach
                    runCatching {
                        check(!frFile.readBytes().contentEquals(enFile.readBytes())) {
                            "FR $rel is byte-identical to EN — locale not applied"
                        }
                    }.onFailure { failures += "fr/$rel: ${it.message}" }
                }
        }
        return failures
    }
}
