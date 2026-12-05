plugins {
    id("ruomeng.android.application")
}

// Layoutlib's host dependency graph and AndroidX may both contribute
// com.google.guava:listenablefuture. Guava's Android artifact already contains
// ListenableFuture, so exclude the standalone compatibility artifact from every
// app variant to prevent duplicate classes during D8/AGP validation.
configurations.configureEach {
    exclude(group = "com.google.guava", module = "listenablefuture")
}

android {
    defaultConfig {
        // The Compose designer UI and Android tooling support dependencies exceed
        // the single-dex 64K method-reference limit in the release variant.
        multiDexEnabled = true
    }
}

dependencies {
    // The app is only the Android lifecycle host for the independent editor UI.
    implementation(project(":designer-ui"))
    implementation(libs.androidx.activity.compose)
    // ProfileInstaller.ProfileVerifier references ResolvableFuture at runtime.
    implementation("androidx.concurrent:concurrent-futures:1.3.0")

    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.espresso.core)
}
