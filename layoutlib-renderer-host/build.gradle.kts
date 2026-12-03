plugins {
    id("org.jetbrains.kotlin.jvm")
}

group = "com.zerostudio.designer"
version = "0.1.0-SNAPSHOT"

kotlin {
    jvmToolchain(17)
}

dependencies {
    // Layoutlib is a host-JVM renderer. Keep these dependencies out of Android modules.
    implementation(libs.android.tools.layoutlib.api)
    runtimeOnly(libs.android.tools.layoutlib)
    runtimeOnly(libs.android.tools.layoutlib.runtime)
    runtimeOnly(libs.android.tools.layoutlib.resources)

    testImplementation(libs.junit)
}

tasks.test {
    useJUnit()
}
