# Ruomeng Layout Designer

Android-native migration of Android Studio Layout Designer.

## Pinned build toolchain

- JDK 21
- Gradle Wrapper 9.7.0
- Android Gradle Plugin 9.3.1
- Kotlin 2.4.21
- Compose BOM 2026.11.01
- compileSdk / targetSdk 36; minSdk 26

Kotlin 2.4.21 is fully supported with Gradle through 9.7.0 and AGP through 9.3.1 according to the Kotlin Gradle compatibility matrix. All plugin and library versions are pinned in `gradle/libs.versions.toml`.

## Module boundaries

- `app`: Android application.
- `core/*`: platform-neutral document, XML, geometry and transaction foundations.
- `layoutlib/*`: rendering contracts and Android runtime integration.
- `designer/*`: Scene, semantic interaction and Compose Surface.
- `editor/*`: XML editor integration.
- `platform/*`: Android runtime and graphics adapters.
- `ui/*`: Material 3 theme and editor workspace.

The root Gradle DSL applies the correct JVM or Android Library plugin and wires module dependencies centrally. Core JVM modules target Java 17 bytecode while using the JDK 21 toolchain, preserving Android runtime compatibility.

## Surface rendering invariant

The Surface displays only pixels returned by the real Layoutlib render pipeline. It must not synthesize previews from static screenshots or fake View trees. Until a real render frame exists, the canvas shows an explicit empty state.

## Build

```bash
./gradlew clean testDebugUnitTest lintDebug assembleDebug
```

APK output: `app/build/outputs/apk/`.
