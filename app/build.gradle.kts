import java.util.Properties
import java.io.FileInputStream

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.compiler)
}

android {
    namespace = "com.omarea.gesture"
    compileSdk {
        version = release(37) { minorApiLevel = 1 }
    }

    defaultConfig {
        applicationId = "com.omarea.gesture.modern"
        minSdk = 26
        targetSdk = 36
        versionCode = 20261130
        versionName = "2026.11.30"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        create("release") {
            val keyPropsFile = rootProject.file("key.properties")
            val keyProps = Properties()
            if (keyPropsFile.exists()) {
                keyProps.load(FileInputStream(keyPropsFile))
            }

            val storeFilePath = System.getenv("KEYSTORE_PATH")
                ?: keyProps.getProperty("storeFile")
            val storePass = System.getenv("KEYSTORE_PASSWORD")
                ?: keyProps.getProperty("storePassword")
            val keyAl = System.getenv("KEY_ALIAS")
                ?: keyProps.getProperty("keyAlias")
            val keyPass = System.getenv("KEY_PASSWORD")
                ?: keyProps.getProperty("keyPassword")

            val resolvedStoreFile = when {
                storeFilePath.isNullOrBlank() -> null
                file(storeFilePath).exists() -> file(storeFilePath)
                rootProject.file(storeFilePath).exists() -> rootProject.file(storeFilePath)
                else -> null
            }

            if (resolvedStoreFile != null && resolvedStoreFile.exists()) {
                storeFile = resolvedStoreFile
                storePassword = storePass
                keyAlias = keyAl
                keyPassword = keyPass
                enableV1Signing = false   // APK Signature Scheme v1 (JAR signing) — not needed for minSdk 26+
                enableV2Signing = true    // APK Signature Scheme v2
                enableV3Signing = true    // APK Signature Scheme v3 (key rotation support, Android 9+)
                enableV4Signing = true    // APK Signature Scheme v4 (incremental updates, Android 11+)
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            val releaseSigning = signingConfigs.getByName("release")
            if (releaseSigning.storeFile != null) {
                signingConfig = releaseSigning
            }
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
        debug {
            isMinifyEnabled = false
            isDebuggable = true
            signingConfig = signingConfigs.getByName("debug")
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.coroutines.core)

    // Compose
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.foundation)
    implementation(libs.compose.material3)
    implementation(libs.compose.material.icons)
    implementation(libs.compose.tooling.preview)
    debugImplementation(libs.compose.tooling)

    testImplementation(libs.junit)
}
