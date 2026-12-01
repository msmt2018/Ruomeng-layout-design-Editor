# AAPT compiler Android Library dependency map

The migrated module is located at `xml/aaptcompiler` and is included in Gradle as `:aaptcompiler`. The original source tree, package names, tests, NOTICE and lint baselines remain in place.

## Source and generated code

The module contains five upstream AAPT2 protobuf schemas under `src/main/proto`:

- `ApkInfo.proto`
- `Configuration.proto`
- `ResourceMetadata.proto`
- `Resources.proto`
- `ResourcesInternal.proto`

The Gradle Protobuf plugin generates the corresponding Java messages from these checked-in schemas. This avoids a separate Bazel-only `:aapt2-proto` project and does not replace generated message types with placeholders.

## Compile and runtime dependencies

| Dependency | Artifact | Purpose |
| --- | --- | --- |
| Android tools common | `com.android.tools:common:32.3.1` | `FileUtils`, resource types, visibility and `ILogger` |
| Layoutlib API | `com.android.tools.layoutlib:layoutlib-api:32.3.1` | Upstream AAPT compiler API dependency |
| Protobuf runtime | `com.google.protobuf:protobuf-java:4.31.1` | Generated AAPT2 message classes and serialization |
| Protobuf compiler | `com.google.protobuf:protoc:4.31.1` | Reproducible proto source generation |
| Guava | `com.google.guava:guava:33.4.0-android` | Upstream collection/util APIs |
| StAX API | `javax.xml.stream:stax-api:1.0-2` | Compile-time `javax.xml.stream` contracts |
| StAX implementation | `com.fasterxml.woodstox:woodstox-core:7.1.0` | Runtime XML stream reader implementation on Android |

The protobuf Gradle plugin is pinned to 0.10.0 because its release notes explicitly add compatibility for Android Gradle Plugin 9. The Android tools artifacts use the same 32.3.1 release line already declared in the root version catalog.

## Android constraints

- `minSdk = 26` is set because the source uses `java.nio.file`.
- Android does not expose `javax.xml.stream` in its platform API surface. StAX is therefore supplied as a packaged runtime dependency rather than relying on the host JDK.
- The module is a standard `com.android.library` project and builds an AAR. It is not yet added to the application dependency graph; APK integration and Android runtime smoke testing follow once the library build is green and the next XML module migration is coordinated.

## Verification

Run:

```bash
./gradlew --configure-on-demand :aaptcompiler:assembleDebug
./gradlew --configure-on-demand :aaptcompiler:testDebugUnitTest
```

The first command compiles all production Kotlin/Java sources and generated protobuf sources. The second verifies the preserved tests and their test-only Android tools dependencies. Do not remove source or tests to make either task pass.
