# XML Source Gradle Migration

## Source baseline

The XML implementation is retained under `source/xml/` from Android Studio
`mirror-goog-studio-main`. The migration keeps the original module boundaries,
Java/Kotlin sources, resources, plugin descriptors, generated-source adapters
and test fixtures. Upstream Bazel BUILD files remain for provenance; Gradle
build files are added alongside them.

## Gradle modules

The following 26 source modules are included as independent JVM Gradle projects:

- `:source:xml:dom-impl`
- `:source:xml:dom-openapi`
- `:source:xml:dom-tests`
- `:source:xml:emmet`
- `:source:xml:impl`
- `:source:xml:langInjection`
- `:source:xml:plugin`
- `:source:xml:relaxng`
- `:source:xml:testFramework`
- `:source:xml:tests`
- `:source:xml:vcs`
- `:source:xml:xml-analysis-api`
- `:source:xml:xml-analysis-impl`
- `:source:xml:xml-parser`
- `:source:xml:xml-psi-api`
- `:source:xml:xml-psi-impl`
- `:source:xml:xml-structure-view-api`
- `:source:xml:xml-structure-view-impl`
- `:source:xml:xml-syntax`
- `:source:xml:xml-ui-common`
- `:source:xml:xmlbeans`
- `:source:xml:emmet:backend`
- `:source:xml:emmet:frontend`
- `:source:xml:emmet:shared`
- `:source:xml:langInjection:xpath`
- `:source:xml:relaxng:lib`

Each module uses its original `src/` and `gen/` source roots and its original
`resources/` directory. Modules target Java 17 bytecode with a JDK 21 toolchain.
The XML implementation depends on IntelliJ Platform host APIs, so compile with
a matching IDE SDK directory:

```shell
./gradlew -PintellijPlatformSdkDir=/path/to/AndroidStudio/lib :source:xml:xml-parser:compileJava
```

This is a host IDE source migration, not an Android-runtime port. IntelliJ PSI,
editor, VFS, DOM and platform services are not replaced with Android stubs.

## ATS Lexer source-generation SDK

The buildSrc plugin `com.zerostudio.ats-lexer` provides the reusable
`generateAtsLexerSources` Gradle task. It resolves JFlex 1.9.1, tracks the
four original grammar files as inputs, and writes generated Java source to
`build/generated/sources/ats-lexer/main`:

- `_DtdLexer.flex` → `_DtdLexer.java`
- `_HtmlLexer.flex` → `_HtmlLexer.java`
- `_HtmlRawTextLexer.flex` → `_HtmlRawTextLexer.java`
- `_XmlLexer.flex` → `__XmlLexer.java`

Generated Java is registered in the XML parser main source set and is directly
consumable from Kotlin. The four committed generated copies are removed from
`gen/` to avoid duplicate classes; the hand-maintained `_XmlLexer.java`
adapter remains in that directory.

The separate grammar
`source/xml/xml-syntax/src/com/intellij/xml/syntax/lexer/_XmlLexer.flex`
belongs to the XML syntax module and produces a distinct Kotlin lexer. It is
intentionally not conflated with the parser's `_XmlLexer.flex`.

## Validation boundary

This commit adds source/module migration and Gradle generation wiring only.
Per the requested development order, unit, integration and emulator test
workflows are deferred until the planned source implementation blocks are
migrated.
