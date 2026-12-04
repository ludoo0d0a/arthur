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
    api(project(":genart-engine"))
    api(libs.wear.watchface)
    api(libs.wear.watchface.style)
    api(libs.wear.watchface.complications.data)
    implementation(libs.androidx.core.ktx)
    implementation(libs.kotlinx.coroutines.android)

    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
}

val watchFaceScreenshotOutputDir =
    rootProject.layout.projectDirectory
        .dir("screenshots/watchfaces")
        .asFile.absolutePath

afterEvaluate {
    val screenshotTasks = gradle.startParameter.taskNames
    val generateScreenshots =
        screenshotTasks.any { it.contains("generateWatchFaceScreenshots") }
    if (generateScreenshots) {
        tasks.named<Test>("testDebugUnitTest").configure {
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
            maxHeapSize = "2g"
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
