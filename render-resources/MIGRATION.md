# render-resources migration

Exact copy of all 166 files from `source/render-resources/`, preserving the production source, resource assets, test sources/data, build metadata and lint baselines. The original source tree remains unchanged.

## Verified upstream production dependencies

The tools/base target depends on:
- layoutlib-loader
- binary-resources and APK analyzer
- Android tools common
- environment-services
- Layoutlib API
- resource-repository
- sdk-common
- sdklib
- zipflinger
- kxml2
- ASM and ASM utilities
- IntelliJ core (for the checked-in tools target)

The IDE module additionally depends on IntelliJ SDK/Java and Android concurrency. The production target consumes device/framework resource data and produces resource representations used by rendering.

## Android migration status

- [x] Copy all 166 upstream files, including resource assets and test data.
- [ ] Resolve the real resource-repository, sdklib, Layoutlib API/loader, binary-resources, analyzer, zipflinger and common dependencies.
- [ ] Isolate IntelliJ-only rendering/concurrency integration from portable resource processing.
- [ ] Audit resource loading and image/bitmap handling for Android Runtime rather than desktop JVM assumptions.
- [ ] Preserve framework resource, overlay and device data packaging.
- [ ] Verify resource processing and loading through an actual APK on Android Runtime.

Do not remove resource files, replace image/bitmap logic with no-op implementations, or treat a successful Android Library compile as runtime validation.
