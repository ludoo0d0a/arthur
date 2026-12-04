package fr.geoking.arthur.genart.watchface

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import fr.geoking.arthur.genart.AnimationPalette
import fr.geoking.arthur.genart.AnimationPalettes
import fr.geoking.arthur.genart.GenartStillRenderer
import java.time.ZonedDateTime

/**
 * Offline bake of a genart watch face (interactive + ambient) for screenshots / visual checks.
 * Matches [GenartWatchCanvasRenderer] drawing rules without a Wear [WatchFaceService].
 */
object GenartWatchFacePreviewBaker {

    enum class Mode { Interactive, Ambient }

    fun bake(
        config: GenartWatchFaceConfig,
        sizePx: Int,
        mode: Mode,
        zonedDateTime: ZonedDateTime = DEFAULT_TIME,
        circularCrop: Boolean = true,
        /** 0..1 along the animation loop (interactive only). */
        animationProgress01: Float = 0.15f,
    ): Bitmap {
        val size = sizePx.coerceAtLeast(64)
        val out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        canvas.drawColor(Color.BLACK)
        val palette = AnimationPalettes.fromGeneration(config.generation)

        if (circularCrop) {
            val path = Path().apply {
                addOval(RectF(0f, 0f, size.toFloat(), size.toFloat()), Path.Direction.CW)
            }
            canvas.save()
            canvas.clipPath(path)
        }

        when (mode) {
            Mode.Interactive ->
                drawInteractive(canvas, config, size, zonedDateTime, palette, animationProgress01)
            Mode.Ambient -> drawAmbient(canvas, config, size, zonedDateTime, palette)
        }

        if (circularCrop) {
            canvas.restore()
        }
        return out
    }

    private fun drawInteractive(
        canvas: Canvas,
        config: GenartWatchFaceConfig,
        size: Int,
        zonedDateTime: ZonedDateTime,
        palette: AnimationPalette,
        animationProgress01: Float,
    ) {
        val anim = WatchFaceAnimation.frameAtProgress(animationProgress01)
        val bake = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        try {
            val c = Canvas(bake)
            c.drawColor(Color.BLACK)
            GenartStillRenderer.drawFrame(
                canvas = c,
                engineId = config.engineId,
                size = size,
                generation = config.generation,
                phase = anim.phase,
                rotationDeg = anim.rotationDeg,
                pulse = anim.pulse,
                palette = palette,
            )
            canvas.drawBitmap(bake, null, Rect(0, 0, size, size), null)
        } finally {
            bake.recycle()
        }
        WatchFaceTimeStyle.draw(
            canvas = canvas,
            palette = palette,
            zonedDateTime = zonedDateTime,
            centerX = size * 0.5f,
            centerY = size * 0.5f,
            textSizePx = size * 0.22f,
            ambient = false,
        )
    }

    private fun drawAmbient(
        canvas: Canvas,
        config: GenartWatchFaceConfig,
        size: Int,
        zonedDateTime: ZonedDateTime,
        palette: AnimationPalette,
    ) {
        val bake = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        try {
            val c = Canvas(bake)
            c.drawColor(Color.BLACK)
            GenartStillRenderer.draw(
                canvas = c,
                engineId = config.engineId,
                size = size,
                generation = config.generation,
                palette = palette,
            )
            c.drawColor(Color.argb(160, 0, 0, 0))
            canvas.drawBitmap(bake, null, Rect(0, 0, size, size), null)
        } finally {
            bake.recycle()
        }
        WatchFaceTimeStyle.draw(
            canvas = canvas,
            palette = palette,
            zonedDateTime = zonedDateTime,
            centerX = size * 0.5f,
            centerY = size * 0.5f,
            textSizePx = size * 0.22f,
            ambient = true,
        )
    }

    /** Fixed clock for reproducible screenshots (10:08). */
    val DEFAULT_TIME: ZonedDateTime =
        ZonedDateTime.parse("2026-06-15T10:08:00+02:00[Europe/Paris]")
}
