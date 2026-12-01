# XML Structure View API Android Library

This module ports the original `intellij.xml.structureView` API as a standalone
Android library while preserving the upstream Java packages and extension-point
contracts.

## Source mapping

- Java sources: `src/`
- Module descriptor resources: `resources/`
- XML PSI API: `:xml-psi-api`

The Gradle dependency declarations follow the direct compile dependencies in
`BUILD.bazel`. The upstream `source/` tree is not modified.
