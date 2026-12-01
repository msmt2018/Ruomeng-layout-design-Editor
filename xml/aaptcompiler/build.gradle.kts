plugins {
    id("ruomeng.android.library")
    id("com.google.protobuf")
}

android {
    namespace = "com.android.aaptcompiler"

    defaultConfig {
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
            builtins {
                create("java")
                create("kotlin")
            }
        }
    }
}

androidComponents {
    onVariants(selector().all()) { variant ->
        protobuf.generateProtoTasks.ofVariant(variant.name).configureEach {
            val protoTaskProvider = tasks.named(
                name,
                com.google.protobuf.gradle.GenerateProtoTask::class.java
            )
            variant.sources.java?.addGeneratedSourceDirectory(protoTaskProvider) {
                it.outputBaseDirProperty
            }
        }
    }
}
