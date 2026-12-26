plugins {
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.composeCompiler)
}

android {
    namespace = "com.stenopolz.coffeenotes"
    compileSdk {
        version = release(libs.versions.android.compileSdk.get().toInt()) {
            minorApiLevel = libs.versions.android.compileSdkMinor.get().toInt()
        }
    }
    // Without this NDK the release build silently skips native debug symbols.
    // Keep android-publish-internal.yml on the same version.
    ndkVersion = libs.versions.android.ndk.get()

    defaultConfig {
        applicationId = "com.stenopolz.coffeenotes"
        minSdk = libs.versions.android.minSdk.get().toInt()
        targetSdk = libs.versions.android.targetSdk.get().toInt()
        versionCode = providers.gradleProperty("releaseVersionCode").orElse("1").get().toInt().also {
            require(it in 1..2100000000) { "releaseVersionCode must be between 1 and 2100000000" }
        }
        versionName = providers.gradleProperty("releaseVersionName").orElse("1.0").get().also {
            require(it.isNotBlank()) { "releaseVersionName must not be blank" }
        }
    }
    buildFeatures {
        compose = true
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
    signingConfigs {
        providers.environmentVariable("ANDROID_KEYSTORE_PATH").orNull?.let { keystorePath ->
            create("release") {
                storeFile = file(keystorePath)
                storePassword = providers.environmentVariable("ANDROID_KEYSTORE_PASSWORD").get()
                keyAlias = providers.environmentVariable("ANDROID_KEY_ALIAS").get()
                keyPassword = providers.environmentVariable("ANDROID_KEY_PASSWORD").get()
            }
        }
    }
    buildTypes {
        getByName("release") {
            isMinifyEnabled = true
            isShrinkResources = true
            // The libraries ship their own keep rules, so the app needs none.
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            ndk {
                debugSymbolLevel = "SYMBOL_TABLE"
            }
            signingConfig = signingConfigs.findByName("release")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    implementation(projects.composeApp)
    implementation(projects.shared)
    implementation(platform(libs.koin.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.koin.android)
    implementation(libs.filekit.core)
    implementation(libs.filekit.dialogs)
    debugImplementation(libs.compose.ui.tooling)
}
