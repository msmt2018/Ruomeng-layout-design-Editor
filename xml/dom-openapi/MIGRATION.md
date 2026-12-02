# DOM OpenAPI Android migration

This module preserves the upstream `intellij.xml.dom` source and resource roots from the Bazel module definition.

- Java/Kotlin sources: `src/`
- Module resources: `resources/`
- Android namespace: `com.intellij.xml.dom`
- API dependencies: the migrated XML PSI and XML analysis API modules

The module is registered independently so its Android compatibility can be validated without waiting for the XML PSI implementation module. Do not remove upstream DOM interfaces or descriptors to make compilation pass. Any desktop-only UI contracts must be isolated or adapted at the platform API boundary before this module can be considered Android-ready.
