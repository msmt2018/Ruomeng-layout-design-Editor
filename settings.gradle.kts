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
            content {
                includeGroup("xml-resolver")
            }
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
    ":test:layoutlib-design-surface-demo",
    ":aaptcompiler",
    ":xml-syntax",
    ":xml-parser",
    ":xml-psi-api",
    ":xml-analysis-api",
    ":xml-structure-view-api",
    ":xml-psi-impl",
    ":xml-dom-openapi",
    ":syntax-i18n",
    ":layoutlib-api",
    ":layoutlib-extensions",
    ":layoutlib-renderer-host",
    ":core:androidfw",
)

project(":aaptcompiler").projectDir = file("xml/aaptcompiler")
project(":xml-syntax").projectDir = file("xml/xml-syntax")
project(":syntax-i18n").projectDir = file("core/syntax-i18n")

project(":xml-parser").projectDir = file("xml/xml-parser")
project(":xml-psi-api").projectDir = file("xml/xml-psi-api")
project(":xml-analysis-api").projectDir = file("xml/xml-analysis-api")

project(":xml-structure-view-api").projectDir = file("xml/xml-structure-view-api")

project(":xml-psi-impl").projectDir = file("xml/xml-psi-impl")

project(":xml-dom-openapi").projectDir = file("xml/dom-openapi")

project(":layoutlib-api").projectDir = file("source/layoutlib-api")

project(":layoutlib-extensions").projectDir = file("source/layoutlib-extensions")

project(":core:androidfw").projectDir = file("core/androidfw")
