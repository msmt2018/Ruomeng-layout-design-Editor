plugins {
    id("ruomeng.android.compose.library")
}

android {
    namespace = "com.zerostudio.designer.ui"
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui.tooling.preview)

    // Desktop/JVM Layoutlib artifacts under Android-process compatibility test.
    implementation(libs.android.tools.layoutlib)
    implementation(libs.android.tools.layoutlib.api)
    implementation(libs.android.tools.layoutlib.resources)
    implementation(libs.android.tools.layoutlib.runtime)

    debugImplementation(libs.androidx.compose.ui.tooling)

    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
