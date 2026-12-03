plugins {
    `java-library`
}

group = "com.android.tools.layoutlib"
version = providers.gradleProperty("layoutlibApiVersion").orElse("0.1.0-SNAPSHOT").get()

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(17)
    }
    withSourcesJar()
}

dependencies {
    api(libs.android.tools.annotations)
    implementation(libs.android.tools.common)
    implementation(libs.kxml2)
    compileOnly(libs.jetbrains.annotations)

    testImplementation(libs.junit)
    testImplementation(libs.truth)
}

tasks.withType<JavaCompile>().configureEach {
    options.release = 17
}

tasks.test {
    useJUnit()
}
