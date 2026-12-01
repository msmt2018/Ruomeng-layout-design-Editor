plugins {
    id("ruomeng.android.library")
}

android {
    namespace = "com.android.aaptcompiler"

    defaultConfig {
        // java.nio.file is used by the resource compiler and is available from API 26.
        minSdk = 26
    }
}

dependencies {
    // Match the current Android Studio source APIs, including Pseudolocalizer and XML hardening.
    api(libs.android.tools.common)
    api(libs.android.tools.layoutlib.api)

    // Same generated AAPT2 protobuf library used by the upstream Bazel target.
    api(libs.android.tools.aapt2.proto)
    api(libs.protobuf.java)

    implementation(libs.guava)

    // Android does not provide javax.xml.stream. Package a StAX implementation for Android.
    implementation(libs.stax.api)
    runtimeOnly(libs.woodstox.core)

    testImplementation(libs.junit)
    testImplementation(libs.kotlin.test.junit)
    testImplementation(libs.truth)
    testImplementation(libs.android.tools.testutils)
}
