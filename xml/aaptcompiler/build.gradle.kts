import org.gradle.kotlin.dsl.withGroovyBuilder

plugins {
    id("ruomeng.android.library")
    id("com.google.protobuf")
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
    api(libs.protobuf.java)
    api(libs.protobuf.kotlin)

    implementation(libs.guava)

    // Android does not provide javax.xml.stream. Package a StAX implementation for Android.
    implementation(libs.stax.api)
    runtimeOnly(libs.woodstox.core)

    testImplementation(libs.junit)
    testImplementation(libs.kotlin.test.junit)
    testImplementation(libs.truth)
    testImplementation(libs.android.tools.testutils)
}

/*
 * Keep the checked-in AAPT2 schemas as the source of truth. The import root is
 * src/main/proto-schemas, matching the framework-relative import statements.
 */
android.sourceSets.getByName("main").withGroovyBuilder {
    "proto" {
        "srcDir"("src/main/proto-schemas")
    }
}

val protobufRuntimeVersion = libs.versions.protobuf

protobuf {
    protoc {
        artifact = "com.google.protobuf:protoc:$protobufRuntimeVersion"
    }

    generateProtoTasks {
        all().configureEach {
            // AAPT2 uses the full Java message API; Kotlin output provides the
            // idiomatic DSL extensions from the same schema revision.
            builtins {
                create("java")
                create("kotlin")
            }
        }
    }
}

// The protobuf Gradle plugin wires Java generated output automatically. Register
// Kotlin generated output on the matching Android variant as well.
android.sourceSets.getByName("debug").java.srcDir(
    layout.buildDirectory.dir("generated/sources/proto/debug/kotlin")
)
android.sourceSets.getByName("release").java.srcDir(
    layout.buildDirectory.dir("generated/sources/proto/release/kotlin")
)

tasks.configureEach {
    when (name) {
        "compileDebugKotlin" -> dependsOn("generateDebugProto")
        "compileReleaseKotlin" -> dependsOn("generateReleaseProto")
    }
}
