plugins {
    id("ruomeng.android.library")
}

android {
    namespace = "com.intellij.ide.structureView.xml"

    defaultConfig {
        minSdk = 23
    }

    sourceSets {
        getByName("main") {
            java.setSrcDirs(listOf("src"))
            resources.setSrcDirs(listOf("resources"))
        }
    }
}

dependencies {
    api(project(":xml-psi-api"))

    api(libs.intellij.platform.core)
    api(libs.intellij.platform.editor.ui)
    api(libs.intellij.platform.util)
    api(libs.jetbrains.annotations)
}
