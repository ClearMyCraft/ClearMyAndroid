import java.util.Base64

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

val appVersionName: String = System.getenv("APP_VERSION_NAME")
    ?.takeIf { it.isNotBlank() }
    ?: "0.2.0"

val appVersionCode: Int = System.getenv("APP_VERSION_CODE")
    ?.toIntOrNull()
    ?: 2

android {
    namespace = "com.clearmycraft.clearmyandroid"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.clearmycraft.clearmyandroid"
        minSdk = 26
        targetSdk = 35
        versionCode = appVersionCode
        versionName = appVersionName

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables {
            useSupportLibrary = true
        }
    }

    signingConfigs {
        create("release") {
            val envKeystoreBase64 = System.getenv("ANDROID_KEYSTORE_BASE64")
            if (!envKeystoreBase64.isNullOrBlank()) {
                val decodedKeystore = layout.buildDirectory.file("tmp/signing/release.jks").get().asFile
                decodedKeystore.parentFile.mkdirs()
                decodedKeystore.writeBytes(Base64.getDecoder().decode(envKeystoreBase64.trim()))
                storeFile = decodedKeystore
                storePassword = System.getenv("ANDROID_KEYSTORE_PASSWORD") ?: ""
                keyAlias = System.getenv("ANDROID_KEY_ALIAS") ?: ""
                keyPassword = System.getenv("ANDROID_KEY_PASSWORD") ?: ""
            } else {
                // Deterministic open-source community keystore fallback so release APKs are signed
                // and installable out-of-the-box on any Android phone without unsigned-APK errors.
                storeFile = file("keystore/community-release.jks")
                storePassword = "REMOVED-LEAKED-PASSWORD"
                keyAlias = "clearmyandroid"
                keyPassword = "REMOVED-LEAKED-PASSWORD"
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            signingConfig = signingConfigs.getByName("release")
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    testOptions {
        unitTests.isReturnDefaultValues = true
    }

    dependenciesInfo {
        // F-Droid reproducible / zero-telemetry friendliness: exclude encrypted Google Play dependency block
        includeInApk = false
        includeInBundle = false
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material.icons.extended)
    implementation(libs.kotlinx.coroutines.android)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)

    debugImplementation(libs.androidx.ui.tooling)
}
