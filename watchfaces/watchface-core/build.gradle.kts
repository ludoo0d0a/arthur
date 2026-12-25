plugins {
    alias(libs.plugins.androidLibrary)
}

android {
    namespace = "fr.geoking.arthur.genart.watchface"
    compileSdk = 37
    defaultConfig {
        minSdk = 30
    }
    // Release-only: unit tests (Robolectric bake/screenshot) run on the release variant,
    // so there is no debug variant to build or maintain for this module.
    testBuildType = "release"
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
    testOptions {
        unitTests.isIncludeAndroidResources = true
        unitTests.all {
            // Robolectric runtime jars are staged by :syncRobolectricDeps (see root
            // build.gradle.kts) so tests never download them from Maven Central.
            it.dependsOn(":syncRobolectricDeps")
            it.systemProperty("robolectric.offline", "true")
            it.systemProperty(
                "robolectric.dependency.dir",
                rootProject.layout.buildDirectory.dir("robolectric-deps").get().asFile.absolutePath,
            )
        }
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

val shaderWavePerfOutputDir =
    layout.buildDirectory.dir("shaderwave-watch-perf").get().asFile.absolutePath

val shaderWavePerfDocsDir =
    rootProject.layout.projectDirectory
        .dir("docs/shaders")
        .asFile.absolutePath

afterEvaluate {
    val screenshotTasks = gradle.startParameter.taskNames
    val generateScreenshots =
        screenshotTasks.any { it.contains("generateWatchFaceScreenshots") }
    val bakeWffFrames =
        screenshotTasks.any { it.contains("bakeWffFramePngs") || it.contains("bakeWffAssets") }
    val measureShaderWave =
        screenshotTasks.any { it.contains("measureShaderWatchPerf") }
    if (generateScreenshots || bakeWffFrames || measureShaderWave) {
        tasks.named<Test>("testReleaseUnitTest").configure {
            if (measureShaderWave) {
                filter {
                    includeTestsMatching(
                        "fr.geoking.arthur.genart.watchface.ShaderWaveWatchPerfTest",
                    )
                }
                systemProperty("shaderwave.perf.outputDir", shaderWavePerfOutputDir)
                systemProperty("shaderwave.perf.docsDir", shaderWavePerfDocsDir)
                (findProperty("shaderWavePerfSize") as String?)?.let {
                    systemProperty("shaderwave.perf.size", it)
                }
                (findProperty("shaderWavePerfFrames") as String?)?.let {
                    systemProperty("shaderwave.perf.frames", it)
                }
            } else if (generateScreenshots && !bakeWffFrames) {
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
            // 5 palette variants × ~96 frames; keep headroom for Robolectric bitmaps.
            maxHeapSize = "4g"
        }
    }
}

tasks.register("generateWatchFaceScreenshots") {
    group = "screenshots"
    description =
        "Bake interactive + ambient PNGs for each face into screenshots/watchfaces/<slug>/ " +
            "(-PwatchFaceScreenshotSize=450)"
    dependsOn("testReleaseUnitTest")
}

tasks.register("measureShaderWatchPerf") {
    group = "watchfaces"
    description =
        "Measure bake time / asset KB / ambient lit-pixel % for shader-wave engines " +
            "(#258–#283); writes docs/shaders/watch-perf.{tsv,md} " +
            "(-PshaderWavePerfFrames=10 -PshaderWavePerfSize=360)"
    dependsOn("testReleaseUnitTest")
}

tasks.register("bakeWffFramePngs") {
    group = "watchfaces"
    description =
        "Bake WFF PNG frame sequences into build/wff-bake/<slug>/ " +
            "(-PwffBakeSlug=aurora -PwffBakeFrameCount=96)"
    dependsOn("testReleaseUnitTest")
}

tasks.register<Exec>("encodeWffWebp") {
    group = "watchfaces"
    description = "Encode bake PNG frames to animated WebP and install into face-* res/"
    workingDir = rootProject.projectDir
    commandLine(
        "bash",
        "watchfaces/scripts/encode_wff_webp.sh",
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

/**
 * Google play-validations memory footprint evaluator
 * (https://github.com/google/watchface/tree/main/play-validations).
 *
 * Builds/caches the jar under watchfaces/.tools/, then checks APK/AAB limits
 * (ambient 10 MB / active 100 MB). Pass `-PwffMemorySlug=aurora` or omit for all.
 */
tasks.register<Exec>("validateWffMemory") {
    group = "watchfaces"
    description =
        "Run Google WFF memory-footprint evaluator on face APKs " +
            "(-PwffMemorySlug=aurora|nebula|… or all)"
    workingDir = rootProject.projectDir
    val slug = (findProperty("wffMemorySlug") as String?)?.trim().orEmpty()
    val args =
        if (slug.isNotEmpty()) {
            listOf("bash", "watchfaces/scripts/memory_footprint.sh", "--slug", slug)
        } else {
            listOf("bash", "watchfaces/scripts/memory_footprint.sh", "--all")
        }
    commandLine(args)
    // Assemble release APKs first so --slug/--all can resolve packages.
    val faceModules =
        listOf(
            ":watchfaces:face-aurora",
            ":watchfaces:face-nebula",
            ":watchfaces:face-fireflies",
            ":watchfaces:face-silk",
            ":watchfaces:face-seasons",
            ":watchfaces:face-futurist",
            ":watchfaces:face-plasma",
        )
    if (slug.isNotEmpty()) {
        dependsOn(":watchfaces:face-$slug:assembleRelease")
    } else {
        faceModules.forEach { dependsOn("$it:assembleRelease") }
    }
}

/**
 * Official Watch Face Format XSD validator
 * (https://github.com/google/watchface/tree/main/third_party/wff).
 *
 * Builds/caches `wff-validator.jar` under watchfaces/.tools/, then validates each
 * face's `res/raw/watchface.xml` against its declared `format.version`
 * (manifest property; falls back to 5). Pass `-PwffXmlSlug=aurora` or omit for all.
 * Run it after `bakeWffAssets`, since the bake regenerates watchface.xml.
 */
tasks.register<Exec>("validateWffXml") {
    group = "watchfaces"
    description =
        "Validate face watchface.xml against the WFF XSD " +
            "(-PwffXmlSlug=aurora|nebula|… or all)"
    workingDir = rootProject.projectDir
    val slug =
        ((findProperty("wffXmlSlug") ?: findProperty("wffBakeSlug")) as String?)
            ?.trim()
            .orEmpty()
    val args =
        if (slug.isNotEmpty()) {
            listOf("bash", "watchfaces/scripts/wff-validate.sh", "--slug", slug)
        } else {
            listOf("bash", "watchfaces/scripts/wff-validate.sh", "--all")
        }
    commandLine(args)
}
