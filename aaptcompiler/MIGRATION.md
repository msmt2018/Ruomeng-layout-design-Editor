# aaptcompiler migration audit

This root module contains the 62-file AAPT compiler source snapshot previously staged under `xml/aaptcompiler/`. It is now located at `aaptcompiler/`, separate from the XML PSI source tree. The upstream build files and packages are retained.

## Upstream compile dependencies

The source Gradle/Bazel definitions identify these required dependencies:
- `aapt2-proto` (generated `com.android.aapt.*` protobuf models and serialization)
- `tools.common` (including `FileUtils`, resource types and shared Android tool APIs)
- `layoutlib-api`
- Guava
- protobuf-java
- Kotlin stdlib

The current repository does not yet contain complete root modules for `aapt2-proto` or `tools.common`. `layoutlib-api` exists only in the original `source/layoutlib-api` tree and is not yet a root Gradle module. Do not add this module to settings until these real dependencies are available.

## Android compatibility findings

The production source uses `javax.xml.stream` StAX types in `XmlProcessor.kt`, `TableExtractor.kt`, `XmlUtil.kt` and `BlameLogger.kt`. Android SDK/API and runtime availability must be verified explicitly. If the target Android runtime does not provide the required StAX APIs, either package a compatible StAX implementation or port the event processing to an Android-supported XML pull parser while preserving namespace, location, event ordering, entity and error semantics. Do not silently remove XML processing or replace it with a stub.

The upstream module uses the legacy Android tools Java-library/Kotlin build plugins, not this repository's standalone AGP convention. Conversion must preserve all production sources and tests and account for protobuf generation, XML parser behavior and the complete resource compiler feature set.

## Migration status

- [x] Preserve the source snapshot, original package `com.android.aaptcompiler`, build metadata and NOTICE.
- [ ] Retrieve/migrate the exact AAPT2 proto schemas and generated source pipeline.
- [ ] Migrate the complete `tools.common` API surface used by the compiler.
- [ ] Migrate or verify a compatible `layoutlib-api` dependency.
- [ ] Resolve StAX availability and validate XML parsing behavior on Android.
- [ ] Convert to an Android Gradle library and compile the complete source set.
- [ ] Run resource compilation tests and package the compiler into an APK for Android Runtime testing.

An Android Library compile alone is not proof that the compiler's XML/protobuf/resource pipeline works in an APK.
