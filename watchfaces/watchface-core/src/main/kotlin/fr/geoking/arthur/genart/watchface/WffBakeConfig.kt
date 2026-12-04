package fr.geoking.arthur.genart.watchface

/**
 * Bake budget for Watch Face Format assets (animated WebP + ambient still).
 *
 * Sized for Wear memory limits (ambient ≤10 MB, interactive ≤100 MB) and battery:
 * prefer ≤15 fps; we target 8 fps over a 12 s loop.
 */
object WffBakeConfig {
    const val SIZE_PX: Int = 360
    const val FPS: Int = 8
    const val LOOP_MS: Long = 12_000L
    const val FRAME_DURATION_MS: Int = 1_000 / FPS
    val FRAME_COUNT: Int get() = ((LOOP_MS * FPS) / 1_000L).toInt()

    /** Default/preview assets (palette 0); also copied as legacy names for pickers. */
    const val INTERACTIVE_WEBP: String = "genart_interactive.webp"
    const val AMBIENT_PNG: String = "genart_ambient.png"
    const val THUMB_PNG: String = "genart_thumb.png"

    fun interactiveWebpFile(paletteIndex: Int): String =
        "${WatchFaceCustomization.interactiveWebp(paletteIndex)}.webp"

    fun ambientPngFile(paletteIndex: Int): String =
        "${WatchFaceCustomization.ambientPng(paletteIndex)}.png"

    fun thumbPngFile(paletteIndex: Int): String =
        "${WatchFaceCustomization.thumbPng(paletteIndex)}.png"
}
