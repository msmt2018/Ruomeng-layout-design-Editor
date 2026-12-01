plugins {
    id("org.gradle.kotlin.kotlin-dsl") version "6.7.13"
}

repositories {
    google()
    mavenCentral()
    gradlePluginPortal()
}

dependencies {
    implementation("com.android.tools.build:gradle:9.3.1")
    implementation("org.jetbrains.kotlin.plugin.compose:org.jetbrains.kotlin.plugin.compose.gradle.plugin:2.4.21")
    implementation("org.jetbrains.intellij.platform.grammarkit:org.jetbrains.intellij.platform.grammarkit.gradle.plugin:2.20.1")
}
