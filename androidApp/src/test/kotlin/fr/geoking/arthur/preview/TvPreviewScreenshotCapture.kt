package fr.geoking.arthur.preview

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import java.io.File

/**
 * Renders Android TV screens at real 1080p TV density layout:
 * **960×540 dp** (xhdpi Activity config) → target **1920×1080 px**.
 *
 * Focus chrome comes from genuine Compose focus (FocusRequester / D-pad keys).
 * No production CompositionLocal override.
 *
 * Note: Robolectric [GraphicsMode.NATIVE] yields correct px density but breaks
 * FocusRequester in this harness; we keep non-NATIVE + fixed [size] 960×540 dp
 * and upscale the PNG to 1920×1080 after capture so store assets match 1080p.
 */
@OptIn(ExperimentalTestApi::class)
internal object TvPreviewScreenshotCapture {
    val TvExportWidth = 960.dp
    val TvExportHeight = 540.dp
    const val OutputWidthPx = 1920
    const val OutputHeightPx = 1080

    private val TvCaptureBackground = Color(0xFF0B1020)

    const val BaseQualifiers = "w960dp-h540dp-land-television-xhdpi"

    private val outputRoot: File
        get() {
            val configured = System.getProperty("screenshot.outputDir")
            check(!configured.isNullOrBlank()) {
                "screenshot.outputDir not set. Run :androidApp:generateTvScreenshots"
            }
            return File(configured)
        }

    fun capture(
        rule: ComposeContentTestRule,
        fileName: String,
        localized: Boolean = true,
        expectFocusedTag: String? = null,
        dpadKeys: List<Key> = emptyList(),
        settleMs: Long = 600,
        content: @Composable () -> Unit,
    ) {
        val root = outputRoot
        check(root.mkdirs() || root.isDirectory) { "Cannot create screenshot directory: $root" }
        val allLocales = ScreenshotLocales.requested()
        val lang = allLocales.firstOrNull() ?: "en"
        val dir = ScreenshotLocales.outputDir(root, lang)
        check(dir.mkdirs() || dir.isDirectory) { "Cannot create screenshot directory: $dir" }
        val file = File(dir, fileName)

        rule.setContent {
            Box(
                modifier = Modifier
                    .size(TvExportWidth, TvExportHeight)
                    .background(TvCaptureBackground),
            ) {
                content()
            }
        }
        rule.mainClock.autoAdvance = true
        rule.waitForIdle()
        rule.mainClock.advanceTimeBy(settleMs)
        rule.waitForIdle()
        Thread.sleep(settleMs.coerceAtMost(1_200))
        rule.waitForIdle()

        if (dpadKeys.isNotEmpty()) {
            for (key in dpadKeys) {
                val injected = runCatching {
                    rule.onNode(isFocused(), useUnmergedTree = true)
                        .performKeyInput { pressKey(key) }
                }
                if (injected.isFailure) {
                    rule.onRoot().performKeyInput { pressKey(key) }
                }
                rule.waitForIdle()
                rule.mainClock.advanceTimeBy(40)
                rule.waitForIdle()
            }
            Thread.sleep(120)
            rule.waitForIdle()
        }

        if (expectFocusedTag != null) {
            awaitFocused(rule, expectFocusedTag, fileName)
            rule.mainClock.advanceTimeBy(80)
            rule.waitForIdle()
        }

        rule.onRoot().captureRoboImage(filePath = file.absolutePath)
        scaleToOutputPx(file)

        if (localized) {
            for (other in allLocales) {
                if (other == lang) continue
                val dest = File(ScreenshotLocales.outputDir(root, other), fileName)
                dest.parentFile?.mkdirs()
                file.copyTo(dest, overwrite = true)
            }
        } else {
            ScreenshotLocales.mirrorEnglishToOtherLocales(root, fileName, allLocales)
        }
    }

    private fun scaleToOutputPx(file: File) {
        // Prefer ImageMagick; fall back to a no-op if missing (CI may crop later).
        val convert = listOf("convert", "magick").firstOrNull { cmd ->
            runCatching {
                ProcessBuilder(cmd, "-version").redirectErrorStream(true).start().waitFor() == 0
            }.getOrDefault(false)
        } ?: return
        val tmp = File(file.parentFile, ".tmp-${file.name}")
        val cmd = if (convert == "magick") {
            listOf(
                "magick", file.absolutePath,
                "-filter", "Lanczos",
                "-resize", "${OutputWidthPx}x${OutputHeightPx}!",
                tmp.absolutePath,
            )
        } else {
            listOf(
                "convert", file.absolutePath,
                "-filter", "Lanczos",
                "-resize", "${OutputWidthPx}x${OutputHeightPx}!",
                tmp.absolutePath,
            )
        }
        val ok = runCatching {
            ProcessBuilder(cmd).redirectErrorStream(true).start().waitFor() == 0 &&
                tmp.isFile && tmp.length() > 0
        }.getOrDefault(false)
        if (ok) {
            check(tmp.renameTo(file) || (file.delete() && tmp.renameTo(file))) {
                "Failed to replace ${file.name} with scaled output"
            }
        } else {
            tmp.delete()
        }
    }

    private fun awaitFocused(
        rule: ComposeContentTestRule,
        tag: String,
        fileName: String,
    ) {
        var lastError: Throwable? = null
        repeat(40) {
            try {
                rule.onNodeWithTag(tag, useUnmergedTree = true).assertIsFocused()
                return
            } catch (t: Throwable) {
                lastError = t
                rule.mainClock.advanceTimeBy(50)
                rule.waitForIdle()
                Thread.sleep(30)
            }
        }
        throw AssertionError(
            "TV screenshot $fileName: expected real Compose focus on testTag=$tag " +
                "(no forced override). Last error: ${lastError?.message}",
            lastError,
        )
    }
}
