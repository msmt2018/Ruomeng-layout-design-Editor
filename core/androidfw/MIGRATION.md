# androidfw Android migration audit

This directory is a byte-for-byte source-tree copy of the pinned upstream `source/androidfw` module. The original `source/androidfw` directory remains unchanged and is the read-only source of truth.

## Source and Gradle integration

- [x] Copy upstream C++ sources, public headers, Soong metadata, licenses, notices and test data without renaming symbols or removing implementation.
- [x] Add an Android Library module using the repository's shared AGP convention.
- [x] Add an NDK/CMake production target and ABI selection for `arm64-v8a`, `armeabi-v7a` and `x86_64`.
- [ ] Resolve and check in or reproducibly build the complete AOSP native dependency closure.
- [ ] Generate the platform/aconfig headers from the matching upstream revisions.
- [ ] Build every production translation unit and link `libandroidfw.so` for every supported ABI.
- [ ] Package the native library into the application APK and verify its ABI entries.
- [ ] Load and exercise the library from an Android Runtime process.

The Gradle and CMake files are integration scaffolding only. They do **not** mean that `androidfw` is currently buildable or APK-ready.

## Required native dependency closure

The current `src/main/cpp/CMakeLists.txt` intentionally checks for real inputs and fails when they are absent. It requires:

### Headers

- `src/main/cpp/deps/include/`
- `src/main/cpp/deps/generated/include/`

The generated include tree must contain the platform and aconfig-generated declarations required by this exact upstream revision. Do not create placeholder headers to satisfy the directory checks.

### Per-ABI shared libraries

- `libbase.so`
- `libbinder.so`
- `libcutils.so`
- `libincfs.so`
- `libutils.so`

### Per-ABI static libraries

- `libincfs-utils.a`
- `libziparchive_for_incfs.a`
- `libpng.a`
- `libbackup_flags_cc_lib.a`

The NDK system `liblog` and `libz` are resolved through the Android NDK. The project-owned AOSP libraries above are not assumed to be public NDK libraries.

The current repository revision does not contain the required `deps/include`, `deps/generated/include`, or `deps/lib/<abi>` payloads. Therefore the native target must be considered **blocked**, not successful. A task such as `:androidfw:tasks` only proves that Gradle can configure/list tasks; it does not compile or link this module.

## Upstream build semantics to preserve

The upstream Soong target is not a self-contained NDK library. Its production sources depend on Android platform facilities including base, binder, cutils, incremental-fs, utils, ziparchive, PNG and generated backup flags. The upstream source also uses GNU C++2b-era language features and platform build flags.

The dependency migration must use source or ABI-compatible prebuilts built for the selected Android NDK, with matching headers and generated files. Every prebuilt must be traceable to its upstream project/revision, target ABI, build flags and license. Do not substitute desktop host libraries, link private platform libraries from the device system partition, omit production translation units, or use empty stubs.

## Android Runtime validation gate

An Android Library compile or a successful CMake configure is insufficient. Before declaring this module complete:

1. Build all production translation units for each declared ABI with the selected NDK.
2. Inspect the resulting shared object's ELF machine, dependencies, undefined symbols and minimum API requirements.
3. Verify the APK contains the expected `lib/<abi>/libandroidfw.so` entries.
4. Load the library in an actual Android process and call representative asset, ZIP, resource-table, configuration and nine-patch paths.
5. Exercise error paths and resource lifetime handling; verify no unresolved platform-only symbols or host-JVM assumptions remain.

## Source of truth

- Original source: `source/androidfw/` (read-only)
- Migrated source: `androidfw/`
- Upstream build description: `Android.bp`
- Android NDK integration: `src/main/cpp/CMakeLists.txt`
- Android module configuration: `build.gradle.kts`

No original source file under `source/androidfw` is modified or removed by this migration.
