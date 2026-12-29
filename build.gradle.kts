plugins {
    alias(libs.plugins.androidApplication) apply false
    alias(libs.plugins.androidLibrary) apply false
    alias(libs.plugins.androidKotlinMultiplatformLibrary) apply false
    alias(libs.plugins.kotlinMultiplatform) apply false
    alias(libs.plugins.composeCompiler) apply false
    alias(libs.plugins.kotlinSerialization) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.androidx.room) apply false
    alias(libs.plugins.google.services) apply false
    alias(libs.plugins.firebase.crashlytics) apply false
    alias(libs.plugins.aboutlibraries.android) apply false
    alias(libs.plugins.version.catalog.update)
}

tasks.register("clean", Delete::class) {
    delete(rootProject.layout.buildDirectory)
}

/**
 * Robolectric downloads its ~150 MB `android-all-instrumented` jar itself at test
 * execution time (MavenArtifactFetcher → repo1.maven.org). When that host is slow or
 * blocked, unit tests fail with `AssertionError ... MavenArtifactFetcher.java:130`
 * before any test code runs. Resolve the jars through Gradle instead (configured
 * mirrors, retries, shared cache) and make Robolectric run in offline mode.
 *
 * Versions must match Robolectric's DefaultSdkProvider map for the SDK levels used in
 * `@Config(sdk = [...])` and `androidApp/src/test/resources/robolectric.properties`:
 * 28 → 9-robolectric-4913185-2-i7, 34 → 14-robolectric-10818077-i7.
 * Keep the properties default at 34 (not targetSdk) so unannotated tests stay offline.
 */
val robolectricAndroidAllApi34 =
    configurations.create("robolectricAndroidAllApi34") {
        isCanBeConsumed = false
        isCanBeResolved = true
        isTransitive = false
    }

val robolectricAndroidAllApi28 =
    configurations.create("robolectricAndroidAllApi28") {
        isCanBeConsumed = false
        isCanBeResolved = true
        isTransitive = false
    }

dependencies {
    // Separate configurations per version: Gradle would otherwise conflict-resolve the
    // same group:module coordinates down to a single version.
    robolectricAndroidAllApi34("org.robolectric:android-all-instrumented:14-robolectric-10818077-i7")
    robolectricAndroidAllApi28("org.robolectric:android-all-instrumented:9-robolectric-4913185-2-i7")
}

val robolectricDepsDir = layout.buildDirectory.dir("robolectric-deps")

val syncRobolectricDeps =
    tasks.register<Sync>("syncRobolectricDeps") {
        group = "build setup"
        description = "Stage Robolectric android-all jars so unit tests run offline"
        from(robolectricAndroidAllApi34)
        from(robolectricAndroidAllApi28)
        into(robolectricDepsDir)
    }

tasks.register("generateWatchFaceScreenshots") {
    group = "screenshots"
    description =
        "Bake interactive + ambient PNGs for each watch face " +
            "(screenshots/watchfaces/<slug>/)"
    dependsOn(":watchfaces:watchface-core:generateWatchFaceScreenshots")
}

tasks.register("bakeWffAssets") {
    group = "watchfaces"
    description =
        "Bake genart → animated WebP + ambient PNG into watchfaces/face-*/res " +
            "(-PwffBakeSlug=aurora)"
    dependsOn(":watchfaces:watchface-core:bakeWffAssets")
}

tasks.register<Exec>("copyWebsiteScreenshots") {
    group = "website"
    description = "Copy Roborazzi/Play screenshots into website/assets per website/screenshot-sources.json"
    workingDir = rootDir
    commandLine("scripts/fill_website_screenshots.py")
}

// Screen + framed share :androidApp:testFullDebugUnitTest with different filters /
// output dirs, so they cannot run in one Gradle invocation. Chain via Exec.
tasks.register<Exec>("generateWebsiteScreenshots") {
    group = "screenshots"
    description =
        "Generate phone (+ framed) screenshots and sync into website/assets " +
            "(-PscreenshotLocales=en,fr|all)"
    workingDir = rootDir
    val locales = (findProperty("screenshotLocales") as String?)?.trim().orEmpty()
        .ifEmpty { "en,fr" }
    commandLine(
        "bash",
        "-lc",
        """
        set -euo pipefail
        ./gradlew :androidApp:generatePhoneScreenshots -PscreenshotLocales=$locales
        ./gradlew :androidApp:generatePhoneScreenshotsFramed -PscreenshotLocales=$locales
        python3 ./scripts/refresh_phone_montages.py --locales=$locales
        ./scripts/fill_website_screenshots.py
        """.trimIndent(),
    )
}
