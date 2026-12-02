# Ruomeng-layout-design-Editor

A self-developed real-time preview visual layout editor for Android.

## Build foundation

The repository is being prepared as an Android Gradle project using Kotlin DSL and Jetpack Compose Material 3.

| Component | Version |
| --- | --- |
| JDK | 21 |
| Gradle Wrapper | 9.7.0 |
| Android Gradle Plugin | 9.3.1 |
| Kotlin | 2.4.21 |
| Compile SDK | 37.1 |
| Target SDK | 37 |

The root project includes an isolated `build-logic` included build with Android application, Android library, Compose library, and XML PSI code-generation conventions. The XML lexer generator uses JetBrains' maintained IntelliJ Platform Gradle GrammarKit plugin (`org.jetbrains.intellij.platform.grammarkit`) 2.20.1. The initial `:app` module is intentionally a minimal Compose APK used to verify the toolchain and packaging path; it is not the migrated Designer implementation. The wrapper launchers materialize the official wrapper JAR from its base64 payload on first use and verify its SHA-256 before starting Gradle.

### Build a debug APK

On macOS/Linux:

```bash
sh ./gradlew :app:assembleDebug
```

On Windows:

```bat
gradlew.bat :app:assembleDebug
```

The generated APK is:

```
app/build/outputs/apk/debug/app-debug.apk
```

GitHub Actions verifies the generated Java/Kotlin lexer sources, assembles the debug APK, and publishes both the generated sources and APK as workflow artifacts.

## XML PSI lexer generation

The `:xml-psi-codegen` module generates lexer source files from the migrated root `xml/` module. The original `source/xml/` directory remains unchanged as the read-only baseline.

Run all XML lexer generators:

```bash
./gradlew :xml-psi-codegen:generateXmlLexerSources
./gradlew :xml-psi-codegen:verifyXmlLexerSources
```

Run only Java or Kotlin lexer generation:

```bash
./gradlew :xml-psi-codegen:generateXmlJavaLexers
./gradlew :xml-psi-codegen:generateXmlKotlinLexers
```

Generated Java sources are written under `xml-psi-codegen/build/generated/sources/xml-psi-lexer/`; the Kotlin lexer is written under `xml-psi-codegen/build/generated/sources/xml-psi-kotlin/`. The task generates the XML, DTD, HTML, and HTML raw-text Java lexers from `xml/xml-parser`, plus the Kotlin XML syntax lexer from `xml/xml-syntax`. The Kotlin task invokes JFlex 1.10.18 with `--output-mode kotlin` and JetBrains' upstream `idea-flex-kotlin.skeleton` (Apache-2.0), preserved under `build-logic/lexer/` with its notice and license text. This follows the generator invocation used by [JetBrains Kotlin's multiplatform parser build](https://github.com/JetBrains/kotlin/blob/868973ab6d268f19876daaab74de452eccb4b4e9/compiler/multiplatform-parsing/build.gradle.kts).

JFlex generates lexer implementations; it does not itself generate an AST. XML parser/PSI generation remains a separate stage. The upstream `source/xml` module currently contains these Flex specifications and checked-in generated lexer sources; this code-generation module regenerates the lexer outputs for the Android Gradle migration. Generated PSI must still be adapted to the Android-compatible PSI/runtime layer before it can be used in the APK.

Detailed XML source counts, Bazel dependency edges, and the staged PSI migration order are recorded in [XML PSI migration dependency map](docs/migration/xml-psi-dependency-map.md). The feature boundary—what must be preserved and what is explicitly out of scope—is defined in [XML migration scope and feature priorities](docs/migration/xml-migration-scope.md).

The AAPT compiler's non-obvious prerequisites (`aapt2-proto`, `common`, and `layoutlib-api`) are documented in [AAPT compiler dependency map](docs/migration/aaptcompiler-dependency-map.md).

## Migration constraints

- Original Android Studio source trees are kept read-only; migrated modules are copied into the repository root before Android Gradle conversion.
- Preserve upstream packages, class names, resource names, and core implementations.
- Do not replace unported implementations with stubs or exclude core source to make a module compile.
- Gradually isolate IntelliJ PSI, `VirtualFile`, and `Project` dependencies behind Android compatibility adapters or abstractions; do not fake their semantics.
- Keep Layoutlib's independently runnable core free of IntelliJ Platform coupling.
- Validate each migrated module's Android Gradle Plugin compatibility, Java/Kotlin sources, resources, and transitive dependencies.
- Treat Layoutlib Android Runtime compatibility as a separate gate: explicitly investigate AWT/Swing, desktop JVM class loading, native libraries, and Android Framework integration. Android Library compilation alone is not proof of runtime compatibility.
- Final acceptance requires building and inspecting an APK containing the migrated runtime path, not merely compiling individual library modules.

## Planned migration layers

1. **Foundation parsing and resources:** `androidfw`, `xml`, `aaptcompiler`, `resource-repository`, `repository`, `sdk-common`, `sdklib`, `render-resources`.
2. **Layoutlib rendering:** `layoutlib-api`, `layoutlib-extensions`, `layoutlib`, `layoutlib-loader`, `rendering`.
3. **Device resources and skins:** `artwork`, `device-art-resources`, `resources`.
4. **Designer framework:** `designer`, `layout-ui`, `preview-elements`, `preview-fast-compile`, `preview-designer`.
5. **Wear OS and supporting modules:** `wear-preview-elements`, `wear-designer`, `wear-dwf`, `wear-pairing`, `wear-whs`, `layout-inspector`, `designer-perf-tests`.

The actual module dependency graph and upstream build definitions remain authoritative when determining the precise migration order within each layer.
