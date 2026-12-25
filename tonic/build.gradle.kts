import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

// Tonic: a capsule puzzle for Umasankar's parents. A standalone game, connected to no suite app (no door, no
// :shared). It holds INTERNET only for two-phone play on the home Wi-Fi (Duo); nothing goes to the internet.
// Signed with the games' own key, never the LAIKA apps' key (CI writes keystore.properties).
val ksFile = rootProject.file("keystore.properties")
val ks = Properties().apply { if (ksFile.exists()) ksFile.inputStream().use { load(it) } }

android {
    namespace = "com.umasankar.tonic"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.umasankar.tonic"
        minSdk = 30
        targetSdk = 36
        versionCode = 3
        versionName = "0.2.0"
    }

    signingConfigs {
        if (ksFile.exists()) create("mine") {
            storeFile = file(ks.getProperty("storeFile"))
            storePassword = ks.getProperty("storePassword")
            keyAlias = ks.getProperty("keyAlias")
            keyPassword = ks.getProperty("keyPassword")
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            if (ksFile.exists()) signingConfig = signingConfigs.getByName("mine")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    // The JVM tests run in tonic/preview (no Android needed); keep them out of this module's source sets.
    sourceSets["test"].java.setSrcDirs(emptyList<String>())
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}
