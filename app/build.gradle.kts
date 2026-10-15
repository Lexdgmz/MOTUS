plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}
android {
    namespace = "com.alexchavarin.motus"
    compileSdk = 36
    defaultConfig {
        applicationId = "com.alexchavarin.motus"
        minSdk = 26
        targetSdk = 35
        versionCode = 192
        versionName = "6.0.0-alpha6.8.5-diet-import"
    }
    // TEST ONLY: fixed debug signing identity for reproducible GitHub builds.
    // This key is shipped in the repository and MUST NOT sign a public production release.
    signingConfigs {
        getByName("debug") {
            storeFile = file("../signing/motus-debug-only.jks")
            storePassword = "motus-debug"
            keyAlias = "motus-debug"
            keyPassword = "motus-debug"
        }
    }
    buildTypes {
        getByName("debug") {
            applicationIdSuffix = ".alpha"
            signingConfig = signingConfigs.getByName("debug")
        }
        release { isMinifyEnabled = false }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures { compose = true }
    packaging { resources { excludes += "/META-INF/{AL2.0,LGPL2.1}" } }
}
dependencies {
    implementation(platform("androidx.compose:compose-bom:2025.09.00"))
    implementation("androidx.activity:activity-compose:1.11.0")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.core:core-ktx:1.16.0")
    implementation("androidx.health.connect:connect-client:1.1.0")
    implementation("org.osmdroid:osmdroid-android:6.1.20")
    implementation("com.google.android.gms:play-services-wearable:20.0.1")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.2")
    // Local-first diet reader: PDF text positions and bundled offline Latin OCR.
    // Both libraries are Apache-2.0 and do not require a Gemini key.
    implementation("com.tom-roush:pdfbox-android:2.0.27.0")
    implementation("com.google.mlkit:text-recognition:16.0.1")
    // Same periodic preventive forecast worker used in ClimaHoy v0.3.1.
    implementation("androidx.work:work-runtime-ktx:2.10.0")
    // Apache-2.0, Jetpack Compose 1.9 / Kotlin 2.2 compatible generation.
    // Use Backdrop 1.0.0 until a verified toolchain upgrade permits v2.x.
    implementation("io.github.kyant0:backdrop:1.0.0")
    debugImplementation("androidx.compose.ui:ui-tooling")
}
