plugins {
    id("ruomeng.android.library")
}

android {
    namespace = "com.intellij.xml.dom"

    defaultConfig {
        minSdk = 23
    }

    sourceSets {
        getByName("main") {
            // Keep the upstream source tree intact while filtering desktop-only
            // Swing editor widgets out of the Android Java/Kotlin compilation.
            java.srcDir(
                fileTree("src") {
                    exclude(
                        "com/intellij/util/xml/ui/**",
                        "com/intellij/codeInsight/navigation/DomGotoRelatedItem.java",
                    )
                }
            )
            // This provider is part of the DOM API and has no Swing dependency.
            // Keep the adjacent desktop action excluded.
            java.srcDir(
                fileTree("src") {
                    include("com/intellij/util/xml/ui/actions/generate/GenerateDomElementProvider.java")
                }
            )
            kotlin.srcDir(
                fileTree("src") {
                    exclude(
                        "com/intellij/util/xml/ui/**",
                        "com/intellij/codeInsight/navigation/DomGotoRelatedItem.kt",
                    )
                }
            )
            resources.srcDir("resources")
        }
    }
}

val intellijVersion = libs.versions.intellij.platform.get()

dependencies {
    api(project(":xml-psi-api"))
    api(project(":xml-analysis-api"))

    implementation(libs.intellij.platform.analysis)
    implementation(libs.intellij.platform.core)
    implementation(libs.intellij.platform.editor.ui)
    implementation(libs.intellij.platform.project.model)
    implementation(libs.intellij.platform.syntax)
    implementation(libs.intellij.platform.util)
    implementation(libs.intellij.platform.util.base)
    implementation(libs.intellij.platform.util.multiplatform)
    implementation(libs.intellij.platform.extensions)

    implementation("com.jetbrains.intellij.platform:indexing:$intellijVersion")
    implementation("com.jetbrains.intellij.platform:lang:$intellijVersion")
    implementation("com.jetbrains.intellij.platform:ide:$intellijVersion")
    implementation("com.jetbrains.intellij.platform:ide-core:$intellijVersion")
    implementation("com.jetbrains.intellij.java:java-gui-forms-rt:$intellijVersion")
    implementation("com.jetbrains.intellij.platform:util-ui:$intellijVersion")
    implementation("com.jetbrains.intellij.platform:core-ui:$intellijVersion")
    implementation("com.jetbrains.intellij.platform:concurrency:$intellijVersion")
    implementation("it.unimi.dsi:fastutil:8.5.15")

    implementation(libs.jetbrains.annotations)
}
