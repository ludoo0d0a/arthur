plugins {
    alias(libs.plugins.androidApplication)
}

android {
    namespace = "fr.geoking.face.fireflies"
    compileSdk = 37
    defaultConfig {
        applicationId = "fr.geoking.face.fireflies"
        minSdk = 30
        targetSdk = 36
        versionCode = 1
        versionName = "1.0.0"
    }
    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
        debug {
            applicationIdSuffix = ".debug"
            isDebuggable = true
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

apply(from = rootProject.file("watchfaces/face-common.gradle"))

kotlin {
    jvmToolchain(21)
}

dependencies {
    implementation(project(":watchfaces:watchface-core"))
}
