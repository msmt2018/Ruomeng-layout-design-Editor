# Ruomeng-layout-design-Editor

A self-developed real-time preview visual layout editor for Android.

## Build foundation

The repository is being prepared as an Android Gradle project using Kotlin DSL and Jetpack Compose Material 3.

| Component | Version |
| --- | --- |
| JDK | 21 |
| Gradle Wrapper | 9.7.0 |
| Android Gradle Plugin | 9.3.1 |
| Kotlin | 2.4.21 |
| Compile / Target SDK | 37 |

The root project includes an isolated `build-logic` included build with Android application, Android library, and Compose library conventions. The initial `:app` module is intentionally a minimal Compose APK used to verify the toolchain and packaging path; it is not the migrated Designer implementation. The wrapper launchers materialize the official wrapper JAR from its base64 payload on first use and verify its SHA-256 before starting Gradle.

### Build a debug APK

On macOS/Linux:

```bash
sh ./gradlew :app:assembleDebug
```

On Windows:

```bat
gradlew.bat :app:assembleDebug
```

The generated APK is:

```
app/build/outputs/apk/debug/app-debug.apk
```

GitHub Actions runs the same APK assembly task on pushes and pull requests and publishes the debug APK as a workflow artifact.

## Migration constraints

- Original Android Studio source trees are kept read-only; migrated modules are copied into the repository root before Android Gradle conversion.
- Preserve upstream packages, class names, resource names, and core implementations.
- Do not replace unported implementations with stubs or exclude core source to make a module compile.
- Gradually isolate IntelliJ PSI, `VirtualFile`, and `Project` dependencies behind Android compatibility adapters or abstractions; do not fake their semantics.
- Keep Layoutlib's independently runnable core free of IntelliJ Platform coupling.
- Validate each migrated module's Android Gradle Plugin compatibility, Java/Kotlin sources, resources, and transitive dependencies.
- Treat Layoutlib Android Runtime compatibility as a separate gate: explicitly investigate AWT/Swing, desktop JVM class loading, native libraries, and Android Framework integration. Android Library compilation alone is not proof of runtime compatibility.
- Final acceptance requires building and inspecting an APK containing the migrated runtime path, not merely compiling individual library modules.

## Planned migration layers

1. **Foundation parsing and resources:** `androidfw`, `xml`, `aaptcompiler`, `resource-repository`, `repository`, `sdk-common`, `sdklib`, `render-resources`.
2. **Layoutlib rendering:** `layoutlib-api`, `layoutlib-extensions`, `layoutlib`, `layoutlib-loader`, `rendering`.
3. **Device resources and skins:** `artwork`, `device-art-resources`, `resources`.
4. **Designer framework:** `designer`, `layout-ui`, `preview-elements`, `preview-fast-compile`, `preview-designer`.
5. **Wear OS and supporting modules:** `wear-preview-elements`, `wear-designer`, `wear-dwf`, `wear-pairing`, `wear-whs`, `layout-inspector`, `designer-perf-tests`.

The actual module dependency graph and upstream build definitions remain authoritative when determining the precise migration order within each layer.
