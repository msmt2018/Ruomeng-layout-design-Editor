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
            java.setSrcDirs(listOf("src/main/java"))
            kotlin.setSrcDirs(listOf("src/main/kotlin"))
            resources.setSrcDirs(listOf("resources", "src/main/resources"))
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
