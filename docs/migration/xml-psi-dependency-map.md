# XML PSI migration dependency map

This map is derived from the checked-in `source/xml/**/BUILD.bazel` targets and the current source tree. The original `xml` tree is read-only; migrated code and generated output belong under the repository-root `xml/` and `xml-psi-codegen/` paths.

## Source inventory

| Upstream module | Kotlin/Java source files | Generated source files | Resources | Flex / BNF |
| --- | ---: | ---: | ---: | --- |
| `xml-syntax` | 15 | 8 | 3 | 1 Flex / 0 BNF |
| `xml-parser` | 85 | 8 | 3 | 4 Flex / 0 BNF |
| `xml-psi-api` | 89 | 0 | 3 | 0 / 0 |
| `xml-psi-impl` | 304 | 9 | 103 | 0 / 0 |

The full upstream XML source subtree (4,649 files) has been copied to the root `xml/` directory; `source/xml/` remains unchanged. The five Flex specifications in the migrated copy are:
- `xml-parser/src/com/intellij/lexer/_XmlLexer.flex`
- `xml-parser/src/com/intellij/lexer/_DtdLexer.flex`
- `xml-parser/src/com/intellij/lexer/_HtmlLexer.flex`
- `xml-parser/src/com/intellij/lexer/_HtmlRawTextLexer.flex`
- `xml-syntax/src/com/intellij/xml/syntax/lexer/_XmlLexer.flex`

There are no `.bnf` files in the current `xml` tree. JFlex generates lexical scanners, not ASTs. XML parser/AST/PSI construction is a separate implementation layer; Grammar-Kit parser generation should only be added when the corresponding upstream BNF grammar exists.

## Verified dependency edges

### 1. Syntax foundation

`xml-syntax` depends on:
- `platform/syntax/syntax-api`
- `platform/syntax/syntax-util`
- `platform/syntax/syntax-i18n`
- `platform/util/multiplatform`
- JetBrains annotations

The generated Kotlin lexer implements `com.intellij.platform.syntax.util.lexer.FlexLexer` and returns `SyntaxElementType`. The syntax API/util modules are not part of the current `source/` subtree, so they must be sourced or implemented as real Android-compatible modules before compiling `xml-syntax`. Do not replace them with empty interfaces or placeholder tokens.

### 2. XML parser

`xml-parser` depends on `xml-syntax` plus:
- `platform/core-api`, `platform/core-impl`
- `platform/util`, `platform/util/base`, `platform/util/multiplatform`
- `platform/editor-ui-api`
- `platform/syntax/syntax-api`, `platform/syntax/syntax-psi`, `platform/syntax/syntax-util`
- Kotlin immutable collections

This module contains both portable lexical/parser logic and IntelliJ-facing PSI integration. During migration, identify and preserve the boundary between syntax parsing and IDE PSI before selecting Android adapters.

### 3. XML PSI API

`xml-psi-api` depends on:
- `xml-parser`
- `platform/core-api`
- `platform/projectModel-api`
- `platform/analysis-api`
- `platform/util`, `platform/util/multiplatform`, `platform/util/base`
- `platform/editor-ui-api`
- Kotlin immutable collections

The `Project`, PSI, VFS, and analysis contracts must be adapted deliberately; they cannot be made Android-compatible by changing imports alone.

### 4. XML PSI implementation

`xml-psi-impl` depends on `xml-psi-api` and `xml-parser`, and also pulls in substantial IntelliJ services, including analysis/project model, core and IDE implementations, language APIs/implementations, indexing, XML resolver, fastutil, Jackson, Caffeine, JDOM, Aalto XML, Markdown utilities, poly-symbol services, regexp support, syntax PSI, and immutable collections.

This is a high-risk module. Port it only after the required platform contracts and the XML PSI API are in place. Preserve its generated sources and the full `resources-gen`/resource layout.

### 5. Higher XML plugin layers

The remaining source modules build on the PSI/parser core:
- `dom-openapi` -> XML PSI API and analysis/project/editor APIs
- `dom-impl` -> DOM OpenAPI, XML analysis, XML implementation and platform services
- `xml-analysis-api` -> XML PSI API, analysis/core/extensions/util
- `xml-analysis-impl` -> XML PSI API/implementation, parser, analysis/core/indexing/poly-symbol services
- `xml-structure-view-api` / `xml-structure-view-impl` -> XML PSI, DOM, parser and structure-view platform APIs
- `xml-ui-common` and top-level `impl` -> editor UI, code style, IDE services and multiple XML implementation modules
- `relaxng`, `xmlbeans`, Emmet, VCS and language-injection modules are higher-level consumers and should follow the core.

## Migration order for XML PSI

1. Keep the Flex code-generation task working and verify Java and Kotlin output separately.
2. Port the required platform syntax API/util/i18n dependencies as real modules or implement behaviorally complete Android-compatible equivalents.
3. The source copy of `xml-syntax` is complete; next migrate its syntax API/util/i18n dependencies and Android runtime boundary.
4. Migrate `xml-parser`, separating portable parsing from IntelliJ PSI services without deleting upstream behavior.
5. Migrate `xml-psi-api` and then `xml-psi-impl`, adding explicit Android adapters for project, VFS, PSI, and analysis contracts.
6. Migrate DOM, XML analysis, structure view, UI and plugin layers according to the verified dependency graph.

## Runtime gate

A successful Android Library compile is not sufficient. The XML syntax/parser/PSI path must be exercised in an Android process, including lexer token streams, parser/AST construction, PSI-like navigation/editing contracts, resource loading and incremental updates. IntelliJ desktop-only services must not leak into the Android runtime path.
