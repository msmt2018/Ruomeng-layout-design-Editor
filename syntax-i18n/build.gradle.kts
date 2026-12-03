plugins {
    id("ruomeng.android.library")
}

android {
    namespace = "com.intellij.platform.syntax.i18n"

    defaultConfig {
        minSdk = 23
    }
}

dependencies {
    api(libs.jetbrains.annotations)
}
