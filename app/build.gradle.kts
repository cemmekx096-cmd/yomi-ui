plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

// Diisi workflow lewat -P. Tanpa -P, dipakai nilai bawaan untuk build lokal.
// Akhiran ".ui" membuat APK ini terpasang berdampingan dengan APK Yomi (id.yomi.app).
val appIdSuffix = providers.gradleProperty("appIdSuffix").orElse(".ui").get()
val gitSha = providers.gradleProperty("gitSha").orElse("lokal").get()
val buildTime = providers.gradleProperty("buildTime").orElse("lokal").get()

android {
    namespace = "id.yomi.app"
    compileSdk = 34

    defaultConfig {
        applicationId = "id.yomi.app$appIdSuffix"
        minSdk = 24
        targetSdk = 34
        versionCode = 1
        versionName = "0.1.0"

        buildConfigField("String", "STAGE", "\"H1-B1\"")
        buildConfigField("String", "GIT_SHA", "\"$gitSha\"")
        buildConfigField("String", "BUILD_TIME", "\"$buildTime\"")
    }

    // Keystore debug tetap (dari secret DEBUG_KEYSTORE_B64) agar APK baru bisa menimpa APK lama.
    // Bila berkasnya tidak ada, Gradle memakai keystore debug bawaan.
    val fixedKeystore = file("debug.keystore")
    signingConfigs {
        if (fixedKeystore.exists()) {
            create("fixedDebug") {
                storeFile = fixedKeystore
                storePassword = "android"
                keyAlias = "androiddebugkey"
                keyPassword = "android"
            }
        }
    }

    buildTypes {
        debug {
            if (fixedKeystore.exists()) {
                signingConfig = signingConfigs.getByName("fixedDebug")
            }
        }
        release {
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    // Versi yang sama dengan yomi-download. UI tidak memakai Room, OkHttp, atau KSP.
    val composeBom = platform("androidx.compose:compose-bom:2024.09.03")
    implementation(composeBom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    // T2: ikon navigasi (Explore, NewReleases, Download, History) ada di set extended.
    implementation("androidx.compose.material:material-icons-extended")

    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.activity:activity-compose:1.9.2")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")
    
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.6")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.6")

    // T1: memuat poster dari assets lewat file:///android_asset/...
    implementation("io.coil-kt:coil-compose:2.7.0")

    debugImplementation("androidx.compose.ui:ui-tooling")

    testImplementation("junit:junit:4.13.2")
}
