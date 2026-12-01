plugins {
    id("ruomeng.android.library")
}

android {
    namespace = "com.intellij.xml.syntax"

    compileSdk {
        version = release(37) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        minSdk = 26
        consumerProguardFiles("consumer-rules.pro")
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
}

dependencies {
    api(libs.intellij.platform.syntax)
    api(libs.intellij.platform.syntax.util)
    implementation(libs.intellij.platform.util.multiplatform)
    api(libs.jetbrains.annotations)

    testImplementation(libs.junit)
}
