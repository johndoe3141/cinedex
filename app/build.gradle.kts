import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

// Read secrets and optional release signing credentials from local.properties (git-ignored).
val localProperties = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) {
        file.inputStream().use { load(it) }
    }
}
val tmdbReadAccessToken = localProperties
    .getProperty("TMDB_READ_ACCESS_TOKEN", "")
    .trim()
    .removeSurrounding("\"")

val tmdbProxyBaseUrl = localProperties
    .getProperty("TMDB_PROXY_BASE_URL", "")
    .trim()
    .removeSurrounding("\"")
    .trimEnd('/')

val releaseStoreFilePath = localProperties.getProperty("RELEASE_STORE_FILE", "").trim()
val hasReleaseKeystore = releaseStoreFilePath.isNotBlank() && rootProject.file(releaseStoreFilePath).exists()

android {
    namespace = "io.github.johndoe3141.cinedex"
    compileSdk = 36

    defaultConfig {
        applicationId = "io.github.johndoe3141.cinedex"
        minSdk = 26
        targetSdk = 36
        versionCode = 3
        versionName = "1.0.1"

        // Exposes optional direct token OR Cloudflare Worker proxy URL to Kotlin code.
        // For public releases, set TMDB_PROXY_BASE_URL and omit TMDB_READ_ACCESS_TOKEN.
        buildConfigField("String", "TMDB_READ_ACCESS_TOKEN", "\"$tmdbReadAccessToken\"")
        buildConfigField("String", "TMDB_PROXY_BASE_URL", "\"$tmdbProxyBaseUrl\"")
    }

    signingConfigs {
        if (hasReleaseKeystore) {
            create("release") {
                storeFile = rootProject.file(releaseStoreFilePath)
                storePassword = localProperties.getProperty("RELEASE_STORE_PASSWORD", "")
                keyAlias = localProperties.getProperty("RELEASE_KEY_ALIAS", "")
                keyPassword = localProperties.getProperty("RELEASE_KEY_PASSWORD", "")
            }
        }
    }

    buildTypes {
        release {
            // Shrink unused code, obfuscate, and strip unused resources for a smaller, harder-to-reverse APK/AAB
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfig = if (hasReleaseKeystore) {
                signingConfigs.getByName("release")
            } else {
                // Fall back to the debug key for local release/R8 testing (Play Store rejects debug-signed uploads)
                signingConfigs.getByName("debug")
            }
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
    implementation(libs.androidx.navigation.compose)

    // Networking, JSON parsing, and async image loading
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.retrofit)
    implementation(libs.retrofit.converter.kotlinx.serialization)
    implementation(libs.okhttp)
    implementation(libs.coil.compose)
    implementation(libs.coil.network.okhttp)
    implementation(libs.androidx.browser)

    testImplementation(libs.junit)
    debugImplementation(libs.androidx.ui.tooling)
}
