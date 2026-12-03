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
        maven {
            url = uri("https://repository.jboss.org/maven2/")
            content { includeGroup("xml-resolver") }
        }
        maven { url = uri("https://www.jetbrains.com/intellij-repository/releases") }
        maven { url = uri("https://cache-redirector.jetbrains.com/intellij-dependencies") }
    }
}

includeBuild("build-logic")

rootProject.name = "Ruomeng-layout-design-Editor"

include(
    ":app",
    ":designer-ui",
    ":layoutlib-api",
    ":layoutlib-extensions",
)

project(":layoutlib-api").projectDir = file("source/layoutlib-api")
project(":layoutlib-extensions").projectDir = file("source/layoutlib-extensions")
