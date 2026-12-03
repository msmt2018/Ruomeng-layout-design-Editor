plugins {
    id("ruomeng.android.compose.library")
}

android {
    namespace = "com.zerostudio.designer.ui"

    sourceSets.getByName("main").assets.srcDir("../designer/artwork/resources")
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui.tooling.preview)

    // Keep Layoutlib artifacts on the local JVM test classpath only.
    // Android runtime XML rendering is performed by the platform LayoutInflater.
    testImplementation(libs.android.tools.layoutlib)
    testImplementation(libs.android.tools.layoutlib.api)
    testImplementation(libs.android.tools.layoutlib.resources)
    testImplementation(libs.android.tools.layoutlib.runtime)

    debugImplementation(libs.androidx.compose.ui.tooling)

    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
