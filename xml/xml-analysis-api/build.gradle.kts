plugins {
    id("ruomeng.android.library")
}

android {
    namespace = "com.intellij.xml.analysis"

    defaultConfig {
        minSdk = 23
    }

    sourceSets {
        getByName("main") {
            java.setSrcDirs(listOf("src", "gen"))
            resources.setSrcDirs(listOf("resources"))
        }
    }
}

dependencies {
    api(project(":xml-psi-api"))

    api(libs.intellij.platform.analysis)
    api(libs.intellij.platform.core)
    api(libs.intellij.platform.extensions)
    api(libs.intellij.platform.util)
    api(libs.intellij.platform.util.multiplatform)
    api(libs.intellij.platform.util.base)
    api(libs.jetbrains.annotations)
}
