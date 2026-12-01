plugins {
    id("ruomeng.android.library")
}

android {
    namespace = "com.android.ide.common.rendering.api"

    defaultConfig {
        minSdk = 26
    }

    // The upstream tools.layoutlib-api target is Java 17 bytecode.
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    // These are the public production dependencies of the upstream portable
    // tools.layoutlib-api target. Keep IntelliJ SDK dependencies out.
    api(libs.android.tools.annotations)
    api(libs.android.tools.common)
    api(libs.kxml2)
    api(libs.jetbrains.annotations)
}
