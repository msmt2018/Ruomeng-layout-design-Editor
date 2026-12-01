# AAPT compiler Android Library migration

The module remains at `xml/aaptcompiler`; all original production sources, tests, NOTICE and lint baselines remain in place.

## Android Gradle module

- Applies the repository's `ruomeng.android.library` convention and Google Protobuf Gradle plugin.
- Compiles the original Kotlin and Java production sources with their upstream package names.
- Targets API 26 or newer because the resource compiler uses `java.nio.file`.
- Keeps Android Tools common and Layoutlib API as explicit source dependencies.
- Does not depend on a precompiled `aapt2-proto` artifact. The compiler's own checked-in schema files are the single source of truth.

## Proto generation

- Standard schema root: `src/main/proto`.
- Includes `ApkInfo.proto`, `ResourceMetadata.proto`, and AAPT2's `Configuration.proto`, `Resources.proto`, and `ResourcesInternal.proto` under the framework-relative import hierarchy.
- Protoc is pinned to protobuf runtime version 4.31.1.
- Every Android variant generates full Java message classes and Kotlin DSL wrappers from the same schemas.
- Generated Java is wired by the protobuf Gradle plugin. Generated Kotlin is registered with the matching Android variant through the Android Components variant source API.
- Generated code stays under the module build directory; no generated source is committed.

Runtime dependencies include `protobuf-java` and `protobuf-kotlin`.

## Verification

```bash
./gradlew :aaptcompiler:generateDebugProto
./gradlew :aaptcompiler:assembleDebug
./gradlew :aaptcompiler:assembleRelease
```

The build must compile generated Java and Kotlin output together with the complete production source. Do not replace generated message classes with handwritten or empty stubs.
