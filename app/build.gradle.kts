import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.google.gms.google.services)
}

// Address of the web app (needed for the Android -> web calls, e.g. request emails). The emulator reaches the
// PC's localhost as 10.0.2.2. To use another address, add  web.baseUrl=http://192.168.x.x:5065  to local.properties
// (that file is not committed).
val localProperties = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) {
        file.inputStream().use { load(it) }
    }
}
val webBaseUrl: String = localProperties.getProperty("web.baseUrl", "http://10.0.2.2:5065")

android {
    namespace = "com.example.tibimarche"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.example.tibimarche"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        buildConfigField("String", "WEB_BASE_URL", "\"$webBaseUrl\"")
    }

    buildFeatures {
        buildConfig = true
    }

    buildTypes {
        release {
            optimization {
                enable = true
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    implementation(libs.activity.ktx)
    implementation(libs.appcompat)
    implementation(libs.constraintlayout)
    implementation(libs.firebase.auth)
    implementation(libs.firebase.database)
    implementation(libs.firebase.storage)
    implementation(libs.glide)
    implementation(libs.material)
    // Stripe PaymentSheet (test payments on the order screen)
    implementation(libs.stripe.android)
    testImplementation(libs.junit)
    androidTestImplementation(libs.espresso.core)
    androidTestImplementation(libs.ext.junit)
}