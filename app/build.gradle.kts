plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.sillytavern.viewer"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.sillytavern.viewer"
        minSdk = 24
        targetSdk = 34
        versionCode = 10
        versionName = "1.3.1"
    }

    signingConfigs {
        create("stable") {
            storeFile = file("sillytavern-release.jks")
            storePassword = "sillytavern"
            keyAlias = "sillytavern"
            keyPassword = "sillytavern"
        }
    }

    buildTypes {
        debug {
            isMinifyEnabled = false
            isDebuggable = true
            signingConfig = signingConfigs.getByName("stable")
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            signingConfig = signingConfigs.getByName("stable")
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("androidx.activity:activity-ktx:1.9.1")
}
