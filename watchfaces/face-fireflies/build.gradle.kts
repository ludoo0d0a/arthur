plugins {
    alias(libs.plugins.androidApplication)
}

android {
    namespace = "fr.geoking.face.fireflies"
    compileSdk = 37
    defaultConfig {
        applicationId = "fr.geoking.face.fireflies"
        versionCode = 1
        versionName = "1.0.0"
    }
}

apply(from = rootProject.file("watchfaces/face-wff.gradle"))
apply(from = rootProject.file("watchfaces/face-common.gradle"))
