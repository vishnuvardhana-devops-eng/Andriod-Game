plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

// Online play needs a Firebase project. Drop its google-services.json into app/ to enable it;
// without the file the app still builds and runs, with online features showing a setup notice.
if (file("google-services.json").exists()) {
    apply(plugin = "com.google.gms.google-services")
}

android {
    namespace = "com.vishnu.ludo"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.vishnu.ludo"
        minSdk = 26
        targetSdk = 35
        versionCode = 8
        versionName = "1.4.1"

        // AdMob. Google's public test IDs are the defaults, so test builds never show real ads.
        // Put your own IDs in gradle.properties (admob.appId, admob.rewardedId, admob.interstitialId).
        fun prop(name: String, fallback: String) = (project.findProperty(name) as String?)?.takeIf { it.isNotBlank() } ?: fallback
        manifestPlaceholders["admobAppId"] = prop("admob.appId", "ca-app-pub-3940256099942544~3347511713")
        buildConfigField("String", "ADMOB_REWARDED_ID", "\"" + prop("admob.rewardedId", "ca-app-pub-3940256099942544/5224354917") + "\"")
        buildConfigField("String", "ADMOB_INTERSTITIAL_ID", "\"" + prop("admob.interstitialId", "ca-app-pub-3940256099942544/1033173712") + "\"")
    }

    // Release signing: a stable keystore keeps the SHA-1 fixed, which Google and phone sign-in depend on.
    // Provide it via RELEASE_KEYSTORE / RELEASE_KEYSTORE_PASSWORD / RELEASE_KEY_ALIAS (see FIREBASE_SETUP.md).
    // Without it the release build falls back to the local debug key.
    val releaseKeystore = System.getenv("RELEASE_KEYSTORE")?.let { file(it) }?.takeIf { it.exists() }
    signingConfigs {
        if (releaseKeystore != null) {
            create("release") {
                storeFile = releaseKeystore
                storePassword = System.getenv("RELEASE_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("RELEASE_KEY_ALIAS") ?: "ludo"
                keyPassword = System.getenv("RELEASE_KEY_PASSWORD") ?: System.getenv("RELEASE_KEYSTORE_PASSWORD")
            }
        }
    }

    buildTypes {
        debug {
            // Never show real ads (or risk invalid clicks) in development builds.
            manifestPlaceholders["admobAppId"] = "ca-app-pub-3940256099942544~3347511713"
            buildConfigField("String", "ADMOB_REWARDED_ID", "\"ca-app-pub-3940256099942544/5224354917\"")
            buildConfigField("String", "ADMOB_INTERSTITIAL_ID", "\"ca-app-pub-3940256099942544/1033173712\"")
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            // Signed with the debug key so the APK installs straight away.
            // Swap in a real keystore before publishing to the Play Store.
            signingConfig = signingConfigs.findByName("release") ?: signingConfigs.getByName("debug")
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
    kotlinOptions {
        jvmTarget = "17"
    }
    testOptions {
        unitTests.isIncludeAndroidResources = true
        unitTests.all { test ->
            System.getenv("ROBOLECTRIC_REPO_URL")?.let { test.systemProperty("robolectric.dependency.repo.url", it) }
            test.jvmArgs("-Dhttp.nonProxyHosts=127.0.0.1|localhost")
            // Firebase emulator tests need `firebase emulators:start --only database,auth --project demo-ludo`.
            if (!project.hasProperty("emulatorTests")) test.exclude("**/*EmulatorTest*")
        }
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.auth)
    implementation(libs.firebase.database)
    implementation(libs.androidx.credentials)
    implementation(libs.androidx.credentials.play)
    implementation(libs.googleid)
    implementation(libs.kotlinx.coroutines.play)
    implementation(libs.play.services.ads)
    implementation(libs.ump)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    debugImplementation(libs.androidx.compose.ui.tooling)

    testImplementation(libs.junit)
    testImplementation("org.robolectric:robolectric:4.14.1")
    testImplementation("androidx.test:core:1.6.1")
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}
