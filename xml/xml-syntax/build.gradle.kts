plugins {
    id("ruomeng.android.library")
}

android {
    namespace = "com.intellij.xml.syntax"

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
    api(project(":syntax-i18n"))
    // Syntax parser and lexer APIs are portable IntelliJ Platform modules published by JetBrains.
    api(libs.intellij.platform.syntax)
    api(libs.intellij.platform.syntax.util)
    api(libs.intellij.platform.util.multiplatform)
    api(libs.jetbrains.annotations)
}
