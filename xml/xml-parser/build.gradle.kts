plugins {
    id("ruomeng.android.library")
}

android {
    namespace = "com.intellij.xml.parser"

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
    api(project(":xml-syntax"))

    api(libs.intellij.platform.core)
    implementation(libs.intellij.platform.core.impl)
    api(libs.intellij.platform.util)
    api(libs.intellij.platform.util.base)
    api(libs.intellij.platform.util.multiplatform)
    api(libs.intellij.platform.editor.ui.api)
    api(libs.intellij.platform.syntax)
    api(libs.intellij.platform.syntax.psi)
    api(libs.intellij.platform.syntax.util)
    api(libs.jetbrains.annotations)
}
