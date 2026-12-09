plugins {
    id("com.android.application")
}

android {
    namespace = "dev.clockrevival.kiosk"
    compileSdk = 37

    defaultConfig {
        applicationId = "dev.clockrevival.kiosk"
        // Die App läuft nur auf der Uhr, und die hat Android 13.
        minSdk = 33
        targetSdk = 33
        versionCode = 16
        versionName = "0.13.0"

        // Die Uhr kann nur 32 Bit.
        ndk {
            abiFilters += "armeabi-v7a"
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
        }
    }

    lint {
        // Betrifft nur den Play Store, dort landet die App nicht.
        disable += "ExpiredTargetSdkVersion"
    }
}

// Absichtlich keine Bibliotheken in der App: Das Android-Framework reicht, und die Uhr hat nur 1 GB RAM.
dependencies {
    testImplementation("junit:junit:4.13.2")
}
