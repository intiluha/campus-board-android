plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

// Release signing. The PKCS12 keystore ./release.p12 is committed (key alias "campusboard"); only its
// password is secret. `just release` prompts for it and passes it in as KEYSTORE_PASSWORD, which is
// read only when a release task was requested, so debug builds, tests and `gradle help` never need it.
// Debug signing. ./debug.p12 is committed too (alias "androiddebugkey", password "android", nothing
// secret) so every machine signs the .dev build with the same key; with the plugin's default
// per-user ~/.android/debug.keystore each machine's dev build refuses to install over another's.
// Version. `just publish vX.Y.Z` passes the tag as -PappVersion and the APK is stamped X.Y.Z with
// versionCode X*1000000 + Y*10000 + Z, so every release is a real upgrade for Android and for
// Obtainium, which compares the installed versionName with the release tag. Any other build
// (debug, a bare `just release`) is named after `git describe`, versionCode from its tag part or 1.
val appVersion: String = (project.findProperty("appVersion") as String?)?.trim()?.removePrefix("v")?.takeIf { it.isNotEmpty() }
    ?: runCatching {
        providers.exec { commandLine("git", "describe", "--tags", "--always", "--dirty"); isIgnoreExitValue = true }.standardOutput.asText.get().trim().removePrefix("v")
    }.getOrNull()?.takeIf { it.isNotEmpty() } ?: "0.0.0"
val appVersionCode: Int = Regex("""^(\d+)\.(\d+)\.(\d+)""").find(appVersion)
    ?.destructured?.let { (major, minor, patch) -> major.toInt() * 1_000_000 + minor.toInt() * 10_000 + patch.toInt() }?.coerceAtLeast(1) ?: 1

val keystoreFile = rootProject.file("release.p12")
val signingTaskNames = setOf("assembleRelease", "installRelease", "bundleRelease")
val needsSigning = gradle.startParameter.taskNames.any { it.substringAfterLast(':') in signingTaskNames }

fun keystorePassword(): String =
    providers.environmentVariable("KEYSTORE_PASSWORD").orNull?.takeIf { it.isNotEmpty() }
        ?: error("KEYSTORE_PASSWORD is not set: run `just release`, which prompts for the release.p12 password.")

android {
    // An applicationId cannot hold a hyphen, so "campus-board" is spelled as one word here.
    namespace = "xyz.intiluha.campusboard"
    compileSdk = 35
    buildToolsVersion = "35.0.0"

    defaultConfig {
        applicationId = "xyz.intiluha.campusboard"
        minSdk = 26
        targetSdk = 35
        versionCode = appVersionCode
        versionName = appVersion
    }

    signingConfigs {
        getByName("debug") {
            storeFile = rootProject.file("debug.p12")
            storeType = "PKCS12"
            keyAlias = "androiddebugkey"
            storePassword = "android"
            keyPassword = "android"
        }
        // Only configured when the keystore is present, so a checkout without it still builds debug.
        if (keystoreFile.exists()) {
            create("release") {
                storeFile = keystoreFile
                storeType = "PKCS12"
                keyAlias = "campusboard"
                if (needsSigning) {
                    val pw = keystorePassword()
                    storePassword = pw
                    keyPassword = pw
                }
            }
        }
    }
    buildTypes {
        release {
            signingConfig = signingConfigs.findByName("release")
            isMinifyEnabled = false
        }
        debug {
            applicationIdSuffix = ".dev"
            versionNameSuffix = "-dev"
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
    }
    packaging {
        resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }
    testOptions {
        // Android resources are on the test classpath for the README screenshots (ScreenshotTest),
        // which render the real screens under Robolectric. They run only with -Pscreenshots
        // (`just screenshots`).
        unitTests.isIncludeAndroidResources = true
        unitTests.all {
            if (project.hasProperty("screenshots")) {
                it.systemProperty("roborazzi.test.record", "true")
                it.maxHeapSize = "1536m"
            } else {
                it.exclude("**/screenshots/**")
            }
        }
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    debugImplementation(libs.androidx.compose.ui.tooling)

    testImplementation(libs.junit)
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.compose.ui.test.junit4)
    testImplementation(libs.robolectric)
    testImplementation(libs.roborazzi)
    testImplementation(libs.roborazzi.compose)
}
