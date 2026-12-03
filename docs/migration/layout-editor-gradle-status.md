# Layout Editor source-module Gradle migration status

This tracker is based on the current `main` branch module descriptors and each module's `BUILD`/agent guide. A module is considered migrated only when its Gradle build is included, its source/resource/generated-input layout is explicit, and its dependencies resolve. A Bazel target or a standalone Gradle script alone is not enough.

## Root Gradle inclusion status

| Source module | Gradle build file | Included by root settings | Current classification / blockers |
| --- | --- | --- | --- |
| `layoutlib-api` | Yes | Yes (`:layoutlib-api`) | JVM `java-library`, Java 17; not Android Gradle Library yet. Source path is already `src/main/java`. |
| `layoutlib-extensions` | Yes | Yes (`:layoutlib-extensions`) | Kotlin/JVM 17; coroutines dependency. Uses `src/main/java`; resource path currently `src/main/resources`. |
| `layoutlib-loader` | No | No | Dual-target Java module. IDE target uses IntelliJ SDK; headless `tools.layoutlib-loader` must exclude IntelliJ SDK and IDE packages. Source path currently `src/`, resources `resources/`. |
| `layoutlib` | No | No | Bridge integration. Headless target dependencies include loader, Layoutlib API, environment services, ASM and runtime resources; must preserve classloader isolation. |
| `render-resources` | No | No | Dual-target resource engine. Headless target requires resource-repository, sdk-common, sdklib, binary-resource analyzer, zipflinger, ASM and lint PSI IntelliJ core. |
| `rendering` | No | No | IDE and headless targets are not interchangeable. Headless target depends on render-resources, loader, SDK/common APIs, ASM, Gson, KXML and Kotlin reflect. |
| `layout-ui` | No | No | IntelliJ UI module with IDE-only dependency closure; not directly suitable as an Android runtime library. |
| `designer` | No | No | IntelliJ UI/PSI integration, Kotlin Compose IDE UI, extensive IDE services and test framework; needs a host-IDE adapter boundary rather than blindly enabling as Android library. |
| `layout-inspector` | No | No | IDE/device-inspection module with debugger, transport/protobuf, adb and IDE services. |
| `designer-perf-tests` | No | No | Test-only module, with Gradle integration fixtures and SDK/layoutlib test data; must not be treated as runtime dependency. |

## Conversion constraints

- Root `settings.gradle.kts` currently includes only `:layoutlib-api` and `:layoutlib-extensions` among the listed Layoutlib source modules. The other modules above are not activated.
- Keep dual-targeted headless modules separated from IntelliJ IDE implementations, following the module-specific `AGENTS.md` rules and the U1–U5 invariants in `source/designer/AGENTS.md`.
- The existing `:layoutlib-api` and `:layoutlib-extensions` are JVM Gradle modules, not Android library plugin modules. Android-library conversion must be intentional and verified against Android SDK / host JVM requirements rather than assumed.
- Preserve canonical source layout (`src/main/java` or `src/main/kotlin`) for modules being structurally migrated. For modules whose upstream sources are still under `src/`, migrate paths with a source/resource audit instead of adding a permanent nonstandard source set without justification.
- Do not add incomplete modules to root settings. First resolve dependency closure, generated sources, source sets and resource packaging; then include the module and verify Gradle configuration, compile, tests, APK packaging and Android runtime behavior.

## Next sequence

1. Finish source-set/dependency inventory for the portable Layoutlib bridge and loader.
2. Establish Gradle modules for the headless loader and rendering/resource dependency closure, reusing local source modules where available and verified Maven artifacts where necessary.
3. Add a clean Android-facing integration layer that owns Bridge/session lifecycle and uses the JVM Layoutlib runtime correctly; retain host/guest classloader boundaries.
4. Only after the render engine is usable, migrate Designer UI and Layout Inspector through dedicated Android-facing surfaces; leave IDE-specific implementation behind adapters.
5. Keep performance tests separate from runtime modules and port them only after stable render APIs exist.
