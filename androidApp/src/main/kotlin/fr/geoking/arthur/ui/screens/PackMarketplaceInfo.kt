package fr.geoking.arthur.ui.screens

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import fr.geoking.arthur.R
import fr.geoking.arthur.shared.marketplace.GenartPackTopics
import fr.geoking.arthur.shared.marketplace.MarketplaceCatalog
import fr.geoking.arthur.shared.marketplace.SellablePack
import fr.geoking.arthur.shared.source.FractalSource
import fr.geoking.arthur.ui.components.AudioPackTopic
import fr.geoking.arthur.ui.components.GenartTopic
import fr.geoking.arthur.ui.components.PackCovers

/** How the pack page presents its visual — never pad covers as artworks. */
enum class PackPreviewKind {
    /** Real stills baked from engines/presets that belong to this pack. */
    ArtworkStills,
    /** Honest unlock visual (editor / photos / music) — not an artwork collage. */
    UnlockVisual,
}

/**
 * Store-facing pack facts derived from the real catalogue — never invents counts.
 *
 * [previewDrawables] are pre-baked stills of engines/presets in the pack, or a single
 * unlock visual when the pack has no artworks.
 */
data class PackMarketplaceInfo(
    @StringRes val titleRes: Int,
    @StringRes val blurbRes: Int,
    /** Real catalogue size when known; null when the pack has no fixed item list. */
    val itemCount: Int?,
    @StringRes val itemCountLabelRes: Int?,
    val previewKind: PackPreviewKind,
    @DrawableRes val previewDrawables: List<Int>,
    /** Engine / preset ids represented in [previewDrawables] (empty for unlock visuals). */
    val previewSourceIds: List<String> = emptyList(),
)

fun packMarketplaceInfo(pack: SellablePack): PackMarketplaceInfo = when {
    pack.id == MarketplaceCatalog.DIAMOND_ID -> PackMarketplaceInfo(
        titleRes = R.string.pack_diamond,
        blurbRes = R.string.marketplace_blurb_diamond,
        itemCount = MarketplaceCatalog.contentPacks().size,
        itemCountLabelRes = R.string.marketplace_count_packs,
        previewKind = PackPreviewKind.ArtworkStills,
        previewDrawables = listOf(
            R.drawable.mkt_nature_flower,
            R.drawable.mkt_animals_cat,
            R.drawable.mkt_weather_heathaze,
            R.drawable.mkt_fractal_mandelbrot,
        ),
        previewSourceIds = listOf(
            "genart.flower",
            "genart.catwindow",
            "genart.heathaze",
            "fractal.mandelbrot",
        ),
    )
    pack.id == MarketplaceCatalog.PERSONAL_PHOTOS_ID -> PackMarketplaceInfo(
        titleRes = R.string.pack_personal,
        blurbRes = R.string.marketplace_blurb_personal,
        itemCount = null,
        itemCountLabelRes = null,
        previewKind = PackPreviewKind.UnlockVisual,
        previewDrawables = listOf(R.drawable.pack_photo),
    )
    pack.genartTopicSuffix == GenartPackTopics.NATURE -> artworkPack(
        titleRes = R.string.genart_topic_nature,
        blurbRes = R.string.marketplace_blurb_nature,
        topic = GenartPackTopics.NATURE,
        drawables = listOf(
            R.drawable.mkt_nature_flower,
            R.drawable.mkt_nature_spring,
            R.drawable.mkt_nature_fields,
            R.drawable.mkt_nature_summer,
        ),
        sourceIds = listOf(
            "genart.flower",
            "genart.seasonspringwash",
            "genart.fields",
            "genart.seasonsummerwash",
        ),
    )
    pack.genartTopicSuffix == GenartPackTopics.WEATHER -> artworkPack(
        titleRes = R.string.genart_topic_weather,
        blurbRes = R.string.marketplace_blurb_weather,
        topic = GenartPackTopics.WEATHER,
        drawables = listOf(
            R.drawable.mkt_weather_daynight,
            R.drawable.mkt_weather_drizzle,
            R.drawable.mkt_weather_clouds,
            R.drawable.mkt_weather_heathaze,
        ),
        sourceIds = listOf(
            "genart.daynightwash",
            "genart.lightdrizzle",
            "genart.clouds",
            "genart.heathaze",
        ),
    )
    pack.genartTopicSuffix == GenartPackTopics.WATER -> artworkPack(
        titleRes = R.string.genart_topic_water,
        blurbRes = R.string.marketplace_blurb_water,
        topic = GenartPackTopics.WATER,
        drawables = listOf(
            R.drawable.mkt_water_caustics,
            R.drawable.mkt_water_ocean,
            R.drawable.mkt_water_tide,
            R.drawable.mkt_water_pool,
        ),
        sourceIds = listOf(
            "genart.caustics",
            "genart.oceanswell",
            "genart.softtideripples",
            "genart.waveinterferencepool",
        ),
    )
    pack.genartTopicSuffix == GenartPackTopics.EARTH -> artworkPack(
        titleRes = R.string.genart_topic_earth,
        blurbRes = R.string.marketplace_blurb_earth,
        topic = GenartPackTopics.EARTH,
        drawables = listOf(
            R.drawable.mkt_earth_canyonlight,
            R.drawable.mkt_earth_continents,
            R.drawable.mkt_earth_mountains,
            R.drawable.mkt_earth_dunes,
        ),
        sourceIds = listOf(
            "genart.canyonlight",
            "genart.continents",
            "genart.mountains",
            "genart.canyondunes",
        ),
    )
    pack.genartTopicSuffix == GenartPackTopics.PLANETS -> artworkPack(
        titleRes = R.string.genart_topic_planets,
        blurbRes = R.string.marketplace_blurb_planets,
        topic = GenartPackTopics.PLANETS,
        drawables = listOf(
            R.drawable.mkt_planets_plasma,
            R.drawable.mkt_planets_saturn,
            R.drawable.mkt_planets_nebula,
            R.drawable.mkt_planets_milkyway,
        ),
        sourceIds = listOf(
            "genart.plasmanova",
            "genart.saturnrings",
            "genart.nebula",
            "genart.milkyway",
        ),
    )
    pack.genartTopicSuffix == GenartPackTopics.VINTAGE -> artworkPack(
        titleRes = R.string.genart_topic_vintage,
        blurbRes = R.string.marketplace_blurb_vintage,
        topic = GenartPackTopics.VINTAGE,
        drawables = listOf(
            R.drawable.mkt_vintage_retrowave,
            R.drawable.mkt_vintage_neonhighway,
            R.drawable.mkt_vintage_usretrowave,
            R.drawable.mkt_vintage_diner,
        ),
        sourceIds = listOf(
            "genart.retrowave",
            "genart.neonhighway",
            "genart.usretrowave",
            "genart.usdinerneon",
        ),
    )
    pack.genartTopicSuffix == GenartPackTopics.ABSTRACT -> artworkPack(
        titleRes = R.string.genart_topic_abstract,
        blurbRes = R.string.marketplace_blurb_abstract,
        topic = GenartPackTopics.ABSTRACT,
        drawables = listOf(
            R.drawable.mkt_abstract_chromatic,
            R.drawable.mkt_abstract_plasma,
            R.drawable.mkt_abstract_ribbons,
            R.drawable.mkt_abstract_metaballs,
        ),
        sourceIds = listOf(
            "genart.chromaticblobs",
            "genart.cosineplasma",
            "genart.ribbons",
            "genart.softmetaballs",
        ),
    )
    pack.genartTopicSuffix == GenartPackTopics.GEOMETRY -> artworkPack(
        titleRes = R.string.genart_topic_geometry,
        blurbRes = R.string.marketplace_blurb_geometry,
        topic = GenartPackTopics.GEOMETRY,
        drawables = listOf(
            R.drawable.mkt_geometry_diamond,
            R.drawable.mkt_geometry_hex,
            R.drawable.mkt_geometry_circles,
            R.drawable.mkt_geometry_apollonian,
        ),
        sourceIds = listOf(
            "genart.diamondweave",
            "genart.hextruchetflow",
            "genart.circlepackripple",
            "genart.apollonianglow",
        ),
    )
    pack.genartTopicSuffix == GenartPackTopics.ILLUSIONS -> artworkPack(
        titleRes = R.string.genart_topic_illusions,
        blurbRes = R.string.marketplace_blurb_illusions,
        topic = GenartPackTopics.ILLUSIONS,
        drawables = listOf(
            R.drawable.mkt_illusions_penrose,
            R.drawable.mkt_illusions_kanizsa,
            R.drawable.mkt_illusions_checker,
            R.drawable.mkt_illusions_cafewall,
        ),
        sourceIds = listOf(
            "genart.penrosetriangle",
            "genart.kanizsa",
            "genart.checkershadow",
            "genart.cafewall",
        ),
    )
    pack.genartTopicSuffix == GenartPackTopics.ANIMALS -> artworkPack(
        titleRes = R.string.genart_topic_animals,
        blurbRes = R.string.marketplace_blurb_animals,
        topic = GenartPackTopics.ANIMALS,
        // Dog engines bake as shapeless silhouettes; aquarium still is near-empty —
        // three recognizable works shown larger (see PackPreviewCollage size==3).
        drawables = listOf(
            R.drawable.mkt_animals_cat,
            R.drawable.mkt_animals_panda,
            R.drawable.mkt_animals_bamboo,
        ),
        sourceIds = listOf(
            "genart.catwindow",
            "genart.pandasit",
            "genart.pandabamboo",
        ),
    )
    pack.genartTopicSuffix == GenartPackTopics.LIGHT -> artworkPack(
        titleRes = R.string.genart_topic_light,
        blurbRes = R.string.marketplace_blurb_light,
        topic = GenartPackTopics.LIGHT,
        drawables = listOf(
            R.drawable.mkt_light_sunshine,
            R.drawable.mkt_light_frosted,
            R.drawable.mkt_light_lantern,
            R.drawable.mkt_light_moonripples,
        ),
        sourceIds = listOf(
            "genart.sunshine",
            "genart.frostedwindowdawn",
            "genart.paperlantern",
            "genart.moonlightripples",
        ),
    )
    pack.genartTopicSuffix == GenartPackTopics.MATERIAL -> artworkPack(
        titleRes = R.string.genart_topic_material,
        blurbRes = R.string.marketplace_blurb_material,
        topic = GenartPackTopics.MATERIAL,
        drawables = listOf(
            R.drawable.mkt_material_sumi,
            R.drawable.mkt_material_cloth,
            R.drawable.mkt_material_glassorb,
            R.drawable.mkt_material_frost,
        ),
        sourceIds = listOf(
            "genart.sumiwash",
            "genart.billowcloth",
            "genart.glassorb",
            "genart.frostcrystals",
        ),
    )
    pack.genartTopicSuffix == GenartPackTopics.INTERIOR -> artworkPack(
        titleRes = R.string.genart_topic_interior,
        blurbRes = R.string.marketplace_blurb_interior,
        topic = GenartPackTopics.INTERIOR,
        drawables = listOf(
            R.drawable.mkt_interior_bookshelf,
            R.drawable.mkt_interior_stairwell,
            R.drawable.mkt_interior_dust,
            R.drawable.mkt_interior_shadows,
        ),
        sourceIds = listOf(
            "genart.bookshelfglow",
            "genart.volumetricstairwell",
            "genart.windowdustmotes",
            "genart.softshadows",
        ),
    )
    pack.genartTopicSuffix == GenartPackTopics.FIRE -> artworkPack(
        titleRes = R.string.genart_topic_fire,
        blurbRes = R.string.marketplace_blurb_fire,
        topic = GenartPackTopics.FIRE,
        drawables = listOf(
            R.drawable.mkt_fire_multi,
            R.drawable.mkt_fire_lava,
            R.drawable.mkt_fire_embers,
            R.drawable.mkt_fire_hearth,
        ),
        sourceIds = listOf(
            "genart.multiflames",
            "genart.lavasun",
            "genart.fireembers",
            "genart.hearthglow",
        ),
    )
    pack.genartTopicSuffix == GenartPackTopics.ZEN -> artworkPack(
        titleRes = R.string.genart_topic_zen,
        blurbRes = R.string.marketplace_blurb_zen,
        topic = GenartPackTopics.ZEN,
        drawables = listOf(
            R.drawable.mkt_zen_enso,
            R.drawable.mkt_zen_stones,
            R.drawable.mkt_zen_mandala,
            R.drawable.mkt_zen_nested,
        ),
        sourceIds = listOf(
            "genart.zenenso",
            "genart.zenstoneripples",
            "genart.spiralmandala",
            "genart.nestedpack",
        ),
    )
    pack.genartTopicSuffix == GenartPackTopics.DREAM -> artworkPack(
        titleRes = R.string.genart_topic_dream,
        blurbRes = R.string.marketplace_blurb_dream,
        topic = GenartPackTopics.DREAM,
        drawables = listOf(
            R.drawable.mkt_dream_orbs,
            R.drawable.mkt_dream_veil,
            R.drawable.mkt_dream_aurora,
            R.drawable.mkt_dream_sleep,
        ),
        sourceIds = listOf(
            "genart.lucidorbs",
            "genart.dreamveil",
            "genart.aurorawash",
            "genart.sleepparallax",
        ),
    )
    pack.genartTopicSuffix == GenartPackTopics.AUTO -> artworkPack(
        titleRes = R.string.genart_topic_auto,
        blurbRes = R.string.marketplace_blurb_auto,
        topic = GenartPackTopics.AUTO,
        drawables = listOf(
            R.drawable.mkt_auto_velo,
            R.drawable.mkt_auto_avion,
            R.drawable.mkt_auto_moto,
            R.drawable.mkt_auto_train,
        ),
        sourceIds = listOf(
            "genart.velogoldenhour",
            "genart.avionsunriseband",
            "genart.motodawnride",
            "genart.traincountryside",
        ),
    )
    pack.genartTopicSuffix == GenartPackTopics.PHYSARUM -> artworkPack(
        titleRes = R.string.genart_topic_physarum,
        blurbRes = R.string.marketplace_blurb_physarum,
        topic = GenartPackTopics.PHYSARUM,
        drawables = listOf(
            R.drawable.mkt_physarum_maze,
            R.drawable.mkt_physarum_waves,
            R.drawable.mkt_physarum_corals,
            R.drawable.mkt_physarum_mitosis,
        ),
        sourceIds = listOf(
            "genart.reactionmaze",
            "genart.reactionwaves",
            "genart.reactioncorals",
            "genart.reactionmitosis",
        ),
    )
    pack.genartTopicSuffix == GenartPackTopics.FRACTAL -> PackMarketplaceInfo(
        titleRes = R.string.genart_topic_fractal,
        blurbRes = R.string.marketplace_blurb_fractal,
        itemCount = FractalSource.defaultCatalog().size,
        itemCountLabelRes = R.string.marketplace_count_fractal_presets,
        previewKind = PackPreviewKind.ArtworkStills,
        previewDrawables = listOf(
            R.drawable.mkt_fractal_mandelbrot,
            R.drawable.mkt_fractal_julia,
            R.drawable.mkt_fractal_burningship,
            R.drawable.mkt_fractal_tricorn,
        ),
        previewSourceIds = listOf(
            "fractal.mandelbrot",
            "fractal.julia",
            "fractal.burningship",
            "fractal.tricorn",
        ),
    )
    pack.genartTopicSuffix == GenartPackTopics.CUSTOM -> PackMarketplaceInfo(
        titleRes = R.string.genart_topic_custom,
        blurbRes = R.string.marketplace_blurb_custom,
        itemCount = null,
        itemCountLabelRes = null,
        previewKind = PackPreviewKind.UnlockVisual,
        previewDrawables = listOf(R.drawable.pack_genart_custom),
    )
    pack.genartTopicSuffix != null -> {
        val topic = GenartTopic.entries.firstOrNull {
            it.testTagSuffix == pack.genartTopicSuffix
        }
        val engines = GenartPackTopics.engineIdsForTopic(pack.genartTopicSuffix!!)
        PackMarketplaceInfo(
            titleRes = topic?.labelRes ?: R.string.kind_genart,
            blurbRes = R.string.marketplace_blurb_genart_generic,
            itemCount = engines.size.takeIf { it > 0 },
            itemCountLabelRes = if (engines.isNotEmpty()) {
                R.string.marketplace_count_engines
            } else {
                null
            },
            // Fallback: no dedicated still set yet — honest single cover as unlock-style visual.
            previewKind = PackPreviewKind.UnlockVisual,
            previewDrawables = listOf(
                topic?.let { PackCovers.genart(it) } ?: R.drawable.pack_genart,
            ),
        )
    }
    pack.audioPackSuffix != null -> {
        val topic = AudioPackTopic.entries.firstOrNull {
            it.packSuffix == pack.audioPackSuffix
        }
        PackMarketplaceInfo(
            titleRes = topic?.labelRes ?: R.string.pack_sound,
            blurbRes = R.string.marketplace_blurb_audio,
            itemCount = null,
            itemCountLabelRes = null,
            previewKind = PackPreviewKind.UnlockVisual,
            previewDrawables = listOf(
                topic?.let { PackCovers.audio(it) } ?: R.drawable.pack_sound,
            ),
        )
    }
    else -> PackMarketplaceInfo(
        titleRes = R.string.marketplace_title,
        blurbRes = R.string.marketplace_blurb_genart_generic,
        itemCount = null,
        itemCountLabelRes = null,
        previewKind = PackPreviewKind.UnlockVisual,
        previewDrawables = listOf(R.drawable.pack_random),
    )
}

private fun artworkPack(
    @StringRes titleRes: Int,
    @StringRes blurbRes: Int,
    topic: String,
    @DrawableRes drawables: List<Int>,
    sourceIds: List<String>,
): PackMarketplaceInfo {
    val engines = GenartPackTopics.engineIdsForTopic(topic)
    require(sourceIds.all { it in engines || it.startsWith("fractal.") }) {
        "Preview sources must belong to pack $topic: $sourceIds"
    }
    return PackMarketplaceInfo(
        titleRes = titleRes,
        blurbRes = blurbRes,
        itemCount = engines.size,
        itemCountLabelRes = R.string.marketplace_count_engines,
        previewKind = PackPreviewKind.ArtworkStills,
        previewDrawables = drawables,
        previewSourceIds = sourceIds,
    )
}
