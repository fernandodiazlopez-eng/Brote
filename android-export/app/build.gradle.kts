plugins {
    id("com.android.application")
}

android {
    namespace = "com.upgrade.fitness"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.upgrade.fitness"
        minSdk = 28
        targetSdk = 35
        versionCode = 12
        versionName = "1.1.10"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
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


}

dependencies {
    androidTestImplementation("androidx.health.connect:connect-testing:1.0.0-alpha02")
    androidTestImplementation("androidx.test:runner:1.7.0")
    androidTestImplementation("androidx.test.ext:junit:1.3.0")
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("com.google.android.material:material:1.12.0")
    implementation("androidx.activity:activity-ktx:1.9.3")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")

    // Health Connect Client (Google Health Platform)
    implementation("androidx.health.connect:connect-client:1.1.0")

    // Corrutinas para operaciones asíncronas de salud
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")

    // WebView Jetpack Integration
    implementation("androidx.webkit:webkit:1.12.1")
}
