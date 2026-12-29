package fr.geoking.arthur.preview

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import fr.geoking.arthur.genart.AnimationPalettes
import fr.geoking.arthur.genart.GenartCatalog
import fr.geoking.arthur.genart.GenartEngineId
import fr.geoking.arthur.genart.GenartStillRenderer
import fr.geoking.arthur.genart.PaletteMood
import fr.geoking.arthur.shared.domain.Artwork
import fr.geoking.arthur.shared.domain.ArtworkKind
import fr.geoking.arthur.shared.source.GenartSource
import org.robolectric.RuntimeEnvironment
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.max
import kotlin.math.min

/**
 * Website / Play ambient stills for phone screenshots.
 *
 * Cause of the old "band": previews used a square 720² Painting still. The real app's
 * [fr.geoking.arthur.ui.components.StillContentScale] caps crop at 20%, so square art
 * letterboxes on a tall phone. Live Genart fills the viewport; these portraits are
 * cover-cropped high-res bakers that match that full-bleed look without hanging
 * Roborazzi on [fr.geoking.arthur.genart.GenartEffectCanvas].
 *
 * Soft Sunshine / flat sky fields are excluded — they win raw luma but look empty on
 * the marketing site. Flower Bloom is the TV listing favourite and the owner's pick.
 */
internal object PhoneAmbientScreenshotArtwork {
    /** Phone content @ xxhdpi (matches [PhoneScreenContentWidth]/[PhoneScreenContentHeight]). */
    private const val PortraitWidthPx = 1233
    private const val PortraitHeightPx = 2673
    private const val BakeSizePx = 2673

    /**
     * Bright / multicolour candidates. Soft Sunshine intentionally omitted — flat
     * blue fields score high luma and used to beat structured blooms.
     */
    private val Candidates: List<Candidate> = listOf(
        Candidate(GenartEngineId.Flower, "genart.flower", "#76 - Flower Bloom", "#76 - Éclosion de fleur"),
        Candidate(
            GenartEngineId.CherryBlossoms,
            "genart.cherryblossoms",
            "#28 - Cherry Blossom Petals",
            "#28 - Pétales de cerisier",
        ),
        Candidate(GenartEngineId.Rainbow, "genart.rainbow", "#41 - Soft Rainbow", "#41 - Arc-en-ciel doux"),
        Candidate(GenartEngineId.Nebula, "genart.nebula", "#30 - Nebula Drift", "#30 - Nébuleuse dérivante"),
        Candidate(
            GenartEngineId.ChromaticBlobs,
            "genart.chromaticblobs",
            "#87 - Chromatic Blobs",
            "#87 - Blobs chromatiques",
        ),
    )

    private data class Candidate(
        val engine: GenartEngineId,
        val id: String,
        val titleEn: String,
        val titleFr: String,
    )

    private data class Picked(
        val candidate: Candidate,
        val file: File,
        val meanLuma: Double,
        val colorfulness: Double,
        val generation: Long,
        val score: Double,
    )

    private val cache = ConcurrentHashMap<File, Picked>()

    /** Last pick metadata for reports / assertions (null until [artwork] runs). */
    @Volatile
    var lastPickSummary: String? = null
        private set

    fun artwork(outputRoot: File = defaultOutputRoot()): Artwork {
        val picked = pickOrBake(outputRoot)
        lastPickSummary =
            "${picked.candidate.id} gen=${picked.generation} " +
                "luma=${"%.1f".format(picked.meanLuma)} " +
                "color=${"%.1f".format(picked.colorfulness)} → ${picked.file.name}"
        System.err.println("PhoneAmbientScreenshotArtwork: $lastPickSummary")
        val lang = currentLang()
        val title = if (lang == "fr") {
            GenartCatalog.entries().firstOrNull { it.id == picked.candidate.id }?.title
                ?: picked.candidate.titleFr
        } else {
            picked.candidate.titleEn
        }
        return Artwork(
            id = picked.candidate.id,
            title = title,
            attribution = "Arthur Genart",
            sourceId = GenartSource.ID,
            kind = ArtworkKind.Painting,
            localPath = picked.file.absolutePath,
        )
    }

    private fun defaultOutputRoot(): File {
        val configured = System.getProperty("screenshot.outputDir")
        val base = if (!configured.isNullOrBlank()) {
            File(configured).parentFile ?: File("androidApp/build/screenshot-ambient")
        } else {
            File("androidApp/build/screenshot-ambient")
        }
        return File(base, "ambient-portrait").also { it.mkdirs() }
    }

    private fun currentLang(): String {
        val locales = RuntimeEnvironment.getApplication().resources.configuration.locales
        return locales[0]?.language?.lowercase()?.ifBlank { "en" } ?: "en"
    }

    private fun pickOrBake(outputRoot: File): Picked {
        cache[outputRoot]?.let { return it }
        synchronized(this) {
            cache[outputRoot]?.let { return it }
            outputRoot.mkdirs()
            val brightGens = brightPaletteGenerations()
            val scored = mutableListOf<Picked>()
            for ((index, candidate) in Candidates.withIndex()) {
                // Flower gets more palette attempts — preferred artwork.
                val attempts = if (candidate.engine == GenartEngineId.Flower) 8 else 4
                for (attempt in 0 until attempts) {
                    val generation = brightGens[(index * 7 + attempt * 3) % brightGens.size]
                    val square = Bitmap.createBitmap(BakeSizePx, BakeSizePx, Bitmap.Config.ARGB_8888)
                    GenartStillRenderer.draw(
                        canvas = Canvas(square),
                        engineId = candidate.engine,
                        size = BakeSizePx,
                        generation = generation,
                        palette = AnimationPalettes.fromGeneration(generation),
                    )
                    val portrait = coverCrop(square, PortraitWidthPx, PortraitHeightPx)
                    square.recycle()
                    val luma = meanLuma(portrait)
                    val color = meanColorfulness(portrait)
                    // Colour span dominates; Flower prior keeps it ahead of flat-ish fallbacks.
                    val score = luma * 0.25 + color * 1.75 +
                        when (candidate.engine) {
                            GenartEngineId.Flower -> 40.0
                            GenartEngineId.CherryBlossoms -> 12.0
                            GenartEngineId.Rainbow -> 8.0
                            else -> 0.0
                        }
                    val out = File(outputRoot, "candidate_${candidate.engine.name}_$attempt.png")
                    writePng(out, portrait)
                    scored.add(Picked(candidate, out, luma, color, generation, score))
                    portrait.recycle()
                }
            }
            // Prefer Flower when any bake is readable; otherwise best non-flat among all.
            val flowerOk = scored.filter {
                it.candidate.engine == GenartEngineId.Flower &&
                    it.meanLuma >= 18.0 &&
                    it.colorfulness >= 12.0
            }
            val best = flowerOk.maxByOrNull { it.score }
                ?: scored.filter { it.meanLuma >= 18.0 && it.colorfulness >= 16.0 }
                    .maxByOrNull { it.score }
                ?: scored.maxByOrNull { it.score }
            val picked = checkNotNull(best) { "No ambient portrait still baked" }
            check(picked.candidate.engine != GenartEngineId.Sunshine) {
                "Soft Sunshine must not ship for website ambient"
            }
            check(picked.meanLuma >= 16.0) {
                "Ambient still too dark (luma=${picked.meanLuma}). Tried: " +
                    Candidates.joinToString { it.id }
            }
            val finalOut = File(outputRoot, "ambient_portrait.png")
            picked.file.copyTo(finalOut, overwrite = true)
            val finalized = picked.copy(file = finalOut)
            // Drop intermediate candidate PNGs to keep the bake dir small.
            scored.forEach { c ->
                if (c.file != finalOut && c.file.name.startsWith("candidate_")) {
                    c.file.delete()
                }
            }
            cache[outputRoot] = finalized
            return finalized
        }
    }

    private fun brightPaletteGenerations(): List<Long> {
        val preferredNames = setOf(
            "Pastel Bright", "Citrus Pop", "Candy", "Rainbow Soft", "Neon Spectrum",
            "Ocean", "Golden Dusk", "Hot Magenta", "Amber Ember", "Prism",
            "Aurora Neon", "Iridescent", "Rose Dusk",
        )
        val preferred = AnimationPalettes.all().mapIndexedNotNull { i, p ->
            if (p.name in preferredNames) i.toLong() else null
        }
        if (preferred.isNotEmpty()) return preferred
        return AnimationPalettes.all().mapIndexedNotNull { i, p ->
            if (p.mood != PaletteMood.AmbientDark) i.toLong() else null
        }.ifEmpty { listOf(3L, 7L, 11L, 17L, 23L, 29L, 41L, 53L) }
    }

    private fun coverCrop(src: Bitmap, dstW: Int, dstH: Int): Bitmap {
        val scale = max(dstW.toFloat() / src.width, dstH.toFloat() / src.height)
        val drawW = max(1, (src.width * scale).toInt())
        val drawH = max(1, (src.height * scale).toInt())
        val left = (drawW - dstW) / 2
        val top = (drawH - dstH) / 2
        val scaled = Bitmap.createBitmap(drawW, drawH, Bitmap.Config.ARGB_8888)
        Canvas(scaled).drawBitmap(
            src,
            Rect(0, 0, src.width, src.height),
            Rect(0, 0, drawW, drawH),
            Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG),
        )
        val cropped = Bitmap.createBitmap(scaled, left, top, dstW, dstH)
        scaled.recycle()
        return cropped
    }

    private fun meanLuma(bitmap: Bitmap): Double {
        val w = bitmap.width
        val h = bitmap.height
        val step = max(1, min(w, h) / 64)
        var sum = 0.0
        var n = 0
        var y = 0
        while (y < h) {
            var x = 0
            while (x < w) {
                val c = bitmap.getPixel(x, y)
                val r = (c shr 16) and 0xff
                val g = (c shr 8) and 0xff
                val b = c and 0xff
                sum += 0.2126 * r + 0.7152 * g + 0.0722 * b
                n++
                x += step
            }
            y += step
        }
        return if (n == 0) 0.0 else sum / n
    }

    private fun meanColorfulness(bitmap: Bitmap): Double {
        val w = bitmap.width
        val h = bitmap.height
        val step = max(1, min(w, h) / 64)
        var sum = 0.0
        var n = 0
        var y = 0
        while (y < h) {
            var x = 0
            while (x < w) {
                val c = bitmap.getPixel(x, y)
                val r = ((c shr 16) and 0xff).toDouble()
                val g = ((c shr 8) and 0xff).toDouble()
                val b = (c and 0xff).toDouble()
                val maxC = max(r, max(g, b))
                val minC = min(r, min(g, b))
                sum += maxC - minC
                n++
                x += step
            }
            y += step
        }
        return if (n == 0) 0.0 else sum / n
    }

    private fun writePng(file: File, bitmap: Bitmap) {
        file.parentFile?.mkdirs()
        file.outputStream().use { out ->
            check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) {
                "PNG compress failed for ${file.absolutePath}"
            }
        }
        check(file.isFile && file.length() > 0L) { "Empty ambient still ${file.absolutePath}" }
    }
}
