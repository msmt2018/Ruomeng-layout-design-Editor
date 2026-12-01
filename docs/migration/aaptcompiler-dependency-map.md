# AAPT compiler Android Library dependency map

The migrated module is located at `xml/aaptcompiler` and is included in Gradle as `:aaptcompiler`. The original source tree, package names, tests, NOTICE and lint baselines remain in place.

## Source and generated code

The module retains five upstream AAPT2 protobuf schema snapshots under `src/main/proto-schemas`:

- `ApkInfo.proto`
- `Configuration.proto`
- `ResourceMetadata.proto`
- `Resources.proto`
- `ResourcesInternal.proto`

These snapshots are not compiled directly. The source BUILD target depends on the generated AAPT2 protobuf library, so the Android module uses that same published artifact rather than generating messages from a potentially mismatched copy of the framework schemas.

## Compile and runtime dependencies

| Dependency | Artifact | Purpose |
| --- | --- | --- |
| Android tools common | `com.android.tools:common:32.6.0-alpha07` | Resource types, pseudolocalizer, XML hardening and common utilities |
| Layoutlib API | `com.android.tools.layoutlib:layoutlib-api:32.6.0-alpha07` | Upstream AAPT compiler API dependency |
| AAPT2 protobuf | `com.android.tools.build:aapt2-proto:9.6.0-alpha07-16953823` | Generated `com.android.aapt` message classes, including current SDK minor-version fields |
| Protobuf runtime | `com.google.protobuf:protobuf-java:4.31.1` | Generated AAPT2 message serialization |
| Guava | `com.google.guava:guava:33.4.0-android` | Upstream collection/util APIs |
| StAX API | `javax.xml.stream:stax-api:1.0-2` | Compile-time `javax.xml.stream` contracts |
| StAX implementation | `com.fasterxml.woodstox:woodstox-core:7.1.0` | Runtime XML stream reader implementation on Android |

Android tools artifacts use the 32.6.0-alpha07 release line, which includes the common APIs required by the current AAPT compiler sources. The AAPT2 protobuf artifact is pinned to the corresponding 9.5.0 build.

## Android constraints

- `minSdk = 26` is set because the source uses `java.nio.file`.
- Android does not expose `javax.xml.stream` in its platform API surface. StAX is supplied as a packaged runtime dependency rather than relying on the host JDK.
- The module is a standard `com.android.library` project and builds an AAR. It is not yet added to the application dependency graph; APK integration and Android runtime smoke testing follow once the library build is green and the next XML module migration is coordinated.

## Verification

Run:

```bash
./gradlew --configure-on-demand :aaptcompiler:assembleDebug
./gradlew --configure-on-demand :aaptcompiler:testDebugUnitTest
```

Do not remove source or tests to make either task pass.
