plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.codepotro.borno.kiebord"
    compileSdk = 36
    ndkVersion = "26.2.11394342"

    defaultConfig {
        applicationId = "com.codepotro.borno.kiebord"
        minSdk = 24
        targetSdk = 36
        versionCode = 30
        versionName = "0.3.7"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    // শুধু CI-তে -PabiSplit=true দিলে চালু হয়: প্রতিটা প্রসেসর-ধরনের (ABI) জন্য আলাদা ছোট APK তৈরি হয়
    // (ফোনে arm64-v8a ইনস্টল করুন; পুরনো 32-বিট ফোনের জন্য armeabi-v7a)
    splits {
        abi {
            isEnable = project.hasProperty("abiSplit")
            reset()
            include("arm64-v8a", "armeabi-v7a", "x86_64")
            isUniversalApk = false
        }
    }

    signingConfigs {
        create("release") {
            val keystorePath = System.getenv("KEYSTORE_FILE")
            if (!keystorePath.isNullOrBlank() && file(keystorePath).exists()) {
                storeFile = file(keystorePath)
                storePassword = System.getenv("KEYSTORE_PASSWORD")
                keyAlias = System.getenv("KEY_ALIAS")
                keyPassword = System.getenv("KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            // -PdebugSignRelease=true দিলে রিলিজ বিল্ড ডিবাগ-কী দিয়ে সাইন হয় (নিজের পরীক্ষার ছোট APK-র জন্য)
            signingConfig = if (project.hasProperty("debugSignRelease")) {
                signingConfigs.getByName("debug")
            } else {
                signingConfigs.getByName("release").takeIf { it.storeFile != null }
            }
        }
        debug {
        }
    }

    buildFeatures {
        compose = true
    }

    androidResources {
        noCompress += listOf("dict")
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
    implementation(project(":core:common"))
    implementation(project(":core:data"))
    implementation(project(":core:theme"))
    implementation(project(":feature:ime"))
    // Optional Theme Studio module (can be scoped to "regularImplementation" in a future lite/regular flavor split)
    implementation(project(":feature:themedesigner"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons)

    debugImplementation(libs.androidx.compose.ui.tooling)
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
}
