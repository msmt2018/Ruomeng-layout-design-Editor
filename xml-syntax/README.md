# XML Syntax Android Library

This is the first Android-runtime migration slice of the upstream `xml` source
module. It carries the original `com.intellij.xml.syntax` package and lexer /
parser implementation into Android source sets.

## Source layout

- Upstream Kotlin sources: `src/main/kotlin/com/intellij/xml/syntax`
- Generated JFlex Kotlin lexer: `src/main/kotlin/com/intellij/xml/syntax/lexer/__XmlLexer.kt`
- Android manifest: `src/main/AndroidManifest.xml`
- Bundle properties preserved as an Android asset.
- Original copied upstream tree remains under `xml/xml-syntax`; `source/xml`
  remains read-only.

## Dependencies

- JetBrains Syntax API and Syntax Utilities, pinned to IntelliJ 262.10968.92.
- JetBrains annotations.
- Android API 37.1 / minSdk 26 / Java 21.

Only the syntax API, lexer utilities, and multiplatform utility module are used;
this module does not depend on IntelliJ Project, PSI, VirtualFile, Swing, or IDE
services.

## Android adaptation

`XmlSyntaxBundle` uses `AndroidXmlResourceBundle`, a local implementation of
the narrow message lookup/formatting contract needed by the XML parser. It
avoids the IntelliJ syntax-i18n service at runtime. The generated default
message mapping remains part of the original migrated Kotlin sources.

This module is a syntax/parser foundation, not the full XML PSI implementation.
XML PSI, DOM, project/VFS abstractions, and editor services remain later
migration stages.
