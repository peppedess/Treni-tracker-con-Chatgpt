plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
}

android {
    namespace = "com.treni.tracker.wear"
    compileSdk = 36

    defaultConfig {
        // Stesso applicationId dell'app telefono: requisito del Data Layer
        applicationId = "com.treni.tracker"
        minSdk = 30
        targetSdk = 35
        val numeroBuild = (System.getenv("GITHUB_RUN_NUMBER") ?: "1").toIntOrNull() ?: 1
        versionCode = numeroBuild
        versionName = "1.0.$numeroBuild"
    }

    signingConfigs {
        create("condivisa") {
            // Stessa firma dell'app telefono: requisito del Data Layer
            storeFile = rootProject.file("keystore/treni.keystore")
            storePassword = "treni-tracker"
            keyAlias = "treni"
            keyPassword = "treni-tracker"
        }
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("condivisa")
        }
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("condivisa")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    implementation("androidx.wear.compose:compose-material:1.4.1")
    implementation("androidx.wear.compose:compose-foundation:1.4.1")
    implementation("androidx.wear:wear-ongoing:1.0.0")
    implementation("androidx.activity:activity-compose:1.10.1")
    implementation("androidx.core:core-ktx:1.17.0")
    implementation("com.google.android.gms:play-services-wearable:18.2.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-play-services:1.10.2")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.9.0")
}
