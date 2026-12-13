plugins {
    id("com.android.application")
}

android {
    namespace = "dev.clockrevival.kiosk"
    compileSdk = 37

    defaultConfig {
        applicationId = "dev.clockrevival.kiosk"
        // The app only runs on the clock, which has Android 13.
        minSdk = 33
        targetSdk = 33
        versionCode = 18
        versionName = "0.13.2"

        // The clock only supports 32 bit.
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
        // Only relevant for the Play Store, where this app is not published.
        disable += "ExpiredTargetSdkVersion"
    }
}

// Deliberately no libraries in the app: the Android framework is enough, and the clock has only 1 GB of RAM.
dependencies {
    testImplementation("junit:junit:4.13.2")
}
