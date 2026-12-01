# XML PSI implementation migration

This Android library retains the upstream `intellij.xml.psi.impl` Java/Kotlin
implementation, generated sources, generated resources, plugin descriptor and
standard XML/HTML schemas.

Source roots:
- `src/` and `gen/`
- `resources/` and `resources-gen/`

The original Bazel module definition remains available in `BUILD.bazel` as
the dependency/source mapping reference. This Gradle port is incremental: the
CI compile is the authority for dependency completeness; missing platform
artifacts must be added explicitly rather than replacing or omitting source.
