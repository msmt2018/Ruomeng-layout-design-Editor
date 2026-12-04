plugins {
    id("ruomeng.android.compose.library")
}

val deviceArtAssetsDirectory = layout.buildDirectory.dir("generated/device-art-assets")
val copyDeviceArtAssets by tasks.registering(Sync::class) {
    from("../designer/artwork/resources/device-art-resources") {
        include(
            "pixel_9_pro_fold/**",
            "pixel_tablet/**",
            "tv_4k/**"
        )
    }
    into(deviceArtAssetsDirectory)
}

android {
    namespace = "com.zerostudio.designer.ui"

    sourceSets {
        getByName("main") {
            assets.srcDir(deviceArtAssetsDirectory.get().asFile)
        }
    }
}

tasks.named("preBuild").configure {
    dependsOn(copyDeviceArtAssets)
}

dependencies {
    // Keep all Layoutlib host artifacts in an isolated configuration so every JAR can be
    // normalized before AGP/D8 sees it. Do not put raw host JARs on the Android classpath.
    layoutlibHostArtifacts(libs.android.tools.layoutlib)
    layoutlibHostArtifacts(libs.android.tools.layoutlib.api)
    layoutlibHostArtifacts(libs.android.tools.layoutlib.resources)
    layoutlibHostArtifacts(libs.android.tools.layoutlib.runtime)
    layoutlibHostArtifacts(libs.android.tools.sdk.common)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.kxml2)

    debugImplementation(libs.androidx.compose.ui.tooling)

    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.test.ext.junit)
}
