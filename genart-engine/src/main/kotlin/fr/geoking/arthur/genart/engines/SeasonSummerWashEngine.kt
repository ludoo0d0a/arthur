package fr.geoking.arthur.genart.engines

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import fr.geoking.arthur.genart.GenartQuality
import fr.geoking.arthur.genart.TonalPalette
import fr.geoking.arthur.genart.loopedFbm
import fr.geoking.arthur.genart.phase01
import fr.geoking.arthur.genart.positiveRadius
import fr.geoking.arthur.genart.qualityCount
import fr.geoking.arthur.genart.seededRange
import fr.geoking.arthur.genart.seededUnit
import kotlin.math.PI
import kotlin.math.sin

private data class SummerMote(
    val x: Float,
    val y: Float,
    val radius: Float,
    val drift: Float,
    val phase: Float,
    val seed: Int,
)

/** Soft summer wash — warm sky, golden sun bloom, sparse heat motes. */
@Composable
internal fun SeasonSummerWashEngine(
    isActive: Boolean,
    paletteColors: List<Color>,
    quality: GenartQuality,
    brightness: Float,
    speed: Float,
    modifier: Modifier = Modifier,
) {
    val moteCount = qualityCount(quality, low = 6, medium = 10, high = 14)
    val motes = remember(moteCount) {
        List(moteCount) { i ->
            SummerMote(
                x = seededUnit(i * 31 + 3),
                y = seededUnit(i * 37 + 7),
                radius = seededRange(i * 41 + 11, 0.003f, 0.010f),
                drift = seededRange(i * 53 + 13, 0.02f, 0.055f),
                phase = seededRange(i * 71 + 23, 0f, 2f * PI.toFloat()),
                seed = i * 97 + 5,
            )
        }
    }
    val transition = rememberInfiniteTransition(label = "seasonsummerwash")
    val t by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween((72000 / speed.coerceAtLeast(0.2f)).toInt(), easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "seasonsummerwash_t",
    )
    val dim = if (isActive) 1f else 0.55f

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val minDim = minOf(w, h)
        val time = phase01(t)
        val wash = loopedFbm(time, radius = 1.35f, octaves = 3, seedOffset = 11)
        val drift = loopedFbm(time, radius = 1.15f, octaves = 2, seedOffset = 29)

        val skyTop = TonalPalette.brightness(Color(0xFF8EC8F0), brightness * dim)
        val skyMid = TonalPalette.brightness(Color(0xFF5BAEE6), brightness * dim)
        val horizon = TonalPalette.brightness(
            TonalPalette.mix(Color(0xFFF2C878), TonalPalette.pick(paletteColors, 0), 0.22f),
            brightness * dim * (0.94f + 0.06f * wash),
        )
        drawRect(
            brush = Brush.verticalGradient(
                0f to skyTop,
                0.55f to skyMid,
                1f to horizon,
            ),
        )

        // Soft sun bloom (kept large and feathered — no hard disc).
        val sunX = w * (0.72f + 0.06f * (drift - 0.5f))
        val sunY = h * (0.22f + 0.04f * (wash - 0.5f))
        val sunR = (minDim * (0.55f + 0.06f * wash)).positiveRadius()
        val sunCore = TonalPalette.brightness(
            TonalPalette.mix(Color(0xFFFFF8E1), TonalPalette.pick(paletteColors, 1), 0.2f),
            brightness * dim,
        )
        val sunHalo = TonalPalette.brightness(Color(0xFFFFE082), brightness * dim)
        drawCircle(
            brush = Brush.radialGradient(
                0f to TonalPalette.withAlpha(sunCore, 0.72f * dim),
                0.35f to TonalPalette.withAlpha(sunHalo, 0.32f * dim),
                0.7f to TonalPalette.withAlpha(Color(0xFFFFCC80), 0.10f * dim),
                1f to Color.Transparent,
                center = Offset(sunX, sunY),
                radius = sunR,
            ),
            radius = sunR,
            center = Offset(sunX, sunY),
        )

        // Warm ground heat wash.
        val heatR = (minDim * 0.62f).positiveRadius()
        drawCircle(
            brush = Brush.radialGradient(
                0f to TonalPalette.withAlpha(Color(0xFFF4B860), 0.22f * dim),
                0.55f to TonalPalette.withAlpha(Color(0xFFE8A040), 0.08f * dim),
                1f to Color.Transparent,
                center = Offset(w * 0.45f, h * 0.92f),
                radius = heatR,
            ),
            radius = heatR,
            center = Offset(w * 0.45f, h * 0.92f),
        )

        // Sparse floating heat / pollen motes.
        motes.forEach { mote ->
            val n = loopedFbm(time, radius = 1.15f, octaves = 2, seedOffset = mote.seed)
            val angle = time * 2f * PI.toFloat() + mote.phase
            val x = (mote.x + mote.drift * sin(angle) + (n - 0.5f) * 0.03f + 1f) % 1f * w
            val y = ((mote.y + 0.06f * time + 0.02f * sin(angle * 0.8f) + 1f) % 1f) * h
            val r = (minDim * mote.radius * (0.8f + 0.35f * n)).positiveRadius(0.6f)
            val moteColor = TonalPalette.mix(Color(0xFFFFF3C4), TonalPalette.pick(paletteColors, mote.seed), 0.2f)
            val alpha = (0.18f + 0.32f * n) * dim
            drawCircle(
                brush = Brush.radialGradient(
                    0f to TonalPalette.withAlpha(TonalPalette.brightness(moteColor, brightness * dim), alpha),
                    1f to Color.Transparent,
                    center = Offset(x, y),
                    radius = r * 2.4f,
                ),
                radius = r * 2.4f,
                center = Offset(x, y),
            )
        }
    }
}
