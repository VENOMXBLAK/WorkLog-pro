plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.worklog.pro"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.worklog.pro"
        minSdk = 23
        targetSdk = 35
        versionCode = 31
        versionName = "4.9"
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
    testImplementation("junit:junit:4.13.2")
}
