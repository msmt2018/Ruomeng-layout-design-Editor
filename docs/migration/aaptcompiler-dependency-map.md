# AAPT compiler migration dependency map

This map is based on the current root copy of `xml/aaptcompiler/BUILD` and `xml/aaptcompiler/build.gradle`. It records dependencies that must be satisfied before this module can become a buildable Android Library.

## Verified compile dependencies

`aaptcompiler` depends on:

| Dependency | Upstream target / artifact | Current repository state |
| --- | --- | --- |
| AAPT2 proto model | `//tools/base/build-system/aapt2-proto` | No root `aapt2-proto` module is present; the original `source/aapt2` tree is separate and must be inspected for the actual proto definitions/generation inputs |
| Android tools common | `//tools/base/common:tools.common` | No root `common` module is present |
| Layoutlib API | `//tools/base/layoutlib-api:tools.layoutlib-api` | Original source exists at `source/layoutlib-api`, but it has not yet been copied to a root Android Gradle module |
| Guava | `com.google.guava:guava` | External Maven dependency |
| Protobuf | `com.google.protobuf:protobuf-java` | External Maven dependency |
| Kotlin stdlib | Kotlin standard library | External Maven dependency |

The upstream Gradle build also references project modules for AAPT2 proto, common, and layoutlib-api. The checked-in Bazel target confirms these are compile-time dependencies, not merely test dependencies.

## Ordering impact

The proposed first-layer order cannot compile `aaptcompiler` until these dependencies are addressed:

1. Retrieve and migrate the exact `tools/base/build-system/aapt2-proto` source/proto generation inputs. Do not assume the partial `source/aapt2` directory is a drop-in replacement.
2. Retrieve/copy the required `tools/base/common` APIs and migrate the real implementations needed by `aaptcompiler`.
3. Copy and migrate `source/layoutlib-api` into a root module, or use a verified published API artifact temporarily. Since `layoutlib-api` is listed in the second layer, its API surface must be moved forward as a prerequisite or the module order must be adjusted.
4. Only then convert `xml/aaptcompiler` to the Android Gradle convention and compile its production sources.

The root project currently contains no `aapt2-proto`, `common`, or root `layoutlib-api` module, so `aaptcompiler` should not be added to `settings.gradle.kts` yet. Doing so would produce a knowingly incomplete build graph.

## Migration constraints

- Preserve the complete AAPT compiler implementation and its original package names.
- Keep proto schema sources and generated Java/Kotlin outputs reproducible.
- Preserve upstream tests and test fixtures; do not remove them to make the library compile.
- Do not substitute empty proto messages, no-op common utilities, or a reduced Layoutlib API.
- Verify resource/proto parsing behavior and actual APK packaging after the dependency modules are migrated.
