# XML platform sources — migration snapshot

Complete copy of the upstream `source/xml/` subtree at the pinned baseline. The original `source/xml/` remains unchanged and read-only.

## Migration status
- [x] Copy all 4649 upstream files with paths, packages, resources, tests and notices preserved.
- [ ] Reconcile source submodules with Android Gradle module boundaries.
- [ ] Port platform syntax API/util/i18n dependencies as complete implementations.
- [ ] Migrate portable lexer/parser behavior before IntelliJ PSI-facing layers.
- [ ] Adapt project, VFS, PSI and analysis contracts without deleting upstream behavior.
- [ ] Exercise lexer, parser, AST, resources, editing and incremental updates in Android Runtime.
- [ ] Verify APK packaging and device execution.

The five Flex specifications remain inputs to the separate `:xml-psi-codegen` module. Use official JFlex and Grammar-Kit generation where upstream grammar inputs exist; JFlex does not generate parsers or PSI. Keep portable syntax/parser code separate from IntelliJ project/PSI/VFS/editor services.

Original source: `source/xml/`. Migrated copy: `xml/`. No original source files were modified or removed.
