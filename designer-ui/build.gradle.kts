plugins {
    id("ruomeng.android.compose.library")
}

android {
    namespace = "com.zerostudio.designer.ui"
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui.tooling.preview)

    // Android XML parsing, PSI, analysis and structure-view layers.
    implementation(project(":aaptcompiler"))
    implementation(project(":xml-syntax"))
    implementation(project(":xml-parser"))
    implementation(project(":xml-psi-api"))
    implementation(project(":xml-analysis-api"))
    implementation(project(":xml-structure-view-api"))
    implementation(project(":xml-psi-impl"))
    implementation(project(":xml-dom-openapi"))
    implementation(project(":syntax-i18n"))

    // Migrated Layoutlib API and platform-independent extensions.
    implementation(project(":layoutlib-api"))
    implementation(project(":layoutlib-extensions"))

    // Android framework compatibility layer used by the editor runtime.
    implementation(project(":core:androidfw"))

    debugImplementation(libs.androidx.compose.ui.tooling)

    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
