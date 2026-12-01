# First-layer migration dependency closure

This document records the first-layer source-copy state and the dependency blockers that must be resolved before enabling these modules in `settings.gradle.kts`. All original `source/` trees remain read-only.

| Module | Root copy | Upstream files copied | Principal blockers before Android Gradle inclusion |
| --- | --- | ---: | --- |
| `androidfw` | `androidfw/` | 238 | Soong platform libraries: libbase, libbinder, libcutils, libutils, libincfs, libziparchive, libpng, zlib and generated backup flags; NDK boundary must be designed |
| `xml` | `xml/` | 4,649 | Platform syntax API/util/i18n, parser/core APIs, PSI/VFS/project/analysis services; separate portable parser from IDE layers |
| `aaptcompiler` | `aaptcompiler/` | 62 | AAPT2 proto generation, tools.common, Layoutlib API and Android StAX compatibility |
| `resource-repository` | `resource-repository/` | 57 | common, environment-services, Layoutlib API, sdk-common, sdklib, Guava, fastutil, kxml2; IntelliJ-facing module must be separated |
| `repository` | `repository/` | 129 | common, shared analytics/proto, Commons Compress, JAXB/XJC schema generation and Kotlin coroutines |
| `sdk-common` | `sdk-common/` | 1,274 | common, analytics, builder-model, sdklib, Layoutlib API, AIA proto generation, JAXB/BouncyCastle and SDK Gradle submodule |
| `sdklib` | `sdklib/` | 368 | common, device-validator/dvlib, Layoutlib API, repository and generated SDK XSD schema archives |
| `render-resources` | `render-resources/` | 166 | layoutlib-loader, binary-resources/analyzer, common, environment-services, Layoutlib API, resource-repository, sdk-common, sdklib, zipflinger, ASM and IntelliJ core |

## Build policy

1. Keep source-copy completion distinct from Gradle module activation. A directory is not an Android module until its source sets, resources, generated code and dependency graph are complete.
2. Do not add knowingly unresolved modules to `settings.gradle.kts` merely to make the migration appear further along.
3. Use published Maven artifacts only after verifying exact versions, Android bytecode/API compatibility, transitive dependencies, and licensing; do not substitute a binary artifact for the required source implementation without recording that boundary.
4. Resolve generated inputs first: AAPT2 protobuf, repository XSD/JAXB, SDK Common AIA protobuf, and any upstream generated Java/Kotlin sources.
5. Separate Android-compatible portable logic from IntelliJ-only services. Preserve original package/class contracts where possible and add explicit adapters rather than fake PSI, VFS or Project semantics.
6. For native `androidfw`, distinguish public NDK APIs from private platform libraries. Build and load the complete native dependency closure in an APK before claiming Android Runtime support.
7. Every module must pass source/resource/dependency audit, targeted behavior tests, APK packaging, and Android process execution before it is considered migrated.

## Current execution order

Source copies for all eight first-layer modules are present. The next implementation work is dependency closure and build conversion, starting with the lowest-level missing APIs and generated artifacts; do not proceed to Layoutlib rendering or Designer framework integration until these gates are met.
