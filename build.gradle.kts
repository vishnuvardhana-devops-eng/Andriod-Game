buildscript {
    // AGP 8.13 bundles an R8 that can't read Kotlin 2.4 metadata ("An error occurred when parsing kotlin metadata").
    // Kotlin 2.4 needs R8 9.1.29 or newer (https://developer.android.com/build/kotlin-support), so pin it here.
    repositories { google() }
    dependencies { classpath("com.android.tools:r8:9.5.34") }
}

plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.google.services) apply false
    alias(libs.plugins.crashlytics) apply false
}
