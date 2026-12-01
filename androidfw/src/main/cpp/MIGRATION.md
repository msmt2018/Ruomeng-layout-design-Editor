# androidfw (migrated source snapshot)

This directory is a byte-for-byte source-tree copy of `source/androidfw` from the repository's pinned upstream baseline. The original `source/androidfw` directory remains unchanged and is retained as the read-only reference.

## Migration status

- [x] Copy all upstream files, headers, resource/test data, license and notice files without changing package, symbol, resource or file names.
- [x] Preserve the upstream Soong `Android.bp` files as source build metadata.
- [ ] Resolve the complete native dependency closure for Android application packaging.
- [ ] Add the Android NDK/CMake integration only after the dependency closure is represented by real source modules or supported prebuilts.
- [ ] Build all production translation units for supported Android ABIs.
- [ ] Link the native library into the app and verify APK/AAB packaging.
- [ ] Exercise asset/resource parsing and native entry points in an Android Runtime process.

## Native build boundary

Upstream `libandroidfw` is not a self-contained NDK library. Its Android target declares dependencies on platform libraries including `libbase`, `libbinder`, `liblog`, `libcutils`, `libincfs`, `libutils`, `libziparchive_for_incfs`, `libpng`, `libz`, and generated `backup_flags_cc_lib`. The `libandroidfw_pathutils` target also depends on `libutils`.

These are Soong/platform targets, not automatically available public NDK libraries. A successful CMake configure or Android Library compile would not prove that the native implementation can be loaded by an APK. Do not replace unavailable dependencies with empty stubs or silently omit translation units. First migrate or provide behaviorally complete, ABI-compatible implementations of the required dependency closure, then define the NDK build.

The upstream source currently specifies GNU C++2b and uses platform build flags and generated aconfig declarations. These requirements must be reconciled explicitly with the selected NDK/Clang toolchain.

## Source of truth

- Original source: `source/androidfw/`
- Migrated copy: `androidfw/`
- Upstream build description: `Android.bp`
- Upstream license/attribution: `MODULE_LICENSE_APACHE2`, `NOTICE`

No source file in `source/androidfw` was modified or removed by this migration.
