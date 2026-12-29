package fr.geoking.arthur.preview

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.captureRoboImage
import java.io.File

/**
 * Renders Android TV screens at real 1080p TV density:
 * **960×540 dp @ xhdpi** → **native 1920×1080 px** (no post-scale).
 *
 * Requires [org.robolectric.annotation.GraphicsMode.Mode.NATIVE] on the test class —
 * without it Roborazzi falls back to a semantics-tree Dump (coloured rectangles +
 * "Node at …" labels), which must never be committed as a Play screenshot.
 *
 * Focus: request Keyboard [InputMode] (TV has no touch), then production
 * FocusRequester / D-pad keys. If Compose focus still isn't on [expectFocusedTag]
 * after keys+settle, a **test-only** [requestFocus] is used as last resort and
 * recorded in [lastFocusSource] for disclosure — never a production CompositionLocal.
 */
@OptIn(ExperimentalTestApi::class)
internal object TvPreviewScreenshotCapture {
    val TvExportWidth = 960.dp
    val TvExportHeight = 540.dp
    const val OutputWidthPx = 1920
    const val OutputHeightPx = 1080

    private val TvCaptureBackground = Color(0xFF0B1020)

    const val BaseQualifiers = "w960dp-h540dp-land-television-xhdpi"

    /** How focus was obtained for the last capture (for PR disclosure). */
    @Volatile
    var lastFocusSource: String = "none"
        private set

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
        settleMs: Long = 800,
        content: @Composable () -> Unit,
    ) {
        val root = outputRoot
        check(root.mkdirs() || root.isDirectory) { "Cannot create screenshot directory: $root" }
        val allLocales = ScreenshotLocales.requested()
        val lang = allLocales.firstOrNull() ?: "en"
        val dir = ScreenshotLocales.outputDir(root, lang)
        check(dir.mkdirs() || dir.isDirectory) { "Cannot create screenshot directory: $dir" }
        val file = File(dir, fileName)
        lastFocusSource = "none"

        rule.setContent {
            // TV remotes are keyboard/DPAD mode — required for FocusRequester under NATIVE.
            val inputMode = LocalInputModeManager.current
            LaunchedEffect(Unit) {
                inputMode.requestInputMode(InputMode.Keyboard)
            }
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
                rule.mainClock.advanceTimeBy(50)
                rule.waitForIdle()
            }
            Thread.sleep(150)
            rule.waitForIdle()
            lastFocusSource = "dpad_keys"
        }

        if (expectFocusedTag != null) {
            val focused = awaitFocusedOrNull(rule, expectFocusedTag)
            if (focused) {
                if (lastFocusSource == "none") lastFocusSource = "production_focus_requester"
            } else {
                // Test-only last resort (disclosed). Not production CompositionLocal.
                var ok = false
                repeat(10) {
                    if (ok) return@repeat
                    rule.onNodeWithTag(expectFocusedTag, useUnmergedTree = true).requestFocus()
                    rule.waitForIdle()
                    rule.mainClock.advanceTimeBy(80)
                    rule.waitForIdle()
                    ok = runCatching {
                        rule.onNodeWithTag(expectFocusedTag, useUnmergedTree = true).assertIsFocused()
                    }.isSuccess
                    if (!ok) Thread.sleep(40)
                }
                check(ok) {
                    "Could not focus $expectFocusedTag after production + test-only requestFocus " +
                        "(NATIVE dialog/backdrop races). lastFocusSource=$lastFocusSource"
                }
                lastFocusSource = "test_only_requestFocus"
            }
            rule.mainClock.advanceTimeBy(80)
            rule.waitForIdle()
        }

        rule.onRoot().captureRoboImage(
            filePath = file.absolutePath,
            roborazziOptions = RoborazziOptions(
                captureType = RoborazziOptions.CaptureType.Screenshot(),
            ),
        )

        TvScreenshotDumpGuard.assertRealScreenshot(file)
        TvScreenshotDumpGuard.assertNativeResolution(file)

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

    private fun awaitFocusedOrNull(rule: ComposeContentTestRule, tag: String): Boolean {
        repeat(30) {
            val ok = runCatching {
                rule.onNodeWithTag(tag, useUnmergedTree = true).assertIsFocused()
            }.isSuccess
            if (ok) return true
            rule.mainClock.advanceTimeBy(50)
            rule.waitForIdle()
            Thread.sleep(30)
        }
        return false
    }
}
