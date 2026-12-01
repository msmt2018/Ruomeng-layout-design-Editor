import com.google.protobuf.gradle.*

plugins {
    id("ruomeng.android.library")
    alias(libs.plugins.protobuf)
}

android {
    namespace = "com.android.aaptcompiler"

    defaultConfig {
        // java.nio.file is used by the resource compiler and is available from API 26.
        minSdk = 26
    }
}

protobuf {
    // The five upstream AAPT2 schemas are already preserved in src/main/proto.
    // Generate their Java message classes here instead of depending on an absent
    // Bazel-only :aapt2-proto project.
    protoc {
        artifact = "com.google.protobuf:protoc:4.31.1"
    }

    generateProtoTasks {
        all().forEach { task ->
            task.builtins {
                id("java") {}
            }
        }
    }
}

dependencies {
    // Android tools APIs consumed by the original AAPT compiler implementation.
    api(libs.android.tools.common)
    api(libs.android.tools.layoutlib.api)

    // Proto messages generated from src/main/proto.
    api(libs.protobuf.java)

    implementation(libs.guava)

    // Android does not provide javax.xml.stream. Keep the StAX API on the
    // compile classpath and package Woodstox as the runtime implementation.
    implementation(libs.stax.api)
    runtimeOnly(libs.woodstox.core)

    testImplementation(libs.junit)
    testImplementation(libs.kotlin.test.junit)
    testImplementation(libs.truth)
    testImplementation(libs.android.tools.testutils)
}
