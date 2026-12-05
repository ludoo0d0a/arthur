plugins {
    alias(libs.plugins.androidApplication)
}

android {
    namespace = "fr.geoking.face.futurist"
    compileSdk = 37
    defaultConfig {
        applicationId = "fr.geoking.face.futurist"
        versionCode = 1
        versionName = "1.0.0"
    }
}

apply(from = rootProject.file("watchfaces/face-wff.gradle"))
apply(from = rootProject.file("watchfaces/face-common.gradle"))
