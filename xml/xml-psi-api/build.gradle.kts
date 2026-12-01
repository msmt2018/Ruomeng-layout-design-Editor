plugins {
    id("ruomeng.android.library")
}

android {
    namespace = "com.intellij.xml.psi"

    defaultConfig {
        minSdk = 23
    }

    sourceSets {
        getByName("main") {
            java.setSrcDirs(listOf("src", "gen"))
            kotlin.setSrcDirs(listOf("src", "gen"))
            resources.setSrcDirs(listOf("resources"))
        }
    }
}

dependencies {
    api(project(":xml-parser"))

    api(libs.intellij.platform.core)
    api(libs.intellij.platform.project.model)
    api(libs.intellij.platform.analysis)
    api(libs.intellij.platform.util)
    api(libs.intellij.platform.util.multiplatform)
    api(libs.intellij.platform.util.base)
    api(libs.intellij.platform.editor.ui)
    api(libs.kotlinx.collections.immutable)
    api(libs.jetbrains.annotations)
}
