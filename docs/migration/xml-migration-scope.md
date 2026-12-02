# XML migration scope and feature priorities

This document defines which upstream XML capabilities must be preserved and which are explicitly outside the Android layout-editor scope. It supplements the XML PSI dependency map.

## 1. Non-negotiable core

Preserve the XML language foundation and its behavior:

- XML lexer, parser, syntax element types, parser definitions, and error recovery.
- XML AST and XML PSI: node types, parent/child relationships, navigation, lookup, traversal, references, and modification semantics.
- XML tags, attributes, attribute values, text, comments, processing instructions, declarations, entities, and namespace handling.
- XML file/root model, document structure, and structural queries.
- Android XML/resource semantics, including resource-reference parsing and analysis required by the editor.
- PSI-to-layout-model synchronization, AST/PSI-to-canvas interpretation, and safe XML edit/transaction behavior.

Do not remove or stub these foundations to make an Android module compile. Adapt platform dependencies behind real Android-compatible contracts while preserving behavior.

## 2. Important language coverage to retain

These are intentional language capabilities, not disposable desktop-IDE extras:

- **HTML support**, including its lexer/parser and language-specific PSI/extensions needed by supported editor workflows.
- **XHTML support**, including XML-compatible parsing and PSI behavior.
- **DTD support**, including DTD lexer/parser, declarations, references, and DTD-specific PSI/extensions.
- The shared XML AST/PSI foundation must remain intact and reusable by XML, XHTML, and relevant HTML integration points.

Keep relevant source, generated lexer/parser artifacts, language registrations, element/type definitions, and tests. Do not classify HTML/XHTML/DTD code as unnecessary merely because the primary product is an Android layout editor. If an individual extension is platform-bound, isolate or adapt that integration rather than deleting the language model or parser capability.

## 3. Required compatibility infrastructure

Retain compatibility code only when required to compile and execute supported language and Android layout workflows:

- PSI, project, virtual-file, syntax, and analysis contracts actually called by retained XML/HTML/XHTML/DTD implementation.
- Android-compatible adapters for desktop IntelliJ services required by those workflows.
- Resource loading, language registration, extension points, and generated resources required by retained functionality.
- Tests for tokenization, parsing, AST/PSI structure, navigation, edits, resource references, and HTML/XHTML/DTD behavior.

A dependency is not automatically a product feature. Keep a shared framework only when retained code demonstrably depends on it; otherwise remove that dependency edge without removing the language feature itself.

## 4. Explicit non-goals

The following are not project requirements and must not drive Android migration scope:

- **Regular-expression PSI for XML attribute-value support**, and its dedicated editor integration, when it exists solely to provide regex-language editing inside attribute values.
- **MDN documentation integration**, browser-based documentation lookup, and related documentation providers.
- **Poly Symbols-based HTML symbol/completion integration** and HTML-specific symbol providers.
- **Desktop settings UI**, desktop preferences pages, Swing/AWT settings components, and desktop-only configuration workflows.
- Other standalone desktop IDE conveniences not required for Android XML editing, parsing, analysis, layout rendering, or retained HTML/XHTML/DTD language support.

These are feature-level exclusions, not blanket permission to delete shared infrastructure. Removing HTML Poly Symbols completion does not authorize removing HTML parsing or HTML PSI. Removing desktop settings screens does not authorize removing runtime configuration values the Android editor still needs. Removing regex attribute-value editing does not authorize removing ordinary XML attribute parsing or value PSI.

## 5. Classification rules for source removal

Before deleting any class, package, resource, generated file, or dependency, classify it using these rules:

1. **Core parser/model:** preserve. This includes XML AST/PSI and retained HTML/XHTML/DTD language models.
2. **Language-specific capability:** preserve when listed in section 2; adapt platform integration instead of deleting language semantics.
3. **Shared dependency:** inspect call sites and dependency edges. Remove only when no retained feature needs it.
4. **Explicit non-goal:** eligible for removal, but first remove its registrations, callers, tests, resources, and dependency edges consistently.
5. **Desktop-only implementation:** exclude from Android runtime. Keep an adapter or platform-neutral contract only if a retained feature requires it.
6. **Unclear ownership or mixed-purpose code:** do not delete speculatively. Trace callers and split implementation so supported behavior remains.

A package name or upstream module name alone is not sufficient evidence for deletion. Do not remove an entire PSI, HTML, DTD, DOM, or language-support module because one of its subfeatures is out of scope.

## 6. Acceptance criteria

- XML AST/PSI construction, navigation, querying, and modification remain functional.
- Android XML/resource parsing and layout-editor model/canvas synchronization remain functional.
- HTML, XHTML, and DTD retain their required lexer/parser and dedicated PSI/extensions.
- Regex attribute-value editing, MDN integration, HTML Poly Symbols integration, and desktop settings UI are not required by the Android product.
- Android runtime code does not accidentally load desktop-only Swing/AWT UI classes.
- Tests prove retained behavior; successful compilation alone is insufficient.

When a source file mixes required and excluded behavior, split or adapt it. Do not delete the whole file or module unless dependency and feature auditing proves every behavior in it is out of scope.
