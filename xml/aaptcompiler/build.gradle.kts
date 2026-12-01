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
    api(libs.android.tools.common)
    api(libs.android.tools.layoutlib.api)
    api(libs.protobuf.java)
    api(libs.protobuf.kotlin)

    implementation(libs.guava)
    implementation(libs.stax.api)
    runtimeOnly(libs.woodstox.core)

    testImplementation(libs.junit)
    testImplementation(libs.kotlin.test.junit)
    testImplementation(libs.truth)
    testImplementation(libs.android.tools.testutils)
}

protobuf {
    protoc {
        artifact = "com.google.protobuf:protoc:4.31.1"
    }

    generateProtoTasks {
        all().configureEach {
            // Generate the complete Java message API used by AAPT compiler and
            // Kotlin DSL wrappers from the same checked-in schemas.
            builtins {
                create("java")
                create("kotlin")
            }
        }
    }
}

// Register the Kotlin-generated files on each Android variant. The protobuf
// plugin separately registers the generated Java sources.
androidComponents {
    onVariants(selector().all()) { variant ->
        protobuf.generateProtoTasks.ofVariant(variant.name).configureEach { protoTask ->
            val protoTaskProvider = tasks.named(
                protoTask.name,
                com.google.protobuf.gradle.GenerateProtoTask::class.java
            )
            variant.sources.java?.addGeneratedSourceDirectory(protoTaskProvider) { task ->
                task.outputBaseDirProperty
            }
        }
    }
}
