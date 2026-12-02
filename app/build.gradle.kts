plugins {
    id("ruomeng.android.application")
}

dependencies {
    // The app is only the Android lifecycle host for the independent editor UI.
    implementation(project(":designer-ui"))
    implementation(libs.androidx.activity.compose)

    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.espresso.core)
}
