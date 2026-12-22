import java.util.Base64
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

val appVersionName: String = System.getenv("APP_VERSION_NAME")
    ?.takeIf { it.isNotBlank() }
    ?: "0.3.0"

val appVersionCode: Int = System.getenv("APP_VERSION_CODE")
    ?.toIntOrNull()
    ?: 3

// Release signing comes only from secrets: environment variables (CI) or a local,
// gitignored keystore.properties at the repository root. There is deliberately no
// fallback key: a release build without credentials fails instead of being signed
// with a key anyone could use. See keystore.properties.example.
val keystoreProperties = Properties().apply {
    val file = rootProject.file("keystore.properties")
    if (file.isFile) file.inputStream().use { load(it) }
}

fun signingValue(envName: String, propertyName: String): String? =
    System.getenv(envName)?.takeIf { it.isNotBlank() }
        ?: keystoreProperties.getProperty(propertyName)?.takeIf { it.isNotBlank() }

val releaseStoreFile: File? = System.getenv("ANDROID_KEYSTORE_BASE64")
    ?.takeIf { it.isNotBlank() }
    ?.let { encoded ->
        layout.buildDirectory.file("tmp/signing/release.jks").get().asFile.apply {
            parentFile.mkdirs()
            writeBytes(Base64.getDecoder().decode(encoded.trim()))
        }
    }
    ?: signingValue("ANDROID_KEYSTORE_FILE", "storeFile")?.let { rootProject.file(it) }
val releaseStorePassword: String? = signingValue("ANDROID_KEYSTORE_PASSWORD", "storePassword")
val releaseKeyAlias: String? = signingValue("ANDROID_KEY_ALIAS", "keyAlias")
val releaseKeyPassword: String? = signingValue("ANDROID_KEY_PASSWORD", "keyPassword")

val releaseSigningProblems: List<String> = buildList {
    if (releaseStoreFile == null) {
        add("keystore: set ANDROID_KEYSTORE_BASE64 or ANDROID_KEYSTORE_FILE, or storeFile in keystore.properties")
    } else if (releaseStoreFile?.isFile != true) {
        add("keystore file not found: $releaseStoreFile")
    }
    if (releaseStorePassword == null) add("store password: ANDROID_KEYSTORE_PASSWORD or storePassword")
    if (releaseKeyAlias == null) add("key alias: ANDROID_KEY_ALIAS or keyAlias")
    if (releaseKeyPassword == null) add("key password: ANDROID_KEY_PASSWORD or keyPassword")
}

// Fail before any work starts when a release APK or bundle is requested without signing.
// Debug builds and unit tests do not need credentials.
gradle.taskGraph.whenReady {
    val wantsSignedRelease = allTasks.any { task ->
        task.project == project && task.name in setOf("packageRelease", "bundleRelease", "signReleaseBundle")
    }
    if (wantsSignedRelease && releaseSigningProblems.isNotEmpty()) {
        throw GradleException(
            "Release signing is not configured, so no release will be built.\n" +
                releaseSigningProblems.joinToString("\n") { "  - missing $it" } +
                "\nSee keystore.properties.example. Use assembleDebug for local testing."
        )
    }
}

android {
    namespace = "com.clearmycraft.clearmyandroid"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.clearmycraft.clearmyandroid"
        minSdk = 26
        targetSdk = 36
        versionCode = appVersionCode
        versionName = appVersionName

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables {
            useSupportLibrary = true
        }
    }

    signingConfigs {
        if (releaseSigningProblems.isEmpty()) {
            create("release") {
                storeFile = releaseStoreFile
                storePassword = releaseStorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            // Null when credentials are missing; the release tasks then fail (see below).
            signingConfig = signingConfigs.findByName("release")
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
        // Reproducible / zero-telemetry build friendliness: exclude encrypted store dependency block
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
