plugins {
    id("com.android.application")
}

val releaseStoreFile = providers.environmentVariable("ANDROID_KEYSTORE_FILE").orNull
val releaseStorePassword = providers.environmentVariable("ANDROID_KEYSTORE_PASSWORD").orNull
val releaseKeyAlias = providers.environmentVariable("ANDROID_KEY_ALIAS").orNull
val releaseKeyPassword = providers.environmentVariable("ANDROID_KEY_PASSWORD").orNull

val releaseSigningValues = listOf(
    releaseStoreFile,
    releaseStorePassword,
    releaseKeyAlias,
    releaseKeyPassword
)
val configuredSigningValueCount = releaseSigningValues.count { !it.isNullOrBlank() }
require(configuredSigningValueCount == 0 || configuredSigningValueCount == releaseSigningValues.size) {
    "Release signing must be configured with all four signing environment variables, or none."
}
val releaseSigningConfigured = configuredSigningValueCount == releaseSigningValues.size
if (releaseSigningConfigured) {
    require(java.io.File(requireNotNull(releaseStoreFile)).isFile) {
        "ANDROID_KEYSTORE_FILE must point to an existing keystore file."
    }
}

val configuredVersionCode = providers.environmentVariable("ANDROID_VERSION_CODE")
    .orNull
    ?.toIntOrNull()
    ?: 1
val configuredVersionName = providers.environmentVariable("ANDROID_VERSION_NAME")
    .orNull
    ?.takeIf { it.isNotBlank() }
    ?: "1.0.0"

require(configuredVersionCode > 0) { "ANDROID_VERSION_CODE must be a positive integer." }

android {
    namespace = "com.rollinkxx.chatgptglass"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.rollinkxx.chatgptglass"
        minSdk = 24
        targetSdk = 37
        versionCode = configuredVersionCode
        versionName = configuredVersionName
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        create("release") {
            if (releaseSigningConfigured) {
                storeFile = file(requireNotNull(releaseStoreFile))
                storeType = "PKCS12"
                storePassword = requireNotNull(releaseStorePassword)
                keyAlias = requireNotNull(releaseKeyAlias)
                keyPassword = requireNotNull(releaseKeyPassword)
            }
        }
    }

    buildTypes {
        getByName("release") {
            // AGP 9.3+ optimization enables R8 code shrinking and resource shrinking.
            // Signing remains optional in CI; tag publication supplies the key via Actions Secrets.
            optimization {
                enable = true
            }
            if (releaseSigningConfigured) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        buildConfig = true
    }

    testOptions {
        animationsDisabled = true
    }

    lint {
        abortOnError = true
        checkReleaseBuilds = true
    }
}

dependencies {
    implementation(libs.androidx.activity)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.webkit)

    testImplementation(libs.junit)

    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.core)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.espresso.core)
}
