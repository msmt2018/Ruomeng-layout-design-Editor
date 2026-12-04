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

    defaultConfig {
        // The instrumentation APK contains the Compose UI runtime and its
        // transitive AndroidX dependencies. Keep its DEX output multidex-capable
        // instead of failing when the test runtime exceeds the 64K reference limit.
        multiDexEnabled = true
    }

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
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.kotlinx.coroutines.core)

    debugImplementation(libs.androidx.compose.ui.tooling)

    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    // The AndroidX extension JUnit API does not guarantee the runner is present
    // on the instrumentation APK runtime classpath. AGP launches this class
    // from the test APK, so declare it explicitly.
    androidTestImplementation("androidx.test:runner:1.7.0")
    androidTestImplementation(libs.androidx.test.ext.junit)
}
