plugins {
    `java-library`
}

group = "com.android.tools.layoutlib"
version = providers.gradleProperty("layoutlibLoaderVersion")
    .orElse("0.1.0-SNAPSHOT")
    .get()

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(17)
    }
    withSourcesJar()
}

val androidToolsVersion = libs.versions.android.tools.get()

dependencies {
    api(project(":layoutlib-api"))

    implementation(libs.android.tools.annotations)
    implementation("com.android.tools:common:$"+"{androidToolsVersion}")
    implementation("com.android.tools:sdk-common:$"+"{androidToolsVersion}")
    implementation("com.android.tools:sdklib:$"+"{androidToolsVersion}")
    implementation("com.android.tools:environment-services:$"+"{androidToolsVersion}")
    compileOnly(libs.jetbrains.annotations)
}

tasks.withType<JavaCompile>().configureEach {
    options.release = 17
}
