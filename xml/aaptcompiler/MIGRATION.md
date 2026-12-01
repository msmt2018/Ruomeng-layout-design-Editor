# AAPT compiler Android Library migration

The module remains at `xml/aaptcompiler`; the original XML source tree and all five checked-in AAPT2 schema files remain unchanged.

## Android Gradle module

- The module applies the repository's `ruomeng.android.library` convention and the Google Protobuf Gradle plugin.
- The Android library compiles the original Kotlin and Java production sources, retaining the upstream package names.
- API 26 is the minimum because the resource compiler uses `java.nio.file`.
- Android Tools common and Layoutlib API remain explicit source dependencies.
- Protobuf messages are generated locally from the checked-in schemas. The precompiled `aapt2-proto` artifact is intentionally not used, avoiding schema/version drift between the compiler sources and generated messages.

## Proto generation

- Schema root: `src/main/proto-schemas`.
- The root contains `ApkInfo.proto`, `ResourceMetadata.proto`, and the AAPT2 `Configuration.proto`, `Resources.proto`, and `ResourcesInternal.proto` schemas.
- Their existing import paths are resolved relative to that schema root; imported AAPT2 schema files are compiled together.
- Protoc is pinned to the same version as the protobuf runtime.
- Every Android variant generates both full Java message classes and Kotlin DSL wrappers. Java output is wired by the protobuf plugin; Kotlin output is registered with the matching Android variant and its Kotlin compilation depends on the corresponding proto generation task.
- Generated sources stay under the module build directory and are not checked into the source tree.
- Runtime dependencies include `protobuf-java` and `protobuf-kotlin`.

## Verification

Run:

```bash
./gradlew :aaptcompiler:generateDebugProto
./gradlew :aaptcompiler:assembleDebug
./gradlew :aaptcompiler:assembleRelease
```

The build must compile the generated Java and Kotlin outputs together with the complete original production source. Do not replace the schema-generated message API with handwritten or empty classes.
