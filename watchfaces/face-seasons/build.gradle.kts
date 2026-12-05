plugins {
    alias(libs.plugins.androidApplication)
}

android {
    namespace = "fr.geoking.face.seasons"
    compileSdk = 37
    defaultConfig {
        applicationId = "fr.geoking.face.seasons"
        versionCode = 1
        versionName = "1.0.0"
    }
}

apply(from = rootProject.file("watchfaces/face-wff.gradle"))
apply(from = rootProject.file("watchfaces/face-common.gradle"))
