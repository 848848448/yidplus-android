plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

// One place for the version. CI passes -PversionName=1.2.3 from the git tag (v1.2.3);
// versionCode is derived from it (1.2.3 -> 10203), so it always goes up with the version.
val appVersionName: String = (project.findProperty("versionName") as String?) ?: "2.32.0"
val appVersionCode: Int = appVersionName.split(".").map { it.toInt() }.let { (a, b, c) -> a * 10000 + b * 100 + c }

android {
    namespace = "com.yidplus.app"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.yidplus.app"
        minSdk = 24
        targetSdk = 34
        versionCode = appVersionCode
        versionName = appVersionName
        buildConfigField("String", "UPDATE_REPO", "\"848848448/yidplus-android\"")
        // Instant notifications through Firebase (yidplus.com's existing "shorts-e05cc" project) on phones that have
        // Google Play services. Off with -Pfcm=false. The 15-minute check keeps working with or without it.
        buildConfigField("boolean", "FCM", (project.findProperty("fcm") as String? ?: "true"))
        // QA seams (fixture mode, QA_* actions, qa_page, QA receivers) exist only in builds made with -Pqa=true. Default is off, so the shipped app ignores them.
        buildConfigField("boolean", "QA", (project.findProperty("qa") as String? ?: "false"))
        // Sign in with Google (native Credential Manager picker): the WEB OAuth client ID from the Google
        // Cloud console (same project as the website's Google login) — it is the ID token's audience, never
        // the Android client's ID. Pass -PgoogleWebClientId=<id>.apps.googleusercontent.com or set env
        // GOOGLE_WEB_CLIENT_ID. Blank = not configured yet; the app then uses the old browser Google flow.
        // The console also needs an Android OAuth client: package com.yidplus.app + signing-cert SHA-1.
        val googleWebClientId = (project.findProperty("googleWebClientId") as String?) ?: System.getenv("GOOGLE_WEB_CLIENT_ID") ?: ""
        buildConfigField("String", "GOOGLE_WEB_CLIENT_ID", "\"" + googleWebClientId + "\"")
    }

    signingConfigs {
        create("release") {
            val path = System.getenv("KEYSTORE_PATH")
            if (path != null && file(path).exists()) {
                storeFile = file(path)
                storeType = "pkcs12"
                storePassword = System.getenv("KEYSTORE_PASSWORD")
                keyAlias = System.getenv("KEY_ALIAS") ?: "yidplus"
                keyPassword = System.getenv("KEYSTORE_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            val release = signingConfigs.getByName("release")
            if (release.storeFile != null) signingConfig = release
        }
    }

    buildFeatures { buildConfig = true; compose = true }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }

    packaging { resources { excludes += "/META-INF/{AL2.0,LGPL2.1}" } }
    lint {
        abortOnError = false
        checkReleaseBuilds = false
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.09.03")
    implementation(composeBom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.activity:activity-compose:1.9.2")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.6")
    implementation("androidx.lifecycle:lifecycle-process:2.8.6")

    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("com.google.android.material:material:1.12.0")
    implementation("androidx.core:core-splashscreen:1.0.1")
    implementation("androidx.browser:browser:1.8.0")
    // Native Sign in with Google: Credential Manager account picker (all phone Google accounts, in-app).
    implementation("androidx.credentials:credentials:1.3.0")
    implementation("androidx.credentials:credentials-play-services-auth:1.3.0")
    implementation("com.google.android.libraries.identity.googleid:googleid:1.1.1")
    implementation("androidx.work:work-runtime-ktx:2.9.1")
    implementation("androidx.profileinstaller:profileinstaller:1.4.1")

    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("io.coil-kt:coil-compose:2.7.0")
    implementation("io.coil-kt:coil-gif:2.7.0")

    implementation("androidx.media3:media3-exoplayer:1.4.1")
    implementation("androidx.media3:media3-ui:1.4.1")
    implementation("androidx.media3:media3-session:1.4.1")
    implementation("androidx.media3:media3-datasource-okhttp:1.4.1")
    implementation("androidx.media3:media3-database:1.4.1")
    implementation("com.google.guava:guava:33.3.1-android")

    // CameraX for the WhatsApp-style video-note recorder (circular selfie preview, record to file).
    implementation("androidx.camera:camera-core:1.3.4")
    implementation("androidx.camera:camera-camera2:1.3.4")
    implementation("androidx.camera:camera-lifecycle:1.3.4")
    implementation("androidx.camera:camera-video:1.3.4")
    implementation("androidx.camera:camera-view:1.3.4")

    implementation(platform("com.google.firebase:firebase-bom:33.5.1"))
    implementation("com.google.firebase:firebase-messaging")

    // Native WebRTC for voice/video calls (repackaged libwebrtc, package org.webrtc).
    implementation("io.getstream:stream-webrtc-android:1.3.9")

    // QR codes (generate "My code" + decode a scanned camera frame). Pure-Java, no Android deps.
    implementation("com.google.zxing:core:3.5.3")
}
