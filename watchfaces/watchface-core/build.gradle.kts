plugins {
    alias(libs.plugins.androidLibrary)
}

android {
    namespace = "fr.geoking.arthur.genart.watchface"
    compileSdk = 37
    defaultConfig {
        minSdk = 30
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
    testOptions {
        unitTests.isIncludeAndroidResources = true
    }
}

kotlin {
    jvmToolchain(21)
}

dependencies {
    // Build-time baker / screenshots only — not shipped inside WFF face AABs.
    api(project(":genart-engine"))
    implementation(libs.androidx.core.ktx)

    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
}

val watchFaceScreenshotOutputDir =
    rootProject.layout.projectDirectory
        .dir("screenshots/watchfaces")
        .asFile.absolutePath

val wffBakeOutputDir =
    layout.buildDirectory.dir("wff-bake").get().asFile.absolutePath

afterEvaluate {
    val screenshotTasks = gradle.startParameter.taskNames
    val generateScreenshots =
        screenshotTasks.any { it.contains("generateWatchFaceScreenshots") }
    val bakeWffFrames =
        screenshotTasks.any { it.contains("bakeWffFramePngs") || it.contains("bakeWffAssets") }
    if (generateScreenshots || bakeWffFrames) {
        tasks.named<Test>("testDebugUnitTest").configure {
            if (generateScreenshots && !bakeWffFrames) {
                filter {
                    includeTestsMatching(
                        "fr.geoking.arthur.genart.watchface.WatchFaceScreenshotTest",
                    )
                }
                systemProperty("screenshot.outputDir", watchFaceScreenshotOutputDir)
                systemProperty(
                    "watchface.screenshot.size",
                    (findProperty("watchFaceScreenshotSize") as String?) ?: "450",
                )
            }
            if (bakeWffFrames) {
                filter {
                    includeTestsMatching(
                        "fr.geoking.arthur.genart.watchface.WffAssetBakeTest",
                    )
                }
                systemProperty("wff.bake.outputDir", wffBakeOutputDir)
                (findProperty("wffBakeSlug") as String?)?.takeIf { it.isNotBlank() }?.let {
                    systemProperty("wff.bake.slug", it)
                }
                (findProperty("wffBakeFrameCount") as String?)?.let {
                    systemProperty("wff.bake.frameCount", it)
                }
                (findProperty("wffBakeSize") as String?)?.let {
                    systemProperty("wff.bake.size", it)
                }
            }
            // 3 palette variants × ~96 frames; keep headroom for Robolectric bitmaps.
            maxHeapSize = "4g"
        }
    }
}

tasks.register("generateWatchFaceScreenshots") {
    group = "screenshots"
    description =
        "Bake interactive + ambient PNGs for each face into screenshots/watchfaces/<slug>/ " +
            "(-PwatchFaceScreenshotSize=450)"
    dependsOn("testDebugUnitTest")
}

tasks.register("bakeWffFramePngs") {
    group = "watchfaces"
    description =
        "Bake WFF PNG frame sequences into build/wff-bake/<slug>/ " +
            "(-PwffBakeSlug=aurora -PwffBakeFrameCount=96)"
    dependsOn("testDebugUnitTest")
}

tasks.register<Exec>("encodeWffWebp") {
    group = "watchfaces"
    description = "Encode bake PNG frames to animated WebP and install into face-* res/"
    workingDir = rootProject.projectDir
    commandLine(
        "bash",
        "scripts/watchfaces/watchface_encode_wff_webp.sh",
        wffBakeOutputDir,
        (findProperty("wffBakeSlug") as String?) ?: "",
    )
    dependsOn("bakeWffFramePngs")
}

tasks.register("bakeWffAssets") {
    group = "watchfaces"
    description =
        "Full WFF asset pipeline: bake PNG frames + encode WebP into face-* modules"
    dependsOn("encodeWffWebp")
}
