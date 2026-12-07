import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

// Online play, cloud saves and crash reports need a Firebase project. Drop its google-services.json into app/ to
// enable them; without the file the app still builds and runs, with online features showing a setup notice.
val hasFirebase = file("google-services.json").exists()
if (hasFirebase) {
    apply(plugin = "com.google.gms.google-services")
    apply(plugin = "com.google.firebase.crashlytics")
}

fun prop(name: String): String? = (project.findProperty(name) as String?)?.takeIf { it.isNotBlank() }

// Google's public test ad units. They always fill and are safe to tap.
val testAppId = "ca-app-pub-3940256099942544~3347511713"
val testRewarded = "ca-app-pub-3940256099942544/5224354917"
val testInterstitial = "ca-app-pub-3940256099942544/1033173712"
val testBanner = "ca-app-pub-3940256099942544/9214589741"
val testAppOpen = "ca-app-pub-3940256099942544/9257395921"
// -Padmob.testAds=true builds a release APK that shows Google's test ads (for checking ads on your own phone
// without risking invalid clicks on your real account).
val forceTestAds = prop("admob.testAds") == "true"

android {
    namespace = "com.vishnu.ludo"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.vishnu.ludo"
        minSdk = 26
        targetSdk = 36
        // CI passes VERSION_CODE (grows with every build) so every bundle can be uploaded to Play.
        versionCode = (System.getenv("VERSION_CODE")?.toIntOrNull() ?: 10).coerceAtLeast(10)
        versionName = "1.10.0"

        // AdMob. Real IDs live in gradle.properties (admob.appId, admob.rewardedId, admob.interstitialId,
        // admob.bannerId). Missing IDs fall back to Google's test ads (the banner is hidden instead).
        val real = !forceTestAds
        manifestPlaceholders["admobAppId"] = (if (real) prop("admob.appId") else null) ?: testAppId
        buildConfigField("String", "ADMOB_REWARDED_ID", "\"" + ((if (real) prop("admob.rewardedId") else null) ?: testRewarded) + "\"")
        buildConfigField("String", "ADMOB_INTERSTITIAL_ID", "\"" + ((if (real) prop("admob.interstitialId") else null) ?: testInterstitial) + "\"")
        buildConfigField("String", "ADMOB_BANNER_ID", "\"" + (if (real) prop("admob.bannerId") ?: "" else testBanner) + "\"")
        // App-open ad (shown when a returning player comes back after hours away); off until admob.appOpenId is set.
        buildConfigField("String", "ADMOB_APP_OPEN_ID", "\"" + (if (real) prop("admob.appOpenId") ?: "" else testAppOpen) + "\"")
        buildConfigField("boolean", "TEST_ADS", forceTestAds.toString())
        buildConfigField("boolean", "HAS_FIREBASE", hasFirebase.toString())
        // Play Billing product for "Remove ads" (create it in Play Console → Monetize → In-app products).
        buildConfigField("String", "REMOVE_ADS_PRODUCT", "\"" + (prop("billing.removeAdsId") ?: "remove_ads") + "\"")
        // Coin packs (consumable in-app products) and VIP (a monthly subscription), created in Play Console.
        // Kept cheap on purpose: ₹10 each, Play's lowest price in India.
        buildConfigField("String", "COINS_PACK_PRODUCT", "\"" + (prop("billing.coinsPackId") ?: "coins_pack_10") + "\"")
        buildConfigField("String", "STARTER_PRODUCT", "\"" + (prop("billing.starterId") ?: "starter_bundle_10") + "\"")
        buildConfigField("String", "VIP_PRODUCT", "\"" + (prop("billing.vipId") ?: "vip_monthly") + "\"")
        // Season Gold Pass: a consumable bought once per season (the app remembers which season it unlocked).
        buildConfigField("String", "SEASON_PASS_PRODUCT", "\"" + (prop("billing.seasonPassId") ?: "season_pass_10") + "\"")
    }

    // Release signing: a stable keystore keeps the SHA-1 fixed, which Google and phone sign-in depend on.
    // Provide it via RELEASE_KEYSTORE / RELEASE_KEYSTORE_PASSWORD / RELEASE_KEY_ALIAS (see FIREBASE_SETUP.md).
    val releaseKeystore = System.getenv("RELEASE_KEYSTORE")?.let { file(it) }?.takeIf { it.exists() }
    // A release build without the keystore fails, so a debug-signed bundle can never reach Play by accident.
    // -PallowDebugSigning=true lets a local test APK through anyway.
    val allowDebugSigning = prop("allowDebugSigning") == "true"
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
            manifestPlaceholders["admobAppId"] = testAppId
            buildConfigField("String", "ADMOB_REWARDED_ID", "\"$testRewarded\"")
            buildConfigField("String", "ADMOB_INTERSTITIAL_ID", "\"$testInterstitial\"")
            buildConfigField("String", "ADMOB_BANNER_ID", "\"$testBanner\"")
            buildConfigField("String", "ADMOB_APP_OPEN_ID", "\"$testAppOpen\"")
            buildConfigField("boolean", "TEST_ADS", "true")
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            signingConfig = signingConfigs.findByName("release")
                ?: if (allowDebugSigning) signingConfigs.getByName("debug") else null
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
    testOptions {
        unitTests.isIncludeAndroidResources = true
        unitTests.all { test ->
            System.getenv("ROBOLECTRIC_REPO_URL")?.let { test.systemProperty("robolectric.dependency.repo.url", it) }
            test.jvmArgs("-Dhttp.nonProxyHosts=127.0.0.1|localhost")
            // -Pscreenshots renders the main screens to app/build/screenshots (ScreenshotTest).
            if (project.hasProperty("screenshots")) {
                test.systemProperty("screenshots", "true")
                test.systemProperty("screenshotDir", layout.buildDirectory.dir("screenshots").get().asFile.absolutePath)
            }
            // Firebase emulator tests need `firebase emulators:start --only database,auth --project demo-ludo`.
            if (!project.hasProperty("emulatorTests")) test.exclude("**/*EmulatorTest*")
        }
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    lint {
        // Lint runs on every CI build; keep the release check for real errors only.
        checkReleaseBuilds = true
        abortOnError = false
    }
}

// Fail early (instead of producing an unsigned or debug-signed bundle) when the release key is missing.
gradle.taskGraph.whenReady {
    val wantsRelease = allTasks.any { it.project == project && (it.name == "bundleRelease" || it.name == "assembleRelease") }
    val hasKey = System.getenv("RELEASE_KEYSTORE")?.let { file(it).exists() } == true
    if (wantsRelease && !hasKey && prop("allowDebugSigning") != "true") {
        throw GradleException(
            "Release builds need the upload keystore: set RELEASE_KEYSTORE and RELEASE_KEYSTORE_PASSWORD " +
                "(see FIREBASE_SETUP.md), or pass -PallowDebugSigning=true for a local test APK."
        )
    }
}

kotlin {
    compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    // Installs the baseline profile (src/main/baseline-prof.txt) so startup and screens run pre-compiled.
    implementation(libs.androidx.profileinstaller)
    // Reads the invite (room code and who invited) from the Play Store link a new player installed from.
    implementation(libs.installreferrer)
    // Local reminders (free spin, chest, missions) a few times a day at most.
    implementation(libs.androidx.work)
    // Asks happy players for a Play Store rating, in the app (Google decides how often it shows).
    implementation(libs.play.review)
    implementation(libs.androidx.core.splashscreen)
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.auth)
    implementation(libs.firebase.database)
    implementation(libs.firebase.analytics)
    implementation(libs.firebase.appcheck.playintegrity)
    debugImplementation(libs.firebase.appcheck.debug)
    // Crashlytics needs the build ID its Gradle plugin writes, so it is only added with a Firebase config.
    if (hasFirebase) implementation(libs.firebase.crashlytics)
    implementation(libs.androidx.credentials)
    implementation(libs.androidx.credentials.play)
    implementation(libs.googleid)
    implementation(libs.kotlinx.coroutines.play)
    implementation(libs.play.services.ads)
    // AdMob mediation: these networks bid for every ad slot once they're switched on in AdMob → Mediation.
    // Until then they stay idle (AdMob alone fills the ads).
    implementation(libs.mediation.applovin)
    implementation(libs.mediation.unity)
    implementation(libs.unity.ads)
    implementation(libs.ump)
    implementation(libs.billing)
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
    testImplementation("org.robolectric:robolectric:4.18.1")
    testImplementation("androidx.test:core:1.7.0")
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}
