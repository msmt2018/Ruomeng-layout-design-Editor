package com.zerostudio.idea.designer.core.xml.parser

import com.zerostudio.idea.designer.core.xml.document.XmlDocumentSnapshot

/**
 * Source-preserving XML lexer/parser for editor documents.
 *
 * Unlike a DOM parser this parser deliberately accepts incomplete input and keeps source ranges
 * for elements, attributes and leaf nodes. It does not resolve entities or normalize source text.
 */
class TolerantXmlParser : XmlParser {
    override fun parse(snapshot: XmlDocumentSnapshot): XmlParseResult {
        val source = snapshot.text
        val root = NodeBuilder(XmlSyntaxKind.DOCUMENT, null, 0)
        val stack = mutableListOf(root)
        val diagnostics = mutableListOf<XmlDiagnostic>()
        var cursor = 0

        fun append(node: NodeBuilder) {
            stack.last().children += node
        }

        fun diagnostic(message: String, start: Int, end: Int) {
            diagnostics += XmlDiagnostic(
                message = message,
                rangeStart = start.coerceIn(0, source.length),
                rangeEndExclusive = end.coerceIn(start.coerceAtLeast(0), source.length),
                severity = XmlDiagnostic.Severity.ERROR
            )
        }

        while (cursor < source.length) {
            if (source[cursor] != '<') {
                val start = cursor
                while (cursor < source.length && source[cursor] != '<') cursor++
                append(NodeBuilder(XmlSyntaxKind.TEXT, null, start).also { it.end = cursor })
                continue
            }

            when {
                source.startsWith("<!--", cursor) -> {
                    val start = cursor
                    val close = source.indexOf("-->", cursor + 4)
                    cursor = if (close >= 0) close + 3 else source.length
                    append(NodeBuilder(XmlSyntaxKind.COMMENT, null, start).also { it.end = cursor })
                    if (close < 0) {
                        diagnostic("Unterminated XML comment.", start, cursor)
                    } else if (source.substring(start + 4, close).contains("--")) {
                        diagnostic("XML comments must not contain '--'.", start, cursor)
                    }
                }

                source.startsWith("<![CDATA[", cursor) -> {
                    val start = cursor
                    val close = source.indexOf("]]>", cursor + 9)
                    cursor = if (close >= 0) close + 3 else source.length
                    append(NodeBuilder(XmlSyntaxKind.CDATA, null, start).also { it.end = cursor })
                    if (close < 0) diagnostic("Unterminated CDATA section.", start, cursor)
                }

                source.startsWith("<?", cursor) -> {
                    val start = cursor
                    val close = source.indexOf("?>", cursor + 2)
                    cursor = if (close >= 0) close + 2 else source.length
                    append(
                        NodeBuilder(XmlSyntaxKind.PROCESSING_INSTRUCTION, null, start)
                            .also { it.end = cursor }
                    )
                    if (close < 0) diagnostic("Unterminated processing instruction.", start, cursor)
                }

                source.startsWithIgnoreCase("<!DOCTYPE", cursor) -> {
                    val start = cursor
                    val declaration = scanDeclaration(source, cursor + 9)
                    cursor = declaration.endExclusive
                    append(NodeBuilder(XmlSyntaxKind.DOCTYPE, null, start).also { it.end = cursor })
                    if (!declaration.terminated) {
                        diagnostic("Unterminated DOCTYPE declaration.", start, cursor)
                    }
                }

                source.startsWith("</", cursor) -> {
                    val start = cursor
                    cursor += 2
                    while (cursor < source.length && source[cursor].isWhitespace()) cursor++
                    val nameStart = cursor
                    cursor = scanName(source, cursor)
                    val name = source.substring(nameStart, cursor)
                    while (cursor < source.length && source[cursor].isWhitespace()) cursor++
                    if (cursor < source.length && source[cursor] == '>') {
                        cursor++
                    } else {
                        diagnostic("Malformed closing tag.", start, cursor)
                    }

                    val matchingIndex = stack.indexOfLast {
                        it.kind == XmlSyntaxKind.ELEMENT && it.name == name
                    }
                    if (name.isEmpty() || matchingIndex <= 0) {
                        append(NodeBuilder(XmlSyntaxKind.ERROR, name.ifEmpty { null }, start)
                            .also { it.end = cursor })
                        diagnostic(
                            if (name.isEmpty()) "Expected a tag name after '</'." else
                                "Closing tag </$name> has no matching start tag.",
                            start,
                            cursor
                        )
                    } else {
                        for (index in stack.lastIndex downTo matchingIndex + 1) {
                            val unclosed = stack[index]
                            unclosed.end = start
                            diagnostic("Element <${unclosed.name}> is not closed.", unclosed.start, start)
                        }
                        stack[matchingIndex].end = cursor
                        while (stack.size > matchingIndex) stack.removeAt(stack.lastIndex)
                    }
                }

                source.startsWith("<!", cursor) -> {
                    val start = cursor
                    val declaration = scanDeclaration(source, cursor + 2)
                    cursor = declaration.endExclusive
                    append(NodeBuilder(XmlSyntaxKind.ERROR, null, start).also { it.end = cursor })
                    diagnostic("Unsupported or malformed XML declaration.", start, cursor)
                }

                else -> {
                    val start = cursor
                    cursor++
                    val nameStart = cursor
                    cursor = scanName(source, cursor)
                    val name = source.substring(nameStart, cursor)
                    if (name.isEmpty()) {
                        if (cursor < source.length) cursor++
                        append(NodeBuilder(XmlSyntaxKind.ERROR, null, start).also { it.end = cursor })
                        diagnostic("Expected an element name after '<'.", start, cursor)
                        continue
                    }

                    val element = NodeBuilder(XmlSyntaxKind.ELEMENT, name, start)
                    append(element)
                    var selfClosing = false
                    var terminated = false
                    val seenAttributes = mutableSetOf<String>()

                    while (cursor < source.length) {
                        while (cursor < source.length && source[cursor].isWhitespace()) cursor++
                        if (cursor >= source.length) break
                        if (source[cursor] == '>') {
                            cursor++
                            terminated = true
                            break
                        }
                        if (source[cursor] == '/' && cursor + 1 < source.length &&
                            source[cursor + 1] == '>'
                        ) {
                            cursor += 2
                            selfClosing = true
                            terminated = true
                            break
                        }

                        val attributeStart = cursor
                        val attributeNameStart = cursor
                        cursor = scanName(source, cursor)
                        if (cursor == attributeNameStart) {
                            diagnostic("Malformed attribute in <$name>.", cursor, cursor + 1)
                            cursor++
                            continue
                        }
                        val attributeName = source.substring(attributeNameStart, cursor)
                        if (!seenAttributes.add(attributeName)) {
                            diagnostic("Duplicate attribute '$attributeName' in <$name>.", attributeStart, cursor)
                        }
                        while (cursor < source.length && source[cursor].isWhitespace()) cursor++
                        if (cursor >= source.length || source[cursor] != '=') {
                            element.children += NodeBuilder(
                                XmlSyntaxKind.ATTRIBUTE,
                                attributeName,
                                attributeStart
                            ).also { it.end = cursor }
                            diagnostic("Attribute '$attributeName' is missing '=' and a value.", attributeStart, cursor)
                            continue
                        }

                        cursor++
                        while (cursor < source.length && source[cursor].isWhitespace()) cursor++
                        if (cursor >= source.length) {
                            element.children += NodeBuilder(
                                XmlSyntaxKind.ATTRIBUTE,
                                attributeName,
                                attributeStart
                            ).also { it.end = cursor }
                            diagnostic("Attribute '$attributeName' has no value.", attributeStart, cursor)
                            break
                        }

                        val quote = source[cursor]
                        if (quote == '"' || quote == '\'') {
                            cursor++
                            val valueStart = cursor
                            while (cursor < source.length && source[cursor] != quote) cursor++
                            val valueClosed = cursor < source.length
                            if (valueClosed) cursor++
                            element.children += NodeBuilder(
                                XmlSyntaxKind.ATTRIBUTE,
                                attributeName,
                                attributeStart
                            ).also { it.end = cursor }
                            if (!valueClosed) {
                                diagnostic("Unterminated value for attribute '$attributeName'.", valueStart - 1, cursor)
                            }
                        } else {
                            val valueStart = cursor
                            while (cursor < source.length && !source[cursor].isWhitespace() &&
                                source[cursor] != '>' &&
                                !(source[cursor] == '/' && cursor + 1 < source.length &&
                                    source[cursor + 1] == '>')
                            ) cursor++
                            element.children += NodeBuilder(
                                XmlSyntaxKind.ATTRIBUTE,
                                attributeName,
                                attributeStart
                            ).also { it.end = cursor }
                            if (cursor == valueStart) {
                                diagnostic("Attribute '$attributeName' has an empty value.", attributeStart, cursor)
                            } else {
                                diagnostic(
                                    "Attribute '$attributeName' should use a quoted value.",
                                    valueStart,
                                    cursor
                                )
                            }
                        }
                    }

                    element.end = cursor
                    if (!terminated) {
                        diagnostic("Unterminated start tag <$name>.", start, cursor)
                    } else if (!selfClosing) {
                        stack += element
                    }
                }
            }
        }

        while (stack.size > 1) {
            val unclosed = stack.removeAt(stack.lastIndex)
            unclosed.end = source.length
            diagnostic("Element <${unclosed.name}> is not closed.", unclosed.start, source.length)
        }

        validateDocumentStructure(root, source, ::diagnostic)
        root.end = source.length
        return XmlParseResult(
            revision = snapshot.revision.value,
            rootNodes = listOf(root.build()),
            diagnostics = diagnostics
        )
    }

    private fun scanName(source: String, start: Int): Int {
        var cursor = start
        while (cursor < source.length) {
            val char = source[cursor]
            if (char.isWhitespace() || char == '/' || char == '>' || char == '=' || char == '<' ||
                char == '?' || char == '"' || char == '\''
            ) break
            cursor++
        }
        return cursor
    }

    private fun scanDeclaration(source: String, start: Int): DeclarationScan {
        var cursor = start
        var quote: Char? = null
        var subsetDepth = 0
        while (cursor < source.length) {
            val char = source[cursor]
            if (quote != null) {
                if (char == quote) quote = null
            } else {
                when (char) {
                    '"', '\'' -> quote = char
                    '[' -> subsetDepth++
                    ']' -> if (subsetDepth > 0) subsetDepth--
                    '>' -> if (subsetDepth == 0) return DeclarationScan(cursor + 1, terminated = true)
                }
            }
            cursor++
        }
        return DeclarationScan(cursor, terminated = false)
    }

    private fun validateDocumentStructure(
        document: NodeBuilder,
        source: String,
        diagnostic: (String, Int, Int) -> Unit
    ) {
        var rootElementSeen = false
        var doctypeSeen = false
        for (child in document.children) {
            when (child.kind) {
                XmlSyntaxKind.ELEMENT -> {
                    if (rootElementSeen) {
                        diagnostic("An XML document may contain only one root element.", child.start, child.end)
                    }
                    rootElementSeen = true
                }
                XmlSyntaxKind.DOCTYPE -> {
                    if (doctypeSeen) {
                        diagnostic("An XML document may contain only one DOCTYPE declaration.", child.start, child.end)
                    }
                    if (rootElementSeen) {
                        diagnostic("DOCTYPE declaration must appear before the root element.", child.start, child.end)
                    }
                    doctypeSeen = true
                }
                XmlSyntaxKind.TEXT -> {
                    if (source.substring(child.start, child.end).any { !it.isWhitespace() }) {
                        diagnostic("Non-whitespace text is not allowed outside the root element.", child.start, child.end)
                    }
                }
                else -> Unit
            }
        }
    }

    private data class DeclarationScan(
        val endExclusive: Int,
        val terminated: Boolean
    )


    private fun String.startsWithIgnoreCase(prefix: String, startIndex: Int): Boolean =
        regionMatches(startIndex, prefix, 0, prefix.length, ignoreCase = true)

    private class NodeBuilder(
        val kind: XmlSyntaxKind,
        val name: String?,
        val start: Int,
        var end: Int = start,
        val children: MutableList<NodeBuilder> = mutableListOf()
    ) {
        fun build(): XmlSyntaxNode = XmlSyntaxNode(
            kind = kind,
            name = name,
            rangeStart = start,
            rangeEndExclusive = end,
            children = children.map(NodeBuilder::build)
        )
    }
}
