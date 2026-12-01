# sdk-common migration

Exact copy of all 1274 files from `source/sdk-common/`, including production/test sources, resources, Gradle submodule, proto generator inputs, baselines, notices and build metadata. The original source tree remains unchanged.

## Verified upstream dependencies

The SDK Common production target depends on:
- shared analytics
- Android tools common
- Layoutlib API
- sdklib
- builder-model
- SDK Common Gradle submodule
- annotations
- AIA manifest proto generation
- Gson, Guava, protobuf, javax.inject, kxml2, Commons Compress, Bouncy Castle, JAXB and Kotlin stdlib

The IDE-facing IML target additionally depends on IntelliJ SDK/Java and analytics/proto libraries. These must be kept outside the portable Android runtime boundary unless represented by explicit Android-compatible implementations.

## Android migration status

- [x] Copy all 1274 upstream files without modifying package names, resources, proto schemas, tests or build metadata.
- [ ] Resolve common, analytics, builder-model, sdklib and Layoutlib API dependencies.
- [ ] Preserve and port AIA manifest proto generation and Gradle submodule behavior.
- [ ] Split portable SDK data/configuration APIs from IntelliJ/VFS/project integration.
- [ ] Convert to Android Gradle after dependency modules and generated outputs are available.
- [ ] Validate device/build-tools metadata parsing, SDK path/configuration behavior and Android Runtime resource access.

Do not omit source/resource/test directories or replace protobuf and SDK APIs with stubs.
