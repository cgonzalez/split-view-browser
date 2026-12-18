plugins {
    id("com.android.application")
}

android {
    namespace = "com.ucbtrigales.splitviewbrowser"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.ucbtrigales.splitviewbrowser"
        minSdk = 23
        targetSdk = 36
        versionCode = 1
        versionName = "1.0.0"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    implementation("com.journeyapps:zxing-android-embedded:4.3.0") { isTransitive = false }
    implementation("com.google.zxing:core:3.3.0")
    implementation("androidx.core:core:1.16.0")
}
