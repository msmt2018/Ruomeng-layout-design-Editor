pluginManagement {
    repositories { google(); mavenCentral(); gradlePluginPortal() }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories { google(); mavenCentral() }
}
rootProject.name = "RuomengLayoutDesigner"
include(
    ":app",
    ":core:common", ":core:geometry", ":core:xml:document", ":core:xml:parser",
    ":core:xml:model", ":core:transaction",
    ":layoutlib:api", ":layoutlib:runtime",
    ":platform:android", ":platform:graphics",
    ":designer:scene", ":designer:interaction", ":designer:surface",
    ":editor:xml", ":ui:theme", ":ui:editor",
    ":source:xml:dom-impl",
    ":source:xml:dom-openapi",
    ":source:xml:dom-tests",
    ":source:xml:emmet",
    ":source:xml:impl",
    ":source:xml:langInjection",
    ":source:xml:plugin",
    ":source:xml:relaxng",
    ":source:xml:testFramework",
    ":source:xml:tests",
    ":source:xml:vcs",
    ":source:xml:xml-analysis-api",
    ":source:xml:xml-analysis-impl",
    ":source:xml:xml-parser",
    ":source:xml:xml-psi-api",
    ":source:xml:xml-psi-impl",
    ":source:xml:xml-structure-view-api",
    ":source:xml:xml-structure-view-impl",
    ":source:xml:xml-syntax",
    ":source:xml:xml-ui-common",
    ":source:xml:xmlbeans",
    ":source:xml:emmet:backend",
    ":source:xml:emmet:frontend",
    ":source:xml:emmet:shared",
    ":source:xml:langInjection:xpath",
    ":source:xml:relaxng:lib"
)
