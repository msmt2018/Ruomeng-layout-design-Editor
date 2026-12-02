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
            java.setSrcDirs(listOf("src/main/java", "gen"))
            kotlin.setSrcDirs(listOf("src/main/kotlin", "gen"))
            resources.setSrcDirs(listOf("resources", "src/main/resources"))
        }
    }
}

dependencies {
    api(project(":syntax-i18n"))
    api(libs.intellij.platform.syntax)
    api(libs.intellij.platform.syntax.util)
    api(libs.intellij.platform.util.multiplatform)
    api(libs.jetbrains.annotations)
}
