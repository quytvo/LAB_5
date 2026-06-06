plugins {
    id("com.android.application")
}

android {
    namespace = "com.lab5.ex2"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.lab5.ex2"
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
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

    lint {
        // Keep Gradle 8.13 because it matches AGP 8.11's documented compatibility for Narwhal.
        disable += "AndroidGradlePluginVersion"
    }
}

dependencies {
    implementation("androidx.appcompat:appcompat:1.7.1")
    implementation("com.google.android.material:material:1.14.0")
    implementation("androidx.constraintlayout:constraintlayout:2.2.1")
    implementation("androidx.loader:loader:1.1.0")
    testImplementation("junit:junit:4.13.2")
}
