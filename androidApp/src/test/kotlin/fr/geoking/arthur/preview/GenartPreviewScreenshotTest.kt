package fr.geoking.arthur.preview

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import fr.geoking.arthur.genart.AnimationPalettes
import fr.geoking.arthur.genart.GenartCatalog
import fr.geoking.arthur.genart.GenartStillRenderer
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * Bakes one still preview PNG per genart engine into [screenshot.outputDir]
 * (default: repo `screenshots/`), named `#N-Name.png` from the catalog title.
 *
 * Run: `./gradlew :androidApp:generateGenartScreenshots`
 *
 * Optional props:
 * - `genart.screenshot.engines` — comma list of stable ids (`domainwarpfbm`),
 *   `genart.*` ids, enum names, or catalog numbers (`258`) to filter.
 * - `genart.screenshot.slugNames=true` — also write `<id>.png` (for docs catalogs).
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = Application::class)
class GenartPreviewScreenshotTest {

    @Test
    fun generateAllGenartPreviews() {
        val outDir = File(
            System.getProperty("screenshot.outputDir")
                ?: error("screenshot.outputDir system property required"),
        )
        outDir.mkdirs()
        assertTrue("output dir must exist: $outDir", outDir.isDirectory)

        val size = System.getProperty("genart.screenshot.size")?.toIntOrNull() ?: DEFAULT_SIZE
        val baseGeneration = System.getProperty("genart.screenshot.generation")?.toLongOrNull()
            ?: DEFAULT_GENERATION
        val filter = parseEngineFilter(System.getProperty("genart.screenshot.engines"))
        val slugNames = System.getProperty("genart.screenshot.slugNames")
            ?.equals("true", ignoreCase = true) == true
        // Shader catalog: vary palettes per engine (vivid/multicolor + some ambient-dark).
        val varyPalettes = System.getProperty("genart.screenshot.varyPalettes")
            ?.equals("true", ignoreCase = true) == true || slugNames

        val entries = GenartCatalog.entries().filter { entry ->
            filter == null || matchesFilter(entry, filter)
        }
        assertTrue("expected genart catalog entries after filter", entries.isNotEmpty())

        var written = 0
        for (entry in entries) {
            val parsed = parseTitle(entry.title)
                ?: error("Catalog title must be '#N - Name': ${entry.title}")
            val fileName = "#${parsed.number}-${parsed.name}.png"
            val file = File(outDir, fileName)
            val generation = if (varyPalettes) {
                AnimationPalettes.catalogGenerationFor(parsed.number, baseGeneration)
            } else {
                baseGeneration
            }

            val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            try {
                GenartStillRenderer.draw(
                    canvas = Canvas(bitmap),
                    engineId = entry.engine,
                    size = size,
                    generation = generation,
                )
                file.outputStream().use { out ->
                    assertTrue(
                        "compress failed for ${entry.id}",
                        bitmap.compress(Bitmap.CompressFormat.PNG, 92, out),
                    )
                }
                if (slugNames) {
                    val slug = entry.id.removePrefix("genart.").ifEmpty {
                        entry.engine.name.lowercase()
                    }
                    val slugFile = File(outDir, "$slug.png")
                    file.copyTo(slugFile, overwrite = true)
                }
            } finally {
                bitmap.recycle()
            }
            assertTrue("missing $file", file.isFile && file.length() > 0L)
            written++
        }
        assertTrue("wrote $written previews", written == entries.size)
        println("Wrote $written genart previews → ${outDir.absolutePath}")
    }

    private fun matchesFilter(entry: fr.geoking.arthur.genart.GenartCatalogEntry, filter: Set<String>): Boolean {
        val slug = entry.id.removePrefix("genart.")
        val number = parseTitle(entry.title)?.number?.toString()
        return entry.id in filter ||
            slug in filter ||
            entry.engine.name.lowercase() in filter ||
            entry.engine.name in filter ||
            (number != null && number in filter)
    }

    private fun parseEngineFilter(raw: String?): Set<String>? {
        if (raw.isNullOrBlank()) return null
        return raw.split(',')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .map { it.removePrefix("genart.") }
            .flatMap { listOf(it, "genart.$it", it.lowercase()) }
            .toSet()
            .ifEmpty { null }
    }

    private data class ParsedTitle(val number: Int, val name: String)

    private fun parseTitle(title: String): ParsedTitle? {
        val match = TITLE_REGEX.matchEntire(title.trim()) ?: return null
        val number = match.groupValues[1].toIntOrNull() ?: return null
        val name = match.groupValues[2].trim()
        if (name.isEmpty()) return null
        // Keep spaces; strip path separators only
        val safeName = name.replace('/', '-').replace('\\', '-')
        return ParsedTitle(number, safeName)
    }

    companion object {
        private val TITLE_REGEX = Regex("""^#(\d+)\s*-\s*(.+)$""")
        private const val DEFAULT_SIZE = 720
        private const val DEFAULT_GENERATION = 7L
    }
}
