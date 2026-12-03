plugins {
    id("ruomeng.android.compose.library")
}

android {
    namespace = "com.zerostudio.designer.ui"
}

val layoutlibHostArtifacts by configurations.creating {
    isCanBeConsumed = false
    isCanBeResolved = true
    exclude(group = "com.google.errorprone", module = "error_prone_annotations")
}

val sanitizeLayoutlibForAndroidDex by tasks.registering(Zip::class) {
    val hostLayoutlib = layoutlibHostArtifacts.filter { it.name == "layoutlib-17.0.4.jar" }
    from({ zipTree(hostLayoutlib.singleFile) }) {
        // The published fat JAR embeds desktop Error Prone annotations and multi-release
        // metadata that trigger duplicate-class/D8 failures in an Android APK build.
        exclude("com/google/errorprone/annotations/**")
        exclude("META-INF/versions/**")
        exclude("module-info.class")
    }
    archiveFileName.set("layoutlib-17.0.4-android.jar")
    destinationDirectory.set(layout.buildDirectory.dir("intermediates/layoutlib"))
}

dependencies {
    layoutlibHostArtifacts(libs.android.tools.layoutlib)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.kxml2)

    // The four published Layoutlib artifacts under test.
    // Keep the host artifact's transitives, but use a dex-cleaned copy of the fat JAR.
    implementation(layoutlibHostArtifacts.filter { it.name != "layoutlib-17.0.4.jar" })
    implementation(files(sanitizeLayoutlibForAndroidDex))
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
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
