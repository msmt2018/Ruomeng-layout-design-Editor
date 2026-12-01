plugins {
    `java-library`
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

dependencies {
    // This is the upstream desktop/JVM API surface. It intentionally remains
    // a JVM artifact because the original public contracts expose java.awt.
    // Android consumers must use the separately adapted Android API module.
    api(libs.android.tools.annotations)
    api(libs.android.tools.common)
    api(libs.kxml2)
    api(libs.jetbrains.annotations)
}
