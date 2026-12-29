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
        for ((fileStem, engineSlug) in GENART_STILLS) {
            val entry = GenartCatalog.entries().firstOrNull {
                it.id == "genart.$engineSlug" ||
                    it.id.removePrefix("genart.") == engineSlug ||
                    it.engine.name.equals(engineSlug, ignoreCase = true)
            } ?: error("Unknown genart engine for marketplace still: $engineSlug")
            val generation = brightGeneration(written)
            val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            try {
                GenartStillRenderer.draw(
                    canvas = Canvas(bitmap),
                    engineId = entry.engine,
                    size = size,
                    generation = generation,
                    palette = AnimationPalettes.fromGeneration(generation),
                )
                writeStill(File(outDir, "$fileStem.webp"), bitmap)
            } finally {
                bitmap.recycle()
            }
            written++
        }
        for ((fileStem, type) in FRACTAL_STILLS) {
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
        assertTrue("expected marketplace stills", written >= GENART_STILLS.size)
        println("Wrote $written marketplace stills → ${outDir.absolutePath}")
    }

    private fun brightGeneration(index: Int): Long {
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
        return bright[index % bright.size].toLong()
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
            "mkt_weather_rainbow" to "rainbow",
            "mkt_weather_daynight" to "daynightwash",
            "mkt_weather_drizzle" to "lightdrizzle",
            "mkt_weather_clouds" to "clouds",
            "mkt_water_caustics" to "caustics",
            "mkt_water_bubbles" to "bubbles",
            "mkt_water_ocean" to "oceanswell",
            "mkt_water_airbubbles" to "airbubbles",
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
            "mkt_animals_cat" to "catwindow",
            "mkt_animals_dog" to "dognap",
            "mkt_animals_pet" to "sleepingpet",
            "mkt_animals_aquarium" to "aquarium",
            "mkt_light_sunshine" to "sunshine",
            "mkt_light_fireflies" to "fireflies",
            "mkt_light_godrays" to "softgodrays",
            "mkt_light_lantern" to "paperlantern",
            "mkt_material_soap" to "soapfilm",
            "mkt_material_prism" to "prismaticshadows",
            "mkt_material_ink" to "inkbloom",
            "mkt_material_marbles" to "glassmarbles",
            "mkt_interior_bookshelf" to "bookshelfglow",
            "mkt_interior_lamp" to "floorlamppool",
            "mkt_interior_dust" to "windowdustmotes",
            "mkt_interior_shadows" to "softshadows",
            "mkt_fire_multi" to "multiflames",
            "mkt_fire_lava" to "lavasun",
            "mkt_fire_embers" to "fireembers",
            "mkt_fire_hearth" to "hearthglow",
            "mkt_zen_kaleido" to "kaleidopetal",
            "mkt_zen_mandala" to "spiralmandala",
            "mkt_zen_enso" to "zenenso",
            "mkt_zen_halos" to "driftinghalos",
            "mkt_dream_aurora" to "aurorawash",
            "mkt_dream_orbs" to "lucidorbs",
            "mkt_dream_veil" to "dreamveil",
            "mkt_dream_sleep" to "sleepparallax",
            "mkt_auto_velo" to "velogoldenhour",
            "mkt_auto_avion" to "avionsunriseband",
            "mkt_auto_moto" to "motodawnride",
            "mkt_auto_train" to "traincountryside",
            "mkt_physarum_corals" to "reactioncorals",
            "mkt_physarum_bloom" to "physarumbloom",
            "mkt_physarum_spots" to "reactionspots",
            "mkt_physarum_veins" to "physarumveins",
        )

        private val FRACTAL_STILLS = listOf(
            "mkt_fractal_mandelbrot" to FractalType.Mandelbrot,
            "mkt_fractal_julia" to FractalType.Julia,
            "mkt_fractal_burningship" to FractalType.BurningShip,
            "mkt_fractal_tricorn" to FractalType.Tricorn,
        )
    }
}
