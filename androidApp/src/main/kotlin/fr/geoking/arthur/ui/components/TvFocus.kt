package fr.geoking.arthur.ui.components

import android.content.res.Configuration
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Shared Android TV / D-pad focus treatment (10-foot UI).
 *
 * Focused = dual high-contrast outline (dark underlay + teal ring) + slight scale,
 * readable from a couch over light or dark artwork.
 * Selected (not focused) on TV = **no outline** — only one ring may be visible
 * (the focused element). Callers show selection via fill and/or check mark.
 * Phone / Auto callers pass [focused]=false unless they want the same chrome;
 * non-TV may still draw a thin selected accent for touch UIs.
 *
 * Tuned for real 1080p TV density (960×540 dp @ xhdpi): scale stays modest so
 * full-width rows and grid tiles keep their labels and are not clipped by parents.
 */
object TvFocusStyle {
    val FocusBorderWidth: Dp = 4.dp
    /** Drawn under the teal ring so focus stays visible on bright artwork. */
    val FocusUnderlayWidth: Dp = 7.dp
    /** Phone/Auto only — TV never outlines selection (looks like a second focus ring). */
    val SelectedBorderWidth: Dp = 2.dp
    /** Keep ≤1.06 so fillMaxWidth cards / edge tiles are not clipped. */
    val FocusScale: Float = 1.05f
    /**
     * Padding around focusable tiles so scale + ring stay inside Lazy grids
     * and overscan-safe gutters (≈5% of 960 dp ≈ 48 dp screen chrome elsewhere).
     */
    val ClipSafePadding: Dp = 20.dp
    val DefaultShape: Shape = RoundedCornerShape(8.dp)
    /** Teal brand ring — high contrast on dark UI and most artwork. */
    val FocusBorderColor: Color = Color(0xFF5EEAD4)
    val FocusUnderlayColor: Color = Color.Black.copy(alpha = 0.9f)

    /**
     * TV policy: selection must never draw a focus-like outline.
     * True only when a ring should be painted for [focused]/[selected] on the
     * current UI mode (tests assert this).
     */
    fun drawsSelectionOutline(isTelevision: Boolean): Boolean = !isTelevision
}

/**
 * Focus tracking for TV chrome.
 *
 * Combines [onFocusChanged] (FocusRequester / D-pad) with InteractionSource
 * focus (Material clickables). Either signal is enough — no screenshot overrides.
 */
@Stable
class TvFocusState internal constructor(
    val interactionSource: MutableInteractionSource,
) {
    internal var nodeFocused by mutableStateOf(false)
}

@Composable
fun rememberTvFocusState(): TvFocusState {
    val interactionSource = remember { MutableInteractionSource() }
    return remember(interactionSource) { TvFocusState(interactionSource) }
}

/** True when the node or its InteractionSource reports focus. */
@Composable
fun TvFocusState.isFocused(): Boolean {
    val interactionFocused by interactionSource.collectIsFocusedAsState()
    return nodeFocused || interactionFocused
}

/** Observe Compose focus onto [state] (place on the focusable modifier chain). */
fun Modifier.observeTvFocus(state: TvFocusState): Modifier =
    onFocusChanged { state.nodeFocused = it.isFocused }

@Composable
fun isTelevisionUi(): Boolean {
    val configuration = LocalConfiguration.current
    return configuration.uiMode and Configuration.UI_MODE_TYPE_MASK ==
        Configuration.UI_MODE_TYPE_TELEVISION
}

/**
 * Applies the shared TV focus chrome when [focused].
 * On TV, [selected] never draws an outline (selection = fill / check elsewhere).
 * Safe to call on phone: with both flags false this is a no-op visually.
 *
 * Rings are drawn with [drawWithContent] so Roborazzi rasterizes them reliably.
 */
@Composable
fun Modifier.tvFocusHighlight(
    focused: Boolean,
    selected: Boolean = false,
    shape: Shape = TvFocusStyle.DefaultShape,
    selectedColor: Color = MaterialTheme.colorScheme.secondary,
    enableScale: Boolean = true,
): Modifier {
    val targetScale = if (focused && enableScale) TvFocusStyle.FocusScale else 1f
    val scale by animateFloatAsState(targetScale, label = "tv_focus_scale")
    val corner = shapeCornerRadiusDp(shape)
    val density = LocalDensity.current
    val television = isTelevisionUi()
    var result = this.then(if (scale != 1f) Modifier.scale(scale) else Modifier)
    when {
        focused -> {
            val underlayPx = with(density) { TvFocusStyle.FocusUnderlayWidth.toPx() }
            val ringPx = with(density) { TvFocusStyle.FocusBorderWidth.toPx() }
            val cornerPx = with(density) { corner.toPx() }
            result = result.drawWithContent {
                drawContent()
                val inset = underlayPx / 2f
                val cr = CornerRadius(cornerPx, cornerPx)
                drawRoundRect(
                    color = TvFocusStyle.FocusUnderlayColor,
                    topLeft = Offset(inset, inset),
                    size = Size(size.width - underlayPx, size.height - underlayPx),
                    cornerRadius = cr,
                    style = Stroke(width = underlayPx),
                )
                val inset2 = ringPx / 2f
                drawRoundRect(
                    color = TvFocusStyle.FocusBorderColor,
                    topLeft = Offset(inset2, inset2),
                    size = Size(size.width - ringPx, size.height - ringPx),
                    cornerRadius = cr,
                    style = Stroke(width = ringPx),
                )
            }
        }
        selected && TvFocusStyle.drawsSelectionOutline(isTelevision = television) -> {
            // Phone/Auto only: thin selected accent. TV: never — looks like a second focus ring.
            val strokePx = with(density) { TvFocusStyle.SelectedBorderWidth.toPx() }
            val cornerPx = with(density) { corner.toPx() }
            result = result.drawWithContent {
                drawContent()
                val inset = strokePx / 2f
                drawRoundRect(
                    color = selectedColor,
                    topLeft = Offset(inset, inset),
                    size = Size(size.width - strokePx, size.height - strokePx),
                    cornerRadius = CornerRadius(cornerPx, cornerPx),
                    style = Stroke(width = strokePx),
                )
            }
        }
    }
    return result
}

/** Compact dual ring for circular icon buttons over ambient artwork. */
@Composable
fun Modifier.tvIconFocusBorder(focused: Boolean): Modifier {
    if (!focused) return this
    val density = LocalDensity.current
    val underlayPx = with(density) { TvFocusStyle.FocusUnderlayWidth.toPx() }
    val ringPx = with(density) { TvFocusStyle.FocusBorderWidth.toPx() }
    return drawWithContent {
        drawContent()
        val radius = size.minDimension / 2f
        val center = Offset(size.width / 2f, size.height / 2f)
        drawCircle(
            color = TvFocusStyle.FocusUnderlayColor,
            radius = radius - underlayPx / 2f,
            center = center,
            style = Stroke(width = underlayPx),
        )
        drawCircle(
            color = TvFocusStyle.FocusBorderColor,
            radius = radius - ringPx / 2f,
            center = center,
            style = Stroke(width = ringPx),
        )
    }
}

private fun shapeCornerRadiusDp(shape: Shape): Dp = when (shape) {
    is RoundedCornerShape -> 8.dp
    CircleShape -> 999.dp
    else -> 8.dp
}

/** Soft fill for focused list rows / chips on dark surfaces (settings, menus). */
@Composable
fun tvFocusedContainerColor(focused: Boolean): Color {
    val scheme = MaterialTheme.colorScheme
    return if (focused) scheme.primaryContainer else Color.Transparent
}

@Composable
fun tvFocusedContentColor(focused: Boolean): Color {
    val scheme = MaterialTheme.colorScheme
    return if (focused) scheme.onPrimaryContainer else scheme.onSurface
}
