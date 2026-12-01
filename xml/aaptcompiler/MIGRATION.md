# AAPT compiler Android Library migration

This module remains at `xml/aaptcompiler` so the original XML source tree is not rearranged. Its original package names, production sources, tests, NOTICE, lint baselines and five proto schemas are preserved.

## Gradle conversion

- `build.gradle.kts` applies the repository's `ruomeng.android.library` convention. The upstream Groovy `build.gradle` is retained as `build.gradle.upstream` so Gradle does not evaluate its unavailable Android Studio-only plugins.
- The module is included as Gradle project `:aaptcompiler`, mapped to `xml/aaptcompiler`.
- The five schemas in `src/main/proto` are compiled by the Gradle Protobuf plugin 0.10.0. This replaces the upstream Bazel dependency on the separately generated `aapt2-proto` target without introducing placeholder messages.
- `com.android.tools:common:32.3.1` and `com.android.tools.layoutlib:layoutlib-api:32.3.1` supply the upstream Android tools APIs from Google's Maven repository.
- Guava and protobuf-java are declared explicitly.
- StAX API and Woodstox are included because Android's platform API surface does not provide `javax.xml.stream`; the runtime implementation must be packaged with the consuming APK.

## Android compatibility

The module targets API 26 or newer because the resource compiler uses `java.nio.file`. The StAX dependency is deliberately explicit: compilation against a desktop JDK alone would hide the missing Android runtime classes. APK packaging and on-device XML parsing still need verification.

## Verification required

1. Run `./gradlew --configure-on-demand :aaptcompiler:assembleDebug` to compile the complete production source set and generated protobuf classes.
2. Run `./gradlew --configure-on-demand :aaptcompiler:testDebugUnitTest` after the test utility artifacts are resolved.
3. Add the library to the app dependency graph only after the module build is green; then run the APK packaging task and an Android runtime smoke test that exercises XML parsing and resource table serialization.
4. Do not remove tests or production source files to obtain a green build.
