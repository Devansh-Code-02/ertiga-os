plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.ertigaos.headunit"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.ertigaos.headunit"
        minSdk = 26
        targetSdk = 29
        versionCode = 1
        versionName = "1.0.0"

        // Target TS7 Android 10 head unit (3GB RAM, 1280x720 landscape)
        resConfigs("en")
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
        debug {
            isMinifyEnabled = false
            applicationIdSuffix = ""
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    kotlinOptions {
        jvmTarget = "11"
    }

    packaging {
        resources {
            excludes += setOf("META-INF/LICENSE*", "META-INF/NOTICE*", "META-INF/*.kotlin_module")
        }
    }
}

// Pure Android Framework SDK + Kotlin stdlib only.
// Zero heavy third-party libraries = tiny RAM footprint and instant cold boot on TS7 2GB/3GB units.
dependencies {
    implementation("org.jetbrains.kotlin:kotlin-stdlib:1.9.22")
}
