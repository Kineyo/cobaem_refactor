plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.cobaem.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.cobaem.app.refactor"
        minSdk = 21
        targetSdk = 35
        versionCode = 1
        versionName = "2.0.0-modular"
    }

    buildFeatures {
        compose = true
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
    implementation(project(":core-designsystem"))
    implementation(project(":core-data"))
    implementation(project(":core-native"))
    implementation(project(":feature-home"))
    implementation(project(":feature-academic"))
    implementation(project(":feature-games"))
    implementation(project(":feature-about"))

    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.navigation:navigation-compose:2.8.5")
}
