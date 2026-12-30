plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.adeel.geminichat"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.adeel.geminichat"
        minSdk = 26
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"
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
    kotlinOptions {
        jvmTarget = "17"
    }
    buildFeatures {
        viewBinding = true
    }
}

dependencies {
    // No third-party libraries: the app uses only the Android framework
    // (HttpURLConnection, org.json, SharedPreferences) so the build is
    // small, fast and works without extra downloads beyond the SDK.
}
