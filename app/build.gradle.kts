import com.android.build.gradle.internal.cxx.configure.gradleLocalProperties
import java.io.File

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("kotlin-kapt")
}

android {
    namespace = "com.pete.dinnerdecider"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.pete.dinnerdecider"
        minSdk = 24
        targetSdk = 34
        versionCode = 7
        versionName = "2.1.1-debug-rc1"

        vectorDrawables.useSupportLibrary = true

        val placesKey: String = gradleLocalProperties(rootDir, providers).getProperty("PLACES_API_KEY") ?: ""
        buildConfigField("String", "PLACES_API_KEY", "\"$placesKey\"")
    }

    val keystorePath = System.getenv("DINNERDECIDER_KEYSTORE_PATH")
        ?: gradleLocalProperties(rootDir, providers).getProperty("DINNERDECIDER_KEYSTORE_PATH")
    val keystorePassword = System.getenv("DINNERDECIDER_KEYSTORE_PASSWORD")
        ?: gradleLocalProperties(rootDir, providers).getProperty("DINNERDECIDER_KEYSTORE_PASSWORD")
    val keyAliasValue = System.getenv("DINNERDECIDER_KEY_ALIAS")
        ?: gradleLocalProperties(rootDir, providers).getProperty("DINNERDECIDER_KEY_ALIAS")
    val keyPasswordValue = System.getenv("DINNERDECIDER_KEY_PASSWORD")
        ?: gradleLocalProperties(rootDir, providers).getProperty("DINNERDECIDER_KEY_PASSWORD")

    val hasStableSigning = !keystorePath.isNullOrBlank() &&
        File(keystorePath).isFile &&
        !keystorePassword.isNullOrBlank() &&
        !keyAliasValue.isNullOrBlank() &&
        !keyPasswordValue.isNullOrBlank()

    signingConfigs {
        if (hasStableSigning) {
            create("stableDebug") {
                storeFile = File(keystorePath!!)
                storePassword = keystorePassword
                keyAlias = keyAliasValue
                keyPassword = keyPasswordValue
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            if (hasStableSigning) {
                signingConfig = signingConfigs.getByName("stableDebug")
            }
        }
        debug {
            isMinifyEnabled = false
            if (hasStableSigning) {
                signingConfig = signingConfigs.getByName("stableDebug")
            }
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }
    composeOptions { kotlinCompilerExtensionVersion = "1.5.14" }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }

    testOptions {
        unitTests.isIncludeAndroidResources = true
    }

    packaging { resources.excludes += "/META-INF/{AL2.0,LGPL2.1}" }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.06.00")
    implementation(composeBom)
    androidTestImplementation(composeBom)

    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.activity:activity-compose:1.9.1")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material:material-icons-core")
    implementation("androidx.compose.material3:material3:1.2.1")
    implementation("androidx.compose.ui:ui-tooling-preview")
    debugImplementation("androidx.compose.ui:ui-tooling")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.4")
    implementation("androidx.navigation:navigation-compose:2.7.7")
    implementation("androidx.exifinterface:exifinterface:1.3.7")

    implementation("androidx.room:room-ktx:2.6.1")
    kapt("androidx.room:room-compiler:2.6.1")

    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")

    implementation("com.google.mlkit:image-labeling:17.0.9")

    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("com.squareup.moshi:moshi-kotlin:1.15.1")
    kapt("com.squareup.moshi:moshi-kotlin-codegen:1.15.1")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.8.1")
    testImplementation("org.robolectric:robolectric:4.12.2")
    testImplementation("androidx.test:core:1.5.0")
    testImplementation("androidx.room:room-testing:2.6.1")
}
