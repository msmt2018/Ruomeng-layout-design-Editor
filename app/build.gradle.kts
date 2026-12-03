plugins {
    id("ruomeng.android.application")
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

    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.espresso.core)
}
