# XML PSI API Android Library migration

This module packages the upstream XML PSI API sources and plugin metadata as an Android Library without changing the source package names.

## Source layout

- Java/Kotlin sources: `src` and `gen`
- IntelliJ module descriptor and message bundles: `resources`
- Module namespace: `com.intellij.xml.psi`

## Dependencies

The module exports the XML parser and the IntelliJ Platform API modules required by the upstream `intellij.xml.psi` module descriptor and Bazel target. It also exposes Kotlin immutable collections and JetBrains annotations.

## Verification

```bash
./gradlew :xml-psi-api:assembleDebug
```
