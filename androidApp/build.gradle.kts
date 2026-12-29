import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.Properties

plugins {
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.aboutlibraries.android)
    alias(libs.plugins.ksp)
    alias(libs.plugins.androidx.room)
    alias(libs.plugins.kotlinSerialization)
}

room {
    schemaDirectory("$projectDir/schemas")
}

val localProps = Properties().apply {
    val f = rootProject.file("local.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}

fun secret(key: String): String {
    val keys = listOf(key, key.lowercase(), key.uppercase()).distinct()
    for (k in keys) {
        val v = localProps.getProperty(k)
            ?: project.findProperty(k)?.toString()
            ?: System.getenv(k)
        if (!v.isNullOrBlank()) return v
    }
    return ""
}

fun secretFlag(key: String): Boolean =
    when (secret(key).trim().lowercase()) {
        "true", "1", "yes" -> true
        else -> false
    }

val versionProps = Properties().apply {
    val f = rootProject.file("playstore/version.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}

android {
    namespace = "fr.geoking.arthur"
    compileSdk = 37

    defaultConfig {
        applicationId = "fr.geoking.arthur"
        minSdk = 26
        targetSdk = 36
        val computedVersionCode = (
            System.getenv("VERSION_CODE") ?: versionProps.getProperty("versionCode") ?: "1"
        ).toInt()
        val baseVersionName = (
            System.getenv("VERSION_NAME")?.takeIf { it.isNotBlank() }
                ?: versionProps.getProperty("versionName")
                ?: "1.0"
        ).removePrefix("v")
        // Play / About: semver + build, e.g. 1.0.0.345 (idempotent if already suffixed).
        val computedVersionName =
            if (baseVersionName.endsWith(".$computedVersionCode")) baseVersionName
            else "$baseVersionName.$computedVersionCode"
        versionCode = computedVersionCode
        versionName = computedVersionName
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        buildConfigField("String", "REVENUECAT_API_KEY", "\"${secret("REVENUECAT_API_KEY")}\"")
        buildConfigField("String", "WEB_CLIENT_ID", "\"${secret("WEB_CLIENT_ID")}\"")
        buildConfigField("String", "PEXELS_API_KEY", "\"${secret("PEXELS_API_KEY")}\"")
        // Unsplash Access Key = public Client-ID. Secret Key is OAuth-only — do not BuildConfig it into the APK.
        buildConfigField("String", "UNSPLASH_ACCESS_KEY", "\"${secret("UNSPLASH_ACCESS_KEY")}\"")
        // Pinterest Bearer tokens (pina_). Prod → api.pinterest.com; sandbox → api-sandbox (separate key).
        // Prefer OAuth continuous-refresh over the 24h dashboard "product limited" token.
        buildConfigField("String", "PINTEREST_ACCESS_TOKEN", "\"${secret("PINTEREST_ACCESS_TOKEN")}\"")
        buildConfigField(
            "String",
            "PINTEREST_ACCESS_SANDBOX_TOKEN",
            "\"${secret("PINTEREST_ACCESS_SANDBOX_TOKEN")}\"",
        )
        buildConfigField("String", "PIXABAY_API_KEY", "\"${secret("PIXABAY_API_KEY")}\"")
        buildConfigField("String", "COVERR_API_KEY", "\"${secret("COVERR_API_KEY")}\"")
        buildConfigField("String", "EUROPEANA_API_KEY", "\"${secret("EUROPEANA_API_KEY")}\"")
        buildConfigField("String", "HARVARD_API_KEY", "\"${secret("HARVARD_API_KEY")}\"")
        buildConfigField("String", "SMITHSONIAN_API_KEY", "\"${secret("SMITHSONIAN_API_KEY")}\"")
        buildConfigField("String", "DEVIANTART_CLIENT_ID", "\"${secret("DEVIANTART_CLIENT_ID")}\"")
        buildConfigField("String", "DEVIANTART_CLIENT_SECRET", "\"${secret("DEVIANTART_CLIENT_SECRET")}\"")
        buildConfigField("String", "JAMENDO_CLIENT_ID", "\"${secret("JAMENDO_CLIENT_ID")}\"")
        buildConfigField("String", "FREESOUND_API_KEY", "\"${secret("FREESOUND_API_KEY")}\"")
        buildConfigField("boolean", "DEBUG_DEV", "false")
        val buildDate = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        buildConfigField("String", "BUILD_DATE", "\"$buildDate\"")
        // AdMob (Play Store): Google test IDs when ADMOB_* unset in local.properties / CI.
        val admobAppId = secret("ADMOB_APP_ID")
            .ifBlank { "ca-app-pub-3940256099942544~3347511713" }
        val admobBannerUnitId = secret("ADMOB_BANNER_UNIT_ID")
            .ifBlank { "ca-app-pub-3940256099942544/6300978111" }
        manifestPlaceholders["admobAppId"] = admobAppId
        buildConfigField("String", "ADMOB_BANNER_UNIT_ID", "\"$admobBannerUnitId\"")
    }

    // local.properties / gradle.properties / CI: DEBUG_DEV=true (optional). Applies to all flavors.
    val debugDevEnabled = secretFlag("DEBUG_DEV") || secretFlag("debug_dev")

    flavorDimensions += "distribution"
    productFlavors {
        create("full") {
            dimension = "distribution"
            buildConfigField("boolean", "IS_PLAYSTORE_DISTRIBUTION", "false")
            // Developer UI when debug_dev / DEBUG_DEV is true.
            buildConfigField("boolean", "DEBUG_DEV", debugDevEnabled.toString())
        }
        create("playstore") {
            dimension = "distribution"
            buildConfigField("boolean", "IS_PLAYSTORE_DISTRIBUTION", "true")
            // Same DEBUG_DEV gate as full (local/CI flag); leave unset for production Play uploads.
            buildConfigField("boolean", "DEBUG_DEV", debugDevEnabled.toString())
        }
    }

    externalNativeBuild {
        cmake {
            path = file("src/main/cpp/CMakeLists.txt")
            version = "3.22.1"
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    val keystorePath = secret("KEYSTORE_FILE")
    signingConfigs {
        create("release") {
            if (keystorePath.isNotBlank()) {
                storeFile = file(keystorePath)
                storePassword = secret("KEYSTORE_PASSWORD")
                keyAlias = secret("KEY_ALIAS")
                keyPassword = secret("KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        getByName("release") {
            if (keystorePath.isNotBlank()) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }

    testOptions {
        unitTests.isIncludeAndroidResources = true
        // Robolectric on JDK 17+ needs reflective access to OpenJDK internals
        // (FileDescriptor / SharedSecrets). See https://robolectric.org/getting-started/
        unitTests.all {
            // Robolectric runtime jars are staged by :syncRobolectricDeps (see root
            // build.gradle.kts) so tests never download them from Maven Central.
            it.dependsOn(":syncRobolectricDeps")
            it.systemProperty("robolectric.offline", "true")
            it.systemProperty(
                "robolectric.dependency.dir",
                rootProject.layout.buildDirectory.dir("robolectric-deps").get().asFile.absolutePath,
            )
            // Must be set on the *test worker* JVM — Gradle daemon systemProp alone is not enough.
            it.systemProperty(
                "robolectric.dependency.repo.url",
                "https://repo1.maven.org/maven2",
            )
            it.systemProperty("robolectric.dependency.repo.id", "mavenCentral")
            it.jvmArgs(
                // Avoid HotSpot C2 "Field too big for insn" crashes on Apple Silicon
                // when Robolectric/Roborazzi exercises large Compose trees.
                "-XX:TieredStopAtLevel=1",
                "--add-opens=java.base/java.lang=ALL-UNNAMED",
                "--add-opens=java.base/java.util=ALL-UNNAMED",
                "--add-opens=java.base/java.io=ALL-UNNAMED",
                "--add-opens=java.base/java.net=ALL-UNNAMED",
                "--add-opens=java.base/java.security=ALL-UNNAMED",
                "--add-opens=java.base/java.text=ALL-UNNAMED",
                "--add-opens=java.base/jdk.internal.access=ALL-UNNAMED",
                "--add-opens=java.desktop/java.awt.font=ALL-UNNAMED",
                "--add-opens=jdk.compiler/com.sun.tools.javac.api=ALL-UNNAMED",
            )
        }
    }

    packaging {
        resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }
}

androidComponents {
    // Always-increasing debug versionCode so local installs never collide with
    // whatever versionCode is already on the device (e.g. a Play track build).
    onVariants(selector().withBuildType("debug")) { variant ->
        variant.outputs.forEach { output ->
            output.versionCode.set((System.currentTimeMillis() / 1000).toInt())
        }
    }
}

kotlin {
    jvmToolchain(21)
}

dependencies {
    implementation(project(":shared"))
    implementation(project(":fractal"))
    implementation(project(":genart-engine"))
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.compose.foundation)
    implementation(libs.compose.material3)
    implementation(libs.compose.material3.adaptive)
    implementation(libs.compose.material.icons.core)
    implementation(libs.koin.android)
    implementation(libs.androidx.media)
    implementation(libs.androidx.media3.exoplayer)
    implementation(libs.androidx.media3.session)
    implementation(libs.androidx.media3.ui)
    implementation(libs.androidx.leanback)
    implementation(libs.androidx.car.app)
    implementation(libs.ktor.client.okhttp)
    implementation(libs.ktor.server.core)
    implementation(libs.ktor.server.cio)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.sqlite.bundled)
    ksp(libs.androidx.room.compiler)
    implementation(libs.revenuecat.purchases)
    implementation(libs.play.app.update)
    implementation(libs.play.app.update.ktx)
    implementation(libs.play.services.ads)
    implementation(libs.play.services.code.scanner)
    implementation(libs.zxing.core)
    implementation(libs.aboutlibraries.compose.m3)
    implementation(project(":debug-bar"))
    implementation(project(":in-app-update"))
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.analytics)
    implementation(libs.firebase.crashlytics)
    debugImplementation(libs.compose.ui.tooling)
    debugImplementation(libs.compose.ui.test.manifest)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.compose.ui.test.junit4)
    androidTestImplementation(libs.mockwebserver)
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.android)
    testImplementation(libs.ktor.server.cio)
    testImplementation(libs.ktor.client.okhttp)
    testImplementation(libs.mockwebserver)
    // Phone @Preview screenshots (Robolectric + Roborazzi) — same stack as Scora
    testImplementation(libs.robolectric)
    testImplementation(libs.roborazzi)
    testImplementation(libs.roborazzi.compose)
    testImplementation(libs.androidx.activity.compose)
    testImplementation(libs.compose.ui.test.junit4)
    testImplementation(libs.compose.ui.test.manifest)
}

val phoneScreenshotOutputDir =
    rootProject.layout.projectDirectory
        .dir("screenshots/phone")
        .asFile.absolutePath

val phoneFramedScreenshotOutputDir =
    rootProject.layout.projectDirectory
        .dir("screenshots/phone/framed")
        .asFile.absolutePath

val tvScreenshotOutputDir =
    rootProject.layout.projectDirectory
        .dir("screenshots/tv")
        .asFile.absolutePath

val genartScreenshotOutputDir =
    rootProject.layout.projectDirectory
        .dir("screenshots")
        .asFile.absolutePath

val shaderCatalogPreviewOutputDir =
    rootProject.layout.projectDirectory
        .dir("docs/shaders/previews")
        .asFile.absolutePath

val fractalScreenshotOutputDir =
    rootProject.layout.projectDirectory
        .dir("screenshots/fractal")
        .asFile.absolutePath

val genartPreviewFramesOutputDir =
    rootProject.layout.projectDirectory
        .dir("screenshots/genart-frames")
        .asFile.absolutePath

val shaderWaveTvPerfOutputDir =
    layout.buildDirectory.dir("shaderwave-tv-perf").get().asFile.absolutePath

val shaderWaveTvPerfDocsDir =
    rootProject.layout.projectDirectory
        .dir("docs/shaders")
        .asFile.absolutePath

fun resolveScreenshotLocales(): String {
    val raw = (findProperty("screenshotLocales") as String?)?.trim().orEmpty()
    return when {
        raw.equals("all", ignoreCase = true) -> "en,fr"
        raw.isNotEmpty() -> raw
        else -> "en"
    }
}

afterEvaluate {
    val screenshotLocales = resolveScreenshotLocales()
    val screenshotTasks = gradle.startParameter.taskNames
    val framedOnly = screenshotTasks.any { it.contains("generatePhoneScreenshotsFramed") }
    val screenOnly =
        !framedOnly && screenshotTasks.any { it.contains("generatePhoneScreenshots") }
    val tvScreenOnly = screenshotTasks.any { it.contains("generateTvScreenshots") }
    val shaderCatalogOnly = screenshotTasks.any { it.contains("generateShaderCatalogPreviews") }
    val genartOnly =
        !shaderCatalogOnly && screenshotTasks.any { it.contains("generateGenartScreenshots") }
    val fractalOnly = screenshotTasks.any { it.contains("generateFractalScreenshots") }
    val marketplaceStillsOnly =
        screenshotTasks.any { it.contains("generateMarketplaceStills") }
    val genartFramesOnly = screenshotTasks.any { it.contains("generateGenartPreviewFrames") }
    val measureTvPerf = screenshotTasks.any { it.contains("measureShaderTvPerf") }

    if (framedOnly) {
        tasks.named<Test>("testFullDebugUnitTest").configure {
            filter {
                includeTestsMatching("fr.geoking.arthur.preview.PhonePreviewFramedScreenshotTest")
            }
            systemProperty("screenshot.outputDir", phoneFramedScreenshotOutputDir)
            systemProperty("screenshot.locales", screenshotLocales)
            systemProperty("screenshot.baseQualifiers", "w439dp-h919dp-xxhdpi")
            systemProperty("roborazzi.test.record", "true")
            systemProperty("roborazzi.test.compare", "false")
        }
    }
    if (screenOnly) {
        tasks.named<Test>("testFullDebugUnitTest").configure {
            filter {
                includeTestsMatching("fr.geoking.arthur.preview.PhonePreviewScreenshotTest")
            }
            systemProperty("screenshot.outputDir", phoneScreenshotOutputDir)
            systemProperty("screenshot.locales", screenshotLocales)
            systemProperty("screenshot.baseQualifiers", "w411dp-h891dp-xxhdpi")
            systemProperty("roborazzi.test.record", "true")
            systemProperty("roborazzi.test.compare", "false")
        }
    }
    if (tvScreenOnly) {
        tasks.named<Test>("testFullDebugUnitTest").configure {
            filter {
                includeTestsMatching("fr.geoking.arthur.preview.TvPreviewScreenshotTest")
                includeTestsMatching("fr.geoking.arthur.preview.TvMarketplacePackPagesScreenshotTest")
            }
            systemProperty("screenshot.outputDir", tvScreenshotOutputDir)
            systemProperty("screenshot.locales", screenshotLocales)
            systemProperty(
                "screenshot.baseQualifiers",
                // Real 1080p TV: 960×540 dp @ xhdpi → 1920×1080 px
                "w960dp-h540dp-land-television-xhdpi",
            )
            systemProperty("roborazzi.test.record", "true")
            systemProperty("roborazzi.test.compare", "false")
        }
    }
    if (genartOnly || shaderCatalogOnly) {
        tasks.named<Test>("testFullDebugUnitTest").configure {
            filter {
                includeTestsMatching("fr.geoking.arthur.preview.GenartPreviewScreenshotTest")
            }
            systemProperty(
                "screenshot.outputDir",
                if (shaderCatalogOnly) shaderCatalogPreviewOutputDir else genartScreenshotOutputDir,
            )
            systemProperty(
                "genart.screenshot.size",
                (findProperty("genartScreenshotSize") as String?)
                    ?: if (shaderCatalogOnly) "480" else "720",
            )
            systemProperty(
                "genart.screenshot.generation",
                (findProperty("genartScreenshotGeneration") as String?) ?: "7",
            )
            systemProperty(
                "genart.screenshot.engines",
                (findProperty("genartScreenshotEngines") as String?)
                    ?: if (shaderCatalogOnly) {
                        // Shader wave #258–#283 (docs/shaders catalog)
                        (258..283).joinToString(",")
                    } else {
                        ""
                    },
            )
            systemProperty(
                "genart.screenshot.slugNames",
                (findProperty("genartScreenshotSlugNames") as String?)
                    ?: if (shaderCatalogOnly) "true" else "false",
            )
        }
    }
    if (marketplaceStillsOnly) {
        val marketplaceStillOutDir =
            (findProperty("marketplaceStillOutDir") as String?)
                ?: layout.projectDirectory.dir("src/main/res/drawable-nodpi").asFile.absolutePath
        tasks.named<Test>("testFullDebugUnitTest").configure {
            filter {
                includeTestsMatching("fr.geoking.arthur.preview.MarketplaceStillBakeTest")
            }
            systemProperty("marketplace.still.outDir", marketplaceStillOutDir)
            systemProperty(
                "marketplace.still.candidatesOnly",
                (findProperty("marketplaceStillCandidatesOnly") as String?) ?: "false",
            )
        }
    }
    if (fractalOnly) {
        tasks.named<Test>("testFullDebugUnitTest").configure {
            filter {
                includeTestsMatching("fr.geoking.arthur.preview.FractalPreviewScreenshotTest")
            }
            systemProperty("screenshot.outputDir", fractalScreenshotOutputDir)
            systemProperty(
                "fractal.screenshot.size",
                (findProperty("fractalScreenshotSize") as String?) ?: "720",
            )
            systemProperty(
                "fractal.screenshot.generation",
                (findProperty("fractalScreenshotGeneration") as String?) ?: "7",
            )
        }
    }
    if (genartFramesOnly) {
        tasks.named<Test>("testFullDebugUnitTest").configure {
            filter {
                includeTestsMatching("fr.geoking.arthur.preview.GenartPreviewFramesTest")
            }
            systemProperty("screenshot.outputDir", genartPreviewFramesOutputDir)
            systemProperty(
                "genart.video.size",
                (findProperty("genartVideoSize") as String?) ?: "720",
            )
            systemProperty(
                "genart.video.fps",
                (findProperty("genartVideoFps") as String?) ?: "12",
            )
            systemProperty(
                "genart.video.seconds",
                (findProperty("genartVideoSeconds") as String?) ?: "4",
            )
            systemProperty(
                "genart.video.generation",
                (findProperty("genartVideoGeneration") as String?) ?: "7",
            )
            systemProperty(
                "genart.video.engines",
                (findProperty("genartVideoEngines") as String?) ?: "",
            )
        }
    }
    if (measureTvPerf) {
        tasks.named<Test>("testFullDebugUnitTest").configure {
            filter {
                includeTestsMatching("fr.geoking.arthur.genart.ShaderWaveTvPerfTest")
            }
            systemProperty("shaderwave.tvperf.outputDir", shaderWaveTvPerfOutputDir)
            systemProperty("shaderwave.tvperf.docsDir", shaderWaveTvPerfDocsDir)
            (findProperty("shaderWaveTvPerfFrames") as String?)?.let {
                systemProperty("shaderwave.tvperf.frames", it)
            }
            maxHeapSize = "4g"
        }
    }
    if (!framedOnly && !screenOnly && !tvScreenOnly && !genartOnly && !shaderCatalogOnly &&
        !fractalOnly && !marketplaceStillsOnly && !genartFramesOnly && !measureTvPerf
    ) {
        tasks.named<Test>("testFullDebugUnitTest").configure {
            filter {
                excludeTestsMatching("fr.geoking.arthur.preview.*")
            }
            // Live stock-photo e2e: -Pe2eStockPhotos=true (PEXELS / UNSPLASH / PINTEREST / DEVIANTART keys)
            systemProperty(
                "e2e.stockPhotos",
                (findProperty("e2eStockPhotos") as String?)
                    ?: System.getenv("E2E_STOCK_PHOTOS")
                    ?: "",
            )
            // Live museum e2e: -Pe2eMuseumSources=true (needs EUROPEANA / HARVARD / SMITHSONIAN keys)
            systemProperty(
                "e2e.museumSources",
                (findProperty("e2eMuseumSources") as String?)
                    ?: System.getenv("E2E_MUSEUM_SOURCES")
                    ?: "",
            )
            // Live music e2e: -Pe2eMusicSources=true (Jamendo / Archive.org / Incompetech)
            systemProperty(
                "e2e.musicSources",
                (findProperty("e2eMusicSources") as String?)
                    ?: System.getenv("E2E_MUSIC_SOURCES")
                    ?: "",
            )
        }
    }
}

// Exact name so `:androidApp:testDebugUnitTest` is not an ambiguous camelCase match
// against both testFullDebugUnitTest and testPlaystoreDebugUnitTest.
tasks.register("testDebugUnitTest") {
    group = "verification"
    description = "Runs unit tests for the fullDebug variant (default debug flavor)."
    dependsOn("testFullDebugUnitTest")
}

tasks.register("generatePhoneScreenshots") {
    group = "screenshots"
    description =
        "Renders phone key screens to screenshots/phone/{lang}/ " +
            "(screen-only; Robolectric + Roborazzi; -PscreenshotLocales=en,fr|all)"
    dependsOn("testFullDebugUnitTest")
}

tasks.register("generateTvScreenshots") {
    group = "screenshots"
    description =
        "Renders Android TV screens to screenshots/tv/{lang}/ " +
            "(1920x1080; Robolectric + Roborazzi; -PscreenshotLocales=en,fr|all)"
    dependsOn("testFullDebugUnitTest")
}

tasks.register("generatePhoneScreenshotsFramed") {
    group = "screenshots"
    description =
        "Renders phone key screens to screenshots/phone/framed/{lang}/ " +
            "(device chassis; Robolectric + Roborazzi; -PscreenshotLocales=en,fr|all)"
    dependsOn("testFullDebugUnitTest")
}

tasks.register("generateGenartScreenshots") {
    group = "screenshots"
    description =
        "Bakes genart still previews to screenshots/#N-Name.png " +
            "(-PgenartScreenshotSize=720, -PgenartScreenshotGeneration=7, " +
            "-PgenartScreenshotEngines=aurora,258)"
    dependsOn("testFullDebugUnitTest")
}

tasks.register("generateShaderCatalogPreviews") {
    group = "screenshots"
    description =
        "Bakes shader-wave stills (#258–#283 by default) into docs/shaders/previews/ " +
            "as #N-Name.png + <id>.png (-PgenartScreenshotSize=480, " +
            "-PgenartScreenshotEngines=domainwarpfbm,258)"
    dependsOn("testFullDebugUnitTest")
}

tasks.register("generateFractalScreenshots") {
    group = "screenshots"
    description =
        "Bakes fractal still previews to screenshots/fractal/#N-Name.png " +
            "(-PfractalScreenshotSize=720, -PfractalScreenshotGeneration=7)"
    dependsOn("testFullDebugUnitTest")
}

tasks.register("generateMarketplaceStills") {
    group = "screenshots"
    description =
        "Bakes bright 320² WebP marketplace pack stills into " +
            "androidApp/src/main/res/drawable-nodpi/mkt_*.webp"
    dependsOn("testFullDebugUnitTest")
}

tasks.register("generateGenartPreviewFrames") {
    group = "screenshots"
    description =
        "Bakes genart PNG frame sequences to screenshots/genart-frames/frames/<id>/ " +
            "(-PgenartVideoSize=720 -PgenartVideoFps=12 -PgenartVideoSeconds=4 " +
            "-PgenartVideoEngines=aurora,clouds)"
    dependsOn("testFullDebugUnitTest")
}

tasks.register("measureShaderTvPerf") {
    group = "verification"
    description =
        "Measure Canvas still-bake ms for shader-wave engines at 1080p/4K × Low/Med/High; " +
            "writes docs/shaders/tv-perf.{tsv,md} (-PshaderWaveTvPerfFrames=3)"
    dependsOn("testFullDebugUnitTest")
}

val googleServices = file("google-services.json")
if (googleServices.exists()) {
    apply(plugin = "com.google.gms.google-services")
    apply(plugin = "com.google.firebase.crashlytics")
}
