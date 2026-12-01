# XML Analysis API Android Library

This module ports the `intellij.xml.analysis` API module into a standalone Android
library while preserving the original Java package names and resource bundle paths.

## Source mapping

- Java sources: `src/`
- Module resources and message bundles: `resources/`
- IntelliJ XML PSI API: `:xml-psi-api`

The dependency set follows the direct dependencies declared by
`BUILD.bazel`. IntelliJ Platform dependencies use the matching published
`com.jetbrains.intellij.platform` artifacts at the repository's pinned
platform version.

The upstream `source/` tree is not modified by this migration.
