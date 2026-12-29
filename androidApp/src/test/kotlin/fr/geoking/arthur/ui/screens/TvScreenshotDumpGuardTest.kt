package fr.geoking.arthur.ui.screens

import fr.geoking.arthur.preview.TvScreenshotDumpGuard
import org.junit.Test
import java.io.File

// Scans committed screenshots/tv/{en,fr} PNGs and fails on Roborazzi semantics dumps.
class TvScreenshotDumpGuardTest {
    @Test
    fun committedTvScreenshots_areRealPixelRenders_notSemanticsDumps() {
        val roots = listOf(
            File("screenshots/tv"),
            File("../screenshots/tv"),
            File("../../screenshots/tv"),
            File("androidApp/../screenshots/tv"),
        )
        val root = roots.firstOrNull { it.isDirectory }
            ?: error("screenshots/tv not found from ${File(".").absolutePath}")
        val failures = TvScreenshotDumpGuard.scanDirectory(root)
        check(failures.isEmpty()) {
            "Dump / bad TV screenshots detected:\n" + failures.joinToString("\n")
        }
    }
}
