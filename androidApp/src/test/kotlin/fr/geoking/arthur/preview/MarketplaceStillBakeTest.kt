package fr.geoking.arthur.preview

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Build
import fr.geoking.arthur.fractal.FractalStillRenderer
import fr.geoking.arthur.fractal.FractalType
import fr.geoking.arthur.genart.AnimationPalettes
import fr.geoking.arthur.genart.GenartCatalog
import fr.geoking.arthur.genart.GenartStillRenderer
import fr.geoking.arthur.genart.PaletteMood
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * Bakes bright 320² marketplace stills for store pack collages.
 *
 * Run: `./gradlew :androidApp:generateMarketplaceStills`
 *
 * Uses SoftBright / Vivid / Multicolor palettes only (never AmbientDark).
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = Application::class)
class MarketplaceStillBakeTest {

    @Test
    fun bakeMarketplaceStills() {
        val outProp = System.getProperty("marketplace.still.outDir").orEmpty()
        assumeTrue(
            "Skipped unless marketplace.still.outDir is set (use generateMarketplaceStills)",
            outProp.isNotBlank(),
        )
        val outDir = File(outProp)
        outDir.mkdirs()
        assertTrue(outDir.isDirectory)

        val size = 320
        var written = 0
        val onlyCandidates = System.getProperty("marketplace.still.candidatesOnly") == "true"
        val stills = if (onlyCandidates) CANDIDATE_STILLS else GENART_STILLS
        for ((fileStem, engineSlug) in stills) {
            val entry = GenartCatalog.entries().firstOrNull {
                it.id == "genart.$engineSlug" ||
                    it.id.removePrefix("genart.") == engineSlug ||
                    it.engine.name.equals(engineSlug, ignoreCase = true)
            } ?: error("Unknown genart engine for marketplace still: $engineSlug")
            val bitmap = pickBrightestStill(entry.engine, size, seedIndex = written)
            try {
                writeStill(File(outDir, "$fileStem.webp"), bitmap)
            } finally {
                bitmap.recycle()
            }
            written++
        }
        if (!onlyCandidates) for ((fileStem, type) in FRACTAL_STILLS) {
            val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            try {
                FractalStillRenderer.draw(
                    canvas = Canvas(bitmap),
                    type = type,
                    size = size,
                    generation = brightGeneration(written),
                )
                writeStill(File(outDir, "$fileStem.webp"), bitmap)
            } finally {
                bitmap.recycle()
            }
            written++
        }
        val expected = if (onlyCandidates) CANDIDATE_STILLS.size else GENART_STILLS.size
        assertTrue("expected marketplace stills (≥$expected)", written >= expected)
        println("Wrote $written marketplace stills → ${outDir.absolutePath}")
    }

    private fun brightGeneration(index: Int): Long {
        val bright = brightPaletteIndices()
        return bright[index % bright.size].toLong()
    }

    private fun brightPaletteIndices(): List<Int> {
        // Prefer high-luma SoftBright / Vivid / Multicolor stops (Pastel, Citrus, Candy…).
        val preferredNames = setOf(
            "Pastel Bright", "Citrus Pop", "Candy", "Rainbow Soft", "Neon Spectrum",
            "Ocean", "Golden Dusk", "Hot Magenta", "Amber Ember", "Prism",
        )
        val preferred = AnimationPalettes.all().mapIndexedNotNull { i, p ->
            if (p.name in preferredNames) i else null
        }
        val bright = preferred.ifEmpty {
            AnimationPalettes.all().mapIndexedNotNull { i, p ->
                if (p.mood != PaletteMood.AmbientDark) i else null
            }
        }
        check(bright.isNotEmpty()) { "no bright palettes" }
        return bright
    }

    /**
     * Tries several bright palettes / capture times and keeps the highest mean-luma still.
     * Store collages must stay readable; dark engines stay dark — report those, do not retouch.
     */
    private fun pickBrightestStill(
        engineId: fr.geoking.arthur.genart.GenartEngineId,
        size: Int,
        seedIndex: Int,
        attempts: Int = 8,
    ): Bitmap {
        val bright = brightPaletteIndices()
        var best: Bitmap? = null
        var bestLuma = -1.0
        for (attempt in 0 until attempts) {
            val generation = bright[(seedIndex + attempt * 3) % bright.size].toLong()
            val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            GenartStillRenderer.draw(
                canvas = Canvas(bitmap),
                engineId = engineId,
                size = size,
                generation = generation,
                palette = AnimationPalettes.fromGeneration(generation),
            )
            val luma = meanLuma(bitmap)
            if (luma > bestLuma) {
                best?.recycle()
                best = bitmap
                bestLuma = luma
            } else {
                bitmap.recycle()
            }
        }
        return checkNotNull(best) { "no still baked" }
    }

    private fun meanLuma(bitmap: Bitmap): Double {
        val w = bitmap.width
        val h = bitmap.height
        val step = maxOf(1, minOf(w, h) / 64)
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

    private fun writeStill(file: File, bitmap: Bitmap) {
        file.outputStream().use { out ->
            val format = if (Build.VERSION.SDK_INT >= 30) {
                Bitmap.CompressFormat.WEBP_LOSSY
            } else {
                @Suppress("DEPRECATION")
                Bitmap.CompressFormat.WEBP
            }
            assertTrue(
                "compress failed for ${file.name}",
                bitmap.compress(format, 82, out),
            )
        }
        assertTrue(file.isFile && file.length() > 0L)
    }

    companion object {
        /** drawable stem → genart engine slug (without genart. prefix). */
        private val GENART_STILLS = listOf(
            "mkt_nature_flower" to "flower",
            "mkt_nature_spring" to "seasonspringwash",
            "mkt_nature_fields" to "fields",
            "mkt_nature_summer" to "seasonsummerwash",
            // weather: skip rainbow + fireworks (engines bake nearly black) — report only
            "mkt_weather_daynight" to "daynightwash",
            "mkt_weather_drizzle" to "lightdrizzle",
            "mkt_weather_clouds" to "clouds",
            "mkt_weather_heathaze" to "heathaze",
            "mkt_water_ocean" to "oceanswell",
            "mkt_water_marble" to "marblecaustics",
            "mkt_water_pool" to "waveinterferencepool",
            "mkt_earth_canyonlight" to "canyonlight",
            "mkt_earth_continents" to "continents",
            "mkt_earth_mountains" to "mountains",
            "mkt_earth_dunes" to "canyondunes",
            "mkt_planets_plasma" to "plasmanova",
            "mkt_planets_saturn" to "saturnrings",
            "mkt_planets_nebula" to "nebula",
            "mkt_planets_milkyway" to "milkyway",
            "mkt_vintage_retrowave" to "retrowave",
            "mkt_vintage_neonhighway" to "neonhighway",
            "mkt_vintage_usretrowave" to "usretrowave",
            "mkt_vintage_diner" to "usdinerneon",
            "mkt_abstract_ribbons" to "ribbons",
            "mkt_abstract_chromatic" to "chromaticblobs",
            "mkt_abstract_metaballs" to "softmetaballs",
            "mkt_abstract_plasma" to "cosineplasma",
            "mkt_geometry_diamond" to "diamondweave",
            "mkt_geometry_hex" to "hextruchetflow",
            "mkt_geometry_circles" to "circlepackripple",
            "mkt_geometry_apollonian" to "apollonianglow",
            "mkt_illusions_penrose" to "penrosetriangle",
            "mkt_illusions_kanizsa" to "kanizsa",
            "mkt_illusions_checker" to "checkershadow",
            "mkt_illusions_cafewall" to "cafewall",
            // animals: dog engines + aquarium bake poorly as stills — three clear works only
            "mkt_animals_cat" to "catwindow",
            "mkt_animals_panda" to "pandasit",
            "mkt_animals_bamboo" to "pandabamboo",
            // light: skip fireflies / softgodrays / citylights (too dark as stills)
            "mkt_light_sunshine" to "sunshine",
            "mkt_light_frosted" to "frostedwindowdawn",
            "mkt_light_lantern" to "paperlantern",
            "mkt_light_moonripples" to "moonlightripples",
            "mkt_material_sumi" to "sumiwash",
            "mkt_material_cloth" to "billowcloth",
            "mkt_material_glassorb" to "glassorb",
            "mkt_material_frost" to "frostcrystals",
            "mkt_interior_bookshelf" to "bookshelfglow",
            "mkt_interior_stairwell" to "volumetricstairwell",
            "mkt_interior_dust" to "windowdustmotes",
            "mkt_interior_shadows" to "softshadows",
            "mkt_fire_lava" to "lavasun",
            "mkt_fire_embers" to "fireembers",
            "mkt_zen_enso" to "zenenso",
            "mkt_zen_stones" to "zenstoneripples",
            "mkt_zen_mandala" to "spiralmandala",
            "mkt_zen_nested" to "nestedpack",
            "mkt_dream_aurora" to "aurorawash",
            "mkt_dream_orbs" to "lucidorbs",
            "mkt_dream_veil" to "dreamveil",
            "mkt_dream_sleep" to "sleepparallax",
            "mkt_auto_velo" to "velogoldenhour",
            "mkt_auto_avion" to "avionsunriseband",
            "mkt_auto_moto" to "motodawnride",
            "mkt_auto_train" to "traincountryside",
            "mkt_physarum_maze" to "reactionmaze",
            "mkt_physarum_waves" to "reactionwaves",
            "mkt_physarum_corals" to "reactioncorals",
            "mkt_physarum_mitosis" to "reactionmitosis",
        )

        /** Extra engines to score when picking brighter pack previews. */
        private val CANDIDATE_STILLS = listOf(
            "cand_weather_heathaze" to "heathaze",
            "cand_weather_rainonglass" to "rainonglass",
            "cand_weather_fireworks" to "fireworks",
            "cand_weather_harbor" to "harbormist",
            "cand_weather_waterfall" to "waterfallmist",
            "cand_weather_steam" to "steamcurl",
            "cand_weather_eclipse" to "eclipsecorona",
            "cand_weather_aurora" to "aurora",
            "cand_weather_storm" to "storm",
            "cand_animals_catsleep" to "catsleep",
            "cand_animals_cattail" to "cattail",
            "cand_animals_fish" to "fishschool",
            "cand_animals_panda" to "pandasit",
            "cand_animals_bamboo" to "pandabamboo",
            "cand_animals_bird" to "birdflock",
            "cand_animals_dogwalk" to "dogdistantwalk",
            "cand_animals_terrarium" to "terrariumdrip",
            "cand_animals_windchime" to "windchime",
            "cand_light_sunbeams" to "sunbeams",
            "cand_light_candle" to "candleember",
            "cand_light_moon" to "moon",
            "cand_light_frosted" to "frostedwindowdawn",
            "cand_light_glow" to "glowparticleswarm",
            "cand_light_lampdark" to "lampindarkness",
            "cand_light_moonripples" to "moonlightripples",
            "cand_water_bubbles" to "bubbles",
            "cand_water_air" to "airbubbles",
            "cand_water_marble" to "marblecaustics",
            "cand_water_lattice" to "causticlattice",
            "cand_water_ocean" to "oceanswell",
            "cand_water_caustics" to "caustics",
            "cand_water_tide" to "softtideripples",
            "cand_water_pool" to "waveinterferencepool",
            "cand_fire_embers" to "fireembers",
            "cand_fire_smoke" to "smoke",
            "cand_fire_fire" to "fire",
            "cand_fire_lava" to "lavasun",
            "cand_fire_multi" to "multiflames",
            "cand_fire_hearth" to "hearthglow",
            "cand_material_inkwater" to "inkinwater",
            "cand_material_crystal" to "crystalcavernglow",
            "cand_material_prismcave" to "prismcave",
            "cand_material_softray" to "softrayorbs",
            "cand_material_sumi" to "sumiwash",
            "cand_material_cloth" to "billowingcloth",
            "cand_material_glassorb" to "glassorb",
            "cand_interior_lamp" to "floorlamppool",
            "cand_interior_dust" to "windowdustmotes",
            "cand_zen_enso" to "zenenso",
            "cand_zen_halos" to "driftinghalos",
            "cand_zen_incense" to "zenincense",
            "cand_zen_stones" to "zenstoneripples",
            "cand_zen_orbit" to "kaleidoorbit",
            "cand_zen_nested" to "nestedpack",
            "cand_physarum_corals" to "reactioncorals",
            "cand_physarum_bloom" to "physarumbloom",
            "cand_physarum_veins" to "physarumveins",
            "cand_physarum_drift" to "physarumdrift",
            "cand_physarum_blobs" to "reactionblobs",
            "cand_physarum_mitosis" to "reactionmitosis",
            "cand_physarum_filament" to "physarumfilament",
            "cand_dream_aurora" to "aurorawash",
            "cand_abstract_orbs" to "softsdforbs",
        )

        private val FRACTAL_STILLS = listOf(
            "mkt_fractal_mandelbrot" to FractalType.Mandelbrot,
            "mkt_fractal_julia" to FractalType.Julia,
            "mkt_fractal_burningship" to FractalType.BurningShip,
            "mkt_fractal_tricorn" to FractalType.Tricorn,
        )
    }
}
