# layoutlib-api dependency migration

This is the API-only prerequisite pulled forward from the second migration layer. The full Layoutlib engine, loader and rendering modules remain in their planned second-layer order.

Exact copy of all 85 files from `source/layoutlib-api/`; original source remains unchanged.

## Verified production dependency closure

The upstream portable `tools.layoutlib-api` target compiles Java sources (upstream target bytecode: Java 17) and depends on:
- Android annotations
- Android tools common
- kxml2
- JetBrains annotations

The IDE IML module also references IntelliJ SDK/Java, but the portable tools target does not. Preserve this boundary: the root Android-compatible API module must not acquire IntelliJ dependencies merely because the IDE IML module has them.

## Android compatibility audit

The source snapshot contains 78 Java files and 2 resource/data files. The targeted search did not find direct `java.awt`, `javax.swing`, `com.intellij.openapi` or `org.xmlpull.v1` imports in this module's source files. This is a preliminary import scan, not proof that all transitive types or runtime behavior are Android-compatible.

## Migration status

- [x] Copy the complete API source/resource/build metadata and notice.
- [ ] Migrate or verify Android-compatible annotations and common API dependencies.
- [ ] Verify kxml2 and JetBrains annotations dependency packaging.
- [ ] Convert the portable source target to the repository's Android Gradle convention.
- [ ] Compile and test API serialization, parser contracts and resource interfaces on Android.
- [ ] Verify no IntelliJ classes leak into the Android dependency graph.

This module is moved forward only because the first-layer `aaptcompiler`, `resource-repository`, `sdk-common` and `sdklib` source definitions declare it as a production dependency. It does not mean the rest of Layer 2 is being reordered.
