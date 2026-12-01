# repository migration

Exact copy of all 129 files from `source/repository/`. The original source tree remains unchanged.

## Verified upstream production dependencies

The `tools.repository-core` target depends on:
- Android tools common
- shared analytics
- Apache Commons Compress
- JAXB runtime
- Kotlin stdlib and coroutines

The published `tools.repository` artifact also bundles XSD-generated Java archives. Upstream generation uses XJC, the JAXB inheritance plugin, multiple XSD schemas and binding files. The repository exposes `src/main/resources`, including XSD resources, and exports generated schema classes used by sdklib.

The IDE-facing module also depends on IntelliJ SDK, Android annotations and analytics protobuf artifacts. Those IDE services must not be pulled into a portable Android runtime module.

## Android migration status

- [x] Copy all production sources, resources, XSD schemas/bindings, tests, fixtures, build metadata and NOTICE.
- [ ] Migrate the real common and analytics APIs.
- [ ] Reproduce XJC/JAXB schema generation and generated archive composition without omitting schemas.
- [ ] Separate portable repository APIs from IntelliJ-only integration.
- [ ] Convert the portable production target to Android Gradle after dependencies are available.
- [ ] Verify XML schema parsing, repository metadata loading, package resolution and APK runtime resource access.

Do not substitute empty generated classes, disable schema generation, or remove repository resource files to make a build pass.
