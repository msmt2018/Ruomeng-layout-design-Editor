pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        maven { url = uri("https://cache-redirector.jetbrains.com/intellij-dependencies") }
    }
}

includeBuild("build-logic")

rootProject.name = "Ruomeng-layout-design-Editor"
include(":app", ":xml-psi-codegen", ":layoutlib-api", ":androidfw")
