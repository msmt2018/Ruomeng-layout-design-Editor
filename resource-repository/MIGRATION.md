# resource-repository migration

Exact copy of all 57 files from `source/resource-repository/`. The source tree remains unchanged.

## Verified upstream production dependency closure

The upstream Bazel target `tools.resource-repository` depends on:
- `tools/base/common:tools.common`
- `tools/base/environment-services:tools.environment-services`
- `tools/base/layoutlib-api:tools.layoutlib-api`
- `tools/base/sdk-common:tools.sdk-common`
- Guava
- fastutil
- kxml2

The IDE module additionally depends on `sdklib`, annotations, IntelliJ SDK/Java, and environment-services. The framework resource JAR generator consumes Android framework resource and overlay datasets.

## Android migration status

- [x] Copy production sources, resources, tests, fixtures, build metadata and notices without source edits.
- [ ] Migrate the real common, environment-services, layoutlib-api, sdk-common and sdklib dependencies.
- [ ] Separate portable AAR/framework resource repository logic from IntelliJ project/PSI services.
- [ ] Convert the production target to Android Gradle only after its full dependency graph is available.
- [ ] Verify resource parsing, repository lookup, framework resource JAR generation and APK runtime loading.

Do not add an incomplete Gradle target or replace missing platform dependencies with stubs.
