package fr.geoking.arthur.preview

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import fr.geoking.arthur.ui.components.LocalTvScreenshotFocusedTag
import java.io.File

/**
 * Renders Android TV screens at 1920×1080 (mdpi = 1px/dp) via Robolectric + Roborazzi.
 *
 * Uses a [ComposeContentTestRule] + clock advance so FocusRequester / still-decode
 * LaunchedEffects settle before the PNG is written.
 *
 * Focus chrome: best-effort [requestFocus], plus [LocalTvScreenshotFocusedTag] so the
 * dual-ring still paints when Roborazzi drops Compose focus after real-time sleeps.
 * D-pad unit tests assert real focus separately.
 */
internal object TvPreviewScreenshotCapture {
    val TvExportWidth = 1920.dp
    val TvExportHeight = 1080.dp

    /** Arthur dark background — Roborazzi defaults to light otherwise. */
    private val TvCaptureBackground = Color(0xFF0B1020)

    /**
     * mdpi so 1920.dp × 1080.dp exports as 1920×1080 px PNGs.
     * Qualifier order must match Android resource rules (orientation before UI mode before dpi).
     */
    const val BaseQualifiers = "w1920dp-h1080dp-land-television-mdpi"

    private val outputRoot: File
        get() {
            val configured = System.getProperty("screenshot.outputDir")
            check(!configured.isNullOrBlank()) {
                "screenshot.outputDir not set. Run :androidApp:generateTvScreenshots"
            }
            return File(configured)
        }

    private val baseQualifiers: String
        get() = System.getProperty("screenshot.baseQualifiers") ?: BaseQualifiers

    fun capture(
        rule: ComposeContentTestRule,
        fileName: String,
        localized: Boolean = true,
        /** When set, request focus + force dual-ring chrome for this testTag. */
        focusTestTag: String? = null,
        /** Extra ms for still decode / focus retries. */
        settleMs: Long = 800,
        content: @Composable () -> Unit,
    ) {
        val root = outputRoot
        check(root.mkdirs() || root.isDirectory) { "Cannot create screenshot directory: $root" }
        val allLocales = ScreenshotLocales.requested()
        val captureLocales = if (localized) allLocales else listOf("en")

        for (lang in captureLocales) {
            ScreenshotLocales.apply(baseQualifiers, lang)
            val dir = ScreenshotLocales.outputDir(root, lang)
            check(dir.mkdirs() || dir.isDirectory) { "Cannot create screenshot directory: $dir" }
            val file = File(dir, fileName)
            rule.setContent {
                CompositionLocalProvider(LocalTvScreenshotFocusedTag provides focusTestTag) {
                    Box(
                        modifier = Modifier
                            .size(TvExportWidth, TvExportHeight)
                            .background(TvCaptureBackground),
                    ) {
                        content()
                    }
                }
            }
            rule.waitForIdle()
            rule.mainClock.advanceTimeBy(settleMs)
            rule.waitForIdle()
            // Still decode / focus use real threads — virtual clock alone is not enough.
            Thread.sleep(settleMs.coerceAtMost(1_500))
            rule.waitForIdle()
            if (focusTestTag != null) {
                runCatching {
                    rule.onNodeWithTag(focusTestTag, useUnmergedTree = true).requestFocus()
                    rule.waitForIdle()
                    Thread.sleep(100)
                    rule.waitForIdle()
                }
                rule.mainClock.advanceTimeBy(120)
                rule.waitForIdle()
            }
            rule.onRoot().captureRoboImage(filePath = file.absolutePath)
        }

        if (!localized) {
            ScreenshotLocales.mirrorEnglishToOtherLocales(root, fileName, allLocales)
        }
    }
}
