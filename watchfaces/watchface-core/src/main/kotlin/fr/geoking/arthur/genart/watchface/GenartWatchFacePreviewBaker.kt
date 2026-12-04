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
 * Offline bake of a genart watch face for screenshots and WFF asset pipelines.
 *
 * Screenshot mode matches the former Canvas renderer (circular crop + clock overlay).
 * WFF art frames omit the clock (drawn by `DigitalClock` in watchface.xml) and skip
 * circular crop (Wear rounds the dial).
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
        drawClock: Boolean = true,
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
                drawInteractive(
                    canvas = canvas,
                    config = config,
                    size = size,
                    zonedDateTime = zonedDateTime,
                    palette = palette,
                    animationProgress01 = animationProgress01,
                    drawClock = drawClock,
                )
            Mode.Ambient ->
                drawAmbient(
                    canvas = canvas,
                    config = config,
                    size = size,
                    zonedDateTime = zonedDateTime,
                    palette = palette,
                    drawClock = drawClock,
                )
        }

        if (circularCrop) {
            canvas.restore()
        }
        return out
    }

    /**
     * Single interactive genart frame for WFF WebP baking (square, no clock).
     *
     * [progress01] in `[0, 1)` is one **full closed** animation cycle (phase 0→2π).
     * [WffBakeConfig.LOOP_MS] is only the on-wrist wall-clock duration of that cycle —
     * do not scale progress onto a longer [WatchFaceAnimation.LOOP_MS] or the WebP
     * seam jumps (half-cycle cut).
     */
    fun bakeWffInteractiveFrame(
        config: GenartWatchFaceConfig,
        progress01: Float,
        sizePx: Int = WffBakeConfig.SIZE_PX,
    ): Bitmap {
        return bake(
            config = config,
            sizePx = sizePx,
            mode = Mode.Interactive,
            circularCrop = false,
            animationProgress01 = progress01,
            drawClock = false,
        )
    }

    /** Muted ambient still for WFF AOD (square, no clock). */
    fun bakeWffAmbient(
        config: GenartWatchFaceConfig,
        sizePx: Int = WffBakeConfig.SIZE_PX,
    ): Bitmap =
        bake(
            config = config,
            sizePx = sizePx,
            mode = Mode.Ambient,
            circularCrop = false,
            drawClock = false,
        )

    private fun drawInteractive(
        canvas: Canvas,
        config: GenartWatchFaceConfig,
        size: Int,
        zonedDateTime: ZonedDateTime,
        palette: AnimationPalette,
        animationProgress01: Float,
        drawClock: Boolean,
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
        if (drawClock) {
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
    }

    private fun drawAmbient(
        canvas: Canvas,
        config: GenartWatchFaceConfig,
        size: Int,
        zonedDateTime: ZonedDateTime,
        palette: AnimationPalette,
        drawClock: Boolean,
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
        if (drawClock) {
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
    }

    /** Fixed clock for reproducible screenshots (10:08). */
    val DEFAULT_TIME: ZonedDateTime =
        ZonedDateTime.parse("2026-06-15T10:08:00+02:00[Europe/Paris]")
}
