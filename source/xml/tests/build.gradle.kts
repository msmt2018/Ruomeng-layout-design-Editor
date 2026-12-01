import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.gradle.api.tasks.compile.JavaCompile

plugins {
    `java-library`
    alias(libs.plugins.kotlin.jvm)
}

group = "com.zerostudio.idea.xml"
version = rootProject.version

java {
    toolchain { languageVersion.set(JavaLanguageVersion.of(21)) }
    withSourcesJar()
}
kotlin { compilerOptions.jvmTarget.set(JvmTarget.JVM_17) }

sourceSets {
    named("main") {
        java.setSrcDirs(listOf("src", "gen"))
        resources.setSrcDirs(listOf("resources"))
    }
    named("test") {
        java.setSrcDirs(listOf("tests", "test", "testSrc", "tests/src"))
        resources.setSrcDirs(listOf("testData", "testResources"))
    }
}
kotlin {
    sourceSets {
        named("main") { kotlin.srcDirs("src", "gen") }
        named("test") { kotlin.srcDirs("tests", "test", "testSrc", "tests/src") }
    }
}

dependencies {
    // Host APIs come from a matching Android Studio / IntelliJ installation.
    compileOnly(fileTree(
        rootProject.providers.gradleProperty("intellijPlatformSdkDir")
            .orElse(rootProject.file("local-libs/intellij-platform").absolutePath).get()
    ) { include("**/*.jar") })
    api("org.jetbrains:annotations:26.0.2")
    api(project(":source:xml:testFramework"))
    api(project(":source:xml:dom-tests"))
    api(project(":source:xml:impl"))
    api(project(":source:xml:emmet"))
    api(project(":source:xml:relaxng"))
    api(project(":source:xml:xmlbeans"))
    api(project(":source:xml:vcs"))
    api(project(":source:xml:xml-analysis-impl"))
    api(project(":source:xml:xml-structure-view-impl"))
    testImplementation(kotlin("test-junit"))
    testImplementation("junit:junit:4.13.2")
}

tasks.withType<JavaCompile>().configureEach { options.release.set(17) }
