plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("app.cash.paparazzi")
}

val chameyApiBaseUrl: String =
    (findProperty("chameyApiBaseUrl") as String?)
        ?.trim()
        .orEmpty()
        .ifEmpty { System.getenv("CHAMEY_API_BASE_URL")?.trim().orEmpty() }

android {
    namespace = "app.chamey.android"
    compileSdk = 35

    defaultConfig {
        applicationId = "app.chamey.android"
        minSdk = 26
        targetSdk = 35
        versionCode = 7
        versionName = "0.3.3"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        buildConfigField("String", "CHAMEY_API_BASE_URL", "\"${chameyApiBaseUrl.replace("\"", "")}\"")
        buildConfigField("String", "CHAMEY_APPLICATION_ID", "\"app.chamey.android\"")
    }

    val testKeystorePath = System.getenv("CHAMEY_TEST_KEYSTORE_PATH")?.trim().orEmpty()
    val testKeystorePassword = System.getenv("CHAMEY_TEST_KEYSTORE_PASSWORD")?.trim().orEmpty()
    val testKeyAlias = System.getenv("CHAMEY_TEST_KEY_ALIAS")?.trim().orEmpty()
    val testKeyPassword = System.getenv("CHAMEY_TEST_KEY_PASSWORD")?.trim().orEmpty()
    val usePersistentTestKey =
        testKeystorePath.isNotEmpty() &&
            testKeystorePassword.isNotEmpty() &&
            testKeyAlias.isNotEmpty() &&
            testKeyPassword.isNotEmpty()

    signingConfigs {
        if (usePersistentTestKey) {
            getByName("debug") {
                storeFile = file(testKeystorePath)
                storePassword = testKeystorePassword
                keyAlias = testKeyAlias
                keyPassword = testKeyPassword
            }
        }
    }

    buildTypes {
        debug {
            isDebuggable = true
            applicationIdSuffix = ""
            versionNameSuffix = ""
            if (usePersistentTestKey) {
                signingConfig = signingConfigs.getByName("debug")
            }
        }
        release {
            isMinifyEnabled = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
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

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }

    lint {
        abortOnError = true
        warningsAsErrors = false
        checkReleaseBuilds = false
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(composeBom)
    androidTestImplementation(composeBom)

    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.foundation:foundation")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("androidx.security:security-crypto:1.1.0-alpha06")
    implementation("androidx.work:work-runtime-ktx:2.10.0")
    implementation("androidx.camera:camera-camera2:1.4.1")
    implementation("androidx.camera:camera-lifecycle:1.4.1")
    implementation("androidx.camera:camera-video:1.4.1")
    implementation("androidx.camera:camera-view:1.4.1")
    implementation("androidx.media3:media3-exoplayer:1.5.1")
    implementation("androidx.media3:media3-exoplayer-hls:1.5.1")
    implementation("androidx.media3:media3-exoplayer-dash:1.5.1")
    implementation("androidx.media3:media3-ui:1.5.1")
    implementation("androidx.media3:media3-transformer:1.5.1")
    implementation("androidx.media3:media3-effect:1.5.1")
    implementation("io.coil-kt:coil-compose:2.7.0")
    implementation("androidx.compose.material:material-icons-extended")

    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.9.0")
    testImplementation("com.squareup.okhttp3:mockwebserver:4.12.0")
    testImplementation("org.json:json:20240303")
}
