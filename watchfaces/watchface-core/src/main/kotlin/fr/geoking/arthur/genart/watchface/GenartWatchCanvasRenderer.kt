package fr.geoking.arthur.genart.watchface

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Rect
import android.view.SurfaceHolder
import androidx.wear.watchface.DrawMode
import androidx.wear.watchface.Renderer
import androidx.wear.watchface.WatchState
import androidx.wear.watchface.style.CurrentUserStyleRepository
import fr.geoking.arthur.genart.AnimationPalettes
import fr.geoking.arthur.genart.GenartStillRenderer
import java.time.ZonedDateTime
import kotlin.math.min

/**
 * Battery-first genart watch renderer:
 * - Interactive: continuous animation via [WatchFaceAnimation] + [GenartStillRenderer.drawFrame]
 * - Ambient: frozen muted still + digital time, no animation
 * - Time color/font follow the face palette via [WatchFaceTimeStyle]
 */
class GenartWatchCanvasRenderer(
    surfaceHolder: SurfaceHolder,
    watchState: WatchState,
    currentUserStyleRepository: CurrentUserStyleRepository,
    private val config: GenartWatchFaceConfig,
    canvasType: Int,
) : Renderer.CanvasRenderer2<GenartWatchCanvasRenderer.Assets>(
    surfaceHolder,
    currentUserStyleRepository,
    watchState,
    canvasType,
    config.interactiveFramePeriodMs.coerceIn(16L, 1000L),
    clearWithBackgroundTintBeforeRenderingHighlightLayer = false,
) {
    class Assets : SharedAssets {
        override fun onDestroy() = Unit
    }

    private val palette = AnimationPalettes.fromGeneration(config.generation)

    private var bakeBitmap: Bitmap? = null
    private var bakeCanvas: Canvas? = null
    private var bakeSize: Int = 0
    private var ambientBitmap: Bitmap? = null
    private var ambientReady: Boolean = false

    override suspend fun createSharedAssets(): Assets = Assets()

    override fun render(
        canvas: Canvas,
        bounds: Rect,
        zonedDateTime: ZonedDateTime,
        sharedAssets: Assets,
    ) {
        val ambient = renderParameters.drawMode == DrawMode.AMBIENT
        if (ambient) {
            renderAmbient(canvas, bounds, zonedDateTime)
        } else {
            renderInteractive(canvas, bounds, zonedDateTime)
        }
    }

    override fun renderHighlightLayer(
        canvas: Canvas,
        bounds: Rect,
        zonedDateTime: ZonedDateTime,
        sharedAssets: Assets,
    ) {
        // No editor highlight layers in v1.
    }

    private fun renderInteractive(
        canvas: Canvas,
        bounds: Rect,
        zonedDateTime: ZonedDateTime,
    ) {
        ambientReady = false
        val size = ensureBake(bounds)
        val bmp = bakeBitmap ?: return
        val c = bakeCanvas ?: return

        val anim = WatchFaceAnimation.frameAt()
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

        val dst = fitSquare(bounds)
        canvas.drawColor(Color.BLACK)
        canvas.drawBitmap(bmp, null, dst, null)
        WatchFaceTimeStyle.draw(
            canvas = canvas,
            palette = palette,
            zonedDateTime = zonedDateTime,
            centerX = bounds.exactCenterX(),
            centerY = bounds.exactCenterY(),
            textSizePx = bounds.width() * 0.22f,
            ambient = false,
        )
    }

    private fun renderAmbient(
        canvas: Canvas,
        bounds: Rect,
        zonedDateTime: ZonedDateTime,
    ) {
        val size = ensureBake(bounds)
        if (!ambientReady || ambientBitmap == null) {
            val src = bakeBitmap ?: return
            val c = bakeCanvas ?: return
            c.drawColor(Color.BLACK)
            GenartStillRenderer.draw(
                canvas = c,
                engineId = config.engineId,
                size = size,
                generation = config.generation,
                palette = palette,
            )
            c.drawColor(Color.argb(160, 0, 0, 0))
            val ambient = ambientBitmap
                ?: Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888).also {
                    ambientBitmap = it
                }
            Canvas(ambient).drawBitmap(src, 0f, 0f, null)
            ambientReady = true
        }

        canvas.drawColor(Color.BLACK)
        ambientBitmap?.let { bmp ->
            canvas.drawBitmap(bmp, null, fitSquare(bounds), null)
        }
        WatchFaceTimeStyle.draw(
            canvas = canvas,
            palette = palette,
            zonedDateTime = zonedDateTime,
            centerX = bounds.exactCenterX(),
            centerY = bounds.exactCenterY(),
            textSizePx = bounds.width() * 0.22f,
            ambient = true,
        )
    }

    private fun ensureBake(bounds: Rect): Int {
        val side = min(config.bakeSizePx, min(bounds.width(), bounds.height()).coerceAtLeast(64))
        if (bakeBitmap == null || bakeSize != side) {
            bakeBitmap?.recycle()
            ambientBitmap?.recycle()
            ambientBitmap = null
            ambientReady = false
            bakeSize = side
            bakeBitmap = Bitmap.createBitmap(side, side, Bitmap.Config.ARGB_8888)
            bakeCanvas = Canvas(bakeBitmap!!)
        }
        return side
    }

    private fun fitSquare(bounds: Rect): Rect {
        val side = min(bounds.width(), bounds.height())
        val left = bounds.centerX() - side / 2
        val top = bounds.centerY() - side / 2
        return Rect(left, top, left + side, top + side)
    }

    override fun onDestroy() {
        bakeBitmap?.recycle()
        bakeBitmap = null
        bakeCanvas = null
        ambientBitmap?.recycle()
        ambientBitmap = null
        super.onDestroy()
    }
}
