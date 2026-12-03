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
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.kxml2)

    // The four published Layoutlib artifacts under test.
    implementation(libs.android.tools.layoutlib) {
        // layoutlib embeds these annotations; avoid packaging the transitive copy twice.
        exclude(group = "com.google.errorprone", module = "error_prone_annotations")
    }
    implementation(libs.android.tools.layoutlib.api) {
        // layoutlib embeds these annotations; avoid packaging the transitive copy twice.
        exclude(group = "com.google.errorprone", module = "error_prone_annotations")
    }
    implementation(libs.android.tools.layoutlib.resources) {
        // layoutlib embeds these annotations; avoid packaging the transitive copy twice.
        exclude(group = "com.google.errorprone", module = "error_prone_annotations")
    }
    implementation(libs.android.tools.layoutlib.runtime) {
        // layoutlib embeds these annotations; avoid packaging the transitive copy twice.
        exclude(group = "com.google.errorprone", module = "error_prone_annotations")
    }
    implementation(libs.android.tools.sdk.common) {
        // layoutlib embeds these annotations; avoid packaging the transitive copy twice.
        exclude(group = "com.google.errorprone", module = "error_prone_annotations")
    }

    debugImplementation(libs.androidx.compose.ui.tooling)

    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
