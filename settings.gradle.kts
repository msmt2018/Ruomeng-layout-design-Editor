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
    }
}

rootProject.name = "RuomengLayoutDesigner"

include(
    ":app",
    ":core:common",
    ":core:geometry",
    ":core:xml:document",
    ":core:xml:parser",
    ":core:xml:model",
    ":core:transaction",
    ":layoutlib:api",
    ":layoutlib:runtime",
    ":platform:android",
    ":platform:graphics",
    ":designer:scene",
    ":designer:interaction",
    ":designer:surface",
    ":editor:xml",
    ":ui:theme",
    ":ui:editor"
)
