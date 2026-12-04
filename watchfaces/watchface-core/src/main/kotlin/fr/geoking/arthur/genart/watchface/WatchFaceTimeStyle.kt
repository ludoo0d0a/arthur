package fr.geoking.arthur.genart.watchface

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import androidx.core.graphics.ColorUtils
import fr.geoking.arthur.genart.AnimationPalette
import java.time.ZonedDateTime

/**
 * Clock typography/color derived from the face [AnimationPalette] so time matches the genart theme.
 */
object WatchFaceTimeStyle {

    fun draw(
        canvas: Canvas,
        palette: AnimationPalette,
        zonedDateTime: ZonedDateTime,
        centerX: Float,
        centerY: Float,
        textSizePx: Float,
        ambient: Boolean,
    ) {
        val style = resolve(palette, ambient, textSizePx)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = style.color
            textAlign = Paint.Align.CENTER
            textSize = textSizePx
            typeface = style.typeface
            this.style = style.paintStyle
            if (style.paintStyle == Paint.Style.STROKE) {
                strokeWidth = style.strokeWidthPx
            }
        }
        val text = "%02d:%02d".format(zonedDateTime.hour, zonedDateTime.minute)
        val y = centerY - (paint.descent() + paint.ascent()) / 2f
        style.shadowColor?.let { shadow ->
            val shadowPaint = Paint(paint).apply {
                color = shadow
                this.style = Paint.Style.FILL
            }
            canvas.drawText(text, centerX + textSizePx * 0.03f, y + textSizePx * 0.03f, shadowPaint)
        }
        canvas.drawText(text, centerX, y, paint)
    }

    internal data class Resolved(
        val color: Int,
        val typeface: Typeface,
        val paintStyle: Paint.Style,
        val strokeWidthPx: Float,
        val shadowColor: Int?,
    )

    /** ARGB hex (`#aarrggbb`) for WFF `Font color=` (interactive clock). */
    fun interactiveClockColorHex(palette: AnimationPalette): String {
        val color = resolve(palette, ambient = false, textSizePx = 64f).color
        return "#%08x".format(color)
    }

    /** ARGB hex for WFF ambient clock. */
    fun ambientClockColorHex(palette: AnimationPalette): String {
        val color = resolve(palette, ambient = true, textSizePx = 64f).color
        return "#%08x".format(color)
    }

    internal fun resolve(
        palette: AnimationPalette,
        ambient: Boolean,
        textSizePx: Float,
    ): Resolved {
        val light = lightest(palette)
        val mid = midLight(palette)
        val dark = darkest(palette)
        val typeface = typefaceFor(palette)
        return if (ambient) {
            Resolved(
                color = ensureReadableOnDark(mid),
                typeface = Typeface.create(typeface, Typeface.NORMAL),
                paintStyle = Paint.Style.STROKE,
                strokeWidthPx = (textSizePx * 0.045f).coerceIn(1.2f, 4f),
                shadowColor = null,
            )
        } else {
            Resolved(
                color = ensureReadableOnDark(light),
                typeface = Typeface.create(typeface, Typeface.BOLD),
                paintStyle = Paint.Style.FILL,
                strokeWidthPx = 0f,
                shadowColor = ColorUtils.setAlphaComponent(dark, 150),
            )
        }
    }

    private fun typefaceFor(palette: AnimationPalette): Typeface {
        val n = palette.name.lowercase()
        return when {
            WARM.any { it in n } -> Typeface.create("serif", Typeface.NORMAL)
            COOL.any { it in n } -> Typeface.create("sans-serif-light", Typeface.NORMAL)
            SOFT.any { it in n } -> Typeface.create("sans-serif-medium", Typeface.NORMAL)
            else -> Typeface.create("sans-serif", Typeface.NORMAL)
        }
    }

    private fun lightest(palette: AnimationPalette): Int =
        palette.colors.maxByOrNull { luminance(it) } ?: Color.WHITE

    private fun darkest(palette: AnimationPalette): Int =
        palette.colors.minByOrNull { luminance(it) } ?: Color.BLACK

    private fun midLight(palette: AnimationPalette): Int {
        if (palette.colors.isEmpty()) return Color.LTGRAY
        val sorted = palette.colors.sortedBy { luminance(it) }
        return sorted[(sorted.size * 2) / 3]
    }

    private fun luminance(argb: Int): Float {
        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(argb, hsl)
        return hsl[2]
    }

    /** Push pastel theme colors up so HH:mm stays legible on dark genart. */
    private fun ensureReadableOnDark(argb: Int): Int {
        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(argb, hsl)
        if (hsl[2] < 0.62f) {
            hsl[2] = 0.78f
            hsl[1] = (hsl[1] * 0.85f).coerceIn(0.25f, 0.9f)
        }
        return ColorUtils.HSLToColor(hsl)
    }

    private val WARM = listOf("amber", "golden", "copper", "ember", "dusk", "rose", "forest", "lava")
    private val COOL = listOf("ocean", "ice", "teal", "mist", "slate", "indigo", "blue", "deep")
    private val SOFT = listOf("violet", "soft", "micro")
}
