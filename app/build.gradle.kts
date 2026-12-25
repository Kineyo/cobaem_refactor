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
        versionCode = 2
        versionName = "2.0.1"
    }

    buildFeatures {
        compose = true
    }

    signingConfigs {
        val ksPath = System.getenv("KEYSTORE_PATH")
        val ksAlias = System.getenv("KEYSTORE_ALIAS")
        val ksPass = System.getenv("KEYSTORE_PASSWORD")
        if (!ksPath.isNullOrBlank() && !ksAlias.isNullOrBlank() && !ksPass.isNullOrBlank()) {
            create("release") {
                storeFile = file(ksPath)
                storePassword = ksPass
                keyAlias = ksAlias
                keyPassword = ksPass
            }
        }
    }

    buildTypes {
        release {
            signingConfigs.findByName("release")?.let {
                signingConfig = it
            }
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
