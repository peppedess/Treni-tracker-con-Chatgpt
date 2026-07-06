plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
    id("org.jetbrains.kotlin.plugin.serialization")
}

android {
    namespace = "com.treni.tracker"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.treni.tracker"
        minSdk = 26
        targetSdk = 35
        // versionCode legato al numero di run di GitHub Actions:
        // ogni build CI ha un numero crescente, cosi' l'APK si installa
        // sempre come aggiornamento del precedente
        val numeroBuild = (System.getenv("GITHUB_RUN_NUMBER") ?: "1").toIntOrNull() ?: 1
        versionCode = numeroBuild
        versionName = "1.0.$numeroBuild"
    }

    // Keystore persistente committato nel repo: firma identica a ogni
    // build, cosi' l'APK scaricato da Actions si installa come update.
    // NB: keystore di comodo per uso personale, NON usarlo per il Play Store.
    signingConfigs {
        create("condivisa") {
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
        viewBinding = true
        compose = true
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    // Compose: BOM stabile di dicembre 2025 + material3 fissato a 1.5.0-alpha11
    // (le API Expressive sono pubbliche SOLO nelle 1.5.0-alpha; le alpha >= 19 richiedono
    // AGP 9.1/SDK 37, quindi NON alzare questo pin senza verificare le release note)
    implementation(platform("androidx.compose:compose-bom:2025.12.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3:1.5.0-alpha11")
    // Le icone non sono piu' gestite dal BOM: versione finale fissata esplicitamente
    implementation("androidx.compose.material:material-icons-core:1.7.8")
    implementation("androidx.compose.material:material-icons-extended:1.7.8")
    implementation("androidx.activity:activity-compose:1.10.1")
    implementation("androidx.navigation:navigation-compose:2.9.5")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.9.2")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.9.2")
    implementation("androidx.lifecycle:lifecycle-livedata-ktx:2.9.2")
    debugImplementation("androidx.compose.ui:ui-tooling")

    // Widget home screen in Jetpack Glance (Compose per widget)
    implementation("androidx.glance:glance-appwidget:1.1.1")

    implementation("androidx.core:core-ktx:1.17.0")
    implementation("androidx.core:core-splashscreen:1.0.1")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("com.google.android.material:material:1.12.0")
    implementation("androidx.constraintlayout:constraintlayout:2.1.4")
    implementation("androidx.coordinatorlayout:coordinatorlayout:1.2.0")
    implementation("androidx.recyclerview:recyclerview:1.3.2")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.9.2")
    implementation("androidx.dynamicanimation:dynamicanimation:1.0.0")
    implementation("androidx.swiperefreshlayout:swiperefreshlayout:1.1.0")

    // WorkManager: per il controllo periodico in background
    implementation("androidx.work:work-runtime-ktx:2.10.5")

    // Room: database locale per i treni monitorati
    implementation("androidx.room:room-runtime:2.8.2")
    implementation("androidx.room:room-ktx:2.8.2")
    ksp("androidx.room:room-compiler:2.8.2")

    // Networking: chiamate HTTP a ViaggiaTreno
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.2")

    // JSON parsing
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.9.0")

    // Wearable Data Layer: sincronizzazione col Galaxy Watch
    implementation("com.google.android.gms:play-services-wearable:18.2.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-play-services:1.10.2")
}
