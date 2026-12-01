# androidfw Android Library

This module preserves the upstream `source/androidfw` implementation under
`src/main/cpp` and configures an Android NDK/CMake shared-library build.

## Toolchain

- Android Gradle Plugin: project convention plugin
- Compile SDK: 37.1
- Minimum SDK: 26
- NDK: 29.0.14206865
- CMake: 3.22.1
- C++: GNU C++23 (upstream Android.bp declares gnu++2b)
- ABIs: arm64-v8a, armeabi-v7a, x86_64

## Required AOSP dependency bundle

The upstream Android.bp target depends on private platform libraries which are
not part of the public Android NDK. They must be built from matching AOSP
revisions and placed under `src/main/cpp/deps`:

```
deps/
  include/                 # android-base, binder, cutils, incfs, utils, ziparchive, png headers
  generated/include/       # aconfig and other generated platform headers
  lib/<abi>/
    libbase.so
    libbinder.so
    liblibcutils.so
    libincfs.so
    libutils.so
    libincfs-utils.a
    libziparchive_for_incfs.a
    libpng.a
    libbackup_flags_cc_lib.a
```

CMake intentionally fails with a precise diagnostic when any dependency is
missing. These libraries cannot be replaced with NDK `find_library` guesses,
empty targets, or stub implementations. The AOSP dependency bundle is not
present in this repository yet, so a successful native build is not claimed.

JNI and Kotlin bindings are deliberately deferred until the complete native
library compiles and links. This module currently has no upstream Kotlin
sources; the C++ implementation remains under `src/main/cpp`.
