package fr.geoking.arthur.genart.watchface

import fr.geoking.arthur.genart.WatchFaceCapability

/**
 * Bake budgets for shader-wave (#258–#283) Wear/WFF assets.
 *
 * Product faces still use [WffBakeConfig] (longer loops). Wave catalog measurement and
 * light-animation faces use the short sequence below so APK/asset size stays sensible.
 *
 * WFF cannot run AGSL — these are offline still / WebP bakes only.
 */
object ShaderWaveWatchBakeConfig {
    const val SIZE_PX: Int = WffBakeConfig.SIZE_PX

    /** Short loop for [WatchFaceCapability.StillPlusLightAnimation] (and catalog samples). */
    const val SHORT_FRAME_COUNT: Int = 10

    /** Slow cycle: 10 frames @ 2 fps ≈ 5 s loop. */
    const val SHORT_FPS: Int = 2

    const val SHORT_FRAME_DURATION_MS: Int = 1_000 / SHORT_FPS

    /** [AnimationPalettes] index for Night Ambient (OLED AOD). */
    const val NIGHT_AMBIENT_GENERATION: Long = 21L

    /** Relative luminance above this (0–255 scale) counts as a lit pixel. */
    const val LIT_LUMA_THRESHOLD: Int = 16

    /** Extra black overlay alpha for AOD stills (0–255). */
    const val AMBIENT_DIM_ALPHA: Int = 200

    fun frameCountFor(capability: WatchFaceCapability): Int =
        when (capability) {
            WatchFaceCapability.StillOnly,
            WatchFaceCapability.NotSuitable,
            -> 0
            WatchFaceCapability.StillPlusLightAnimation,
            WatchFaceCapability.FrameSequence,
            -> SHORT_FRAME_COUNT
        }
}
