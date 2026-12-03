package com.zerostudio.designer.ui.editor.model

/**
 * Platform-neutral representation of an Android layout document.
 *
 * This is deliberately independent from IntelliJ PSI and Layoutlib. The XML
 * parser and renderer migrations can provide adapters without changing UI code.
 */
data class LayoutNode(
    val id: String,
    val type: String,
    val attributes: Map<String, String> = emptyMap(),
    val children: List<LayoutNode> = emptyList(),
    val warnings: List<LayoutWarning> = emptyList()
)

data class LayoutWarning(
    val code: String,
    val message: String,
    val severity: Severity = Severity.Warning
) {
    enum class Severity { Info, Warning, Error }
}

data class LayoutDocument(
    val fileName: String,
    val root: LayoutNode,
    val sourceText: String,
    val isDemo: Boolean = true
) {
    fun findNode(nodeId: String): LayoutNode? = root.find(nodeId)

    private fun LayoutNode.find(nodeId: String): LayoutNode? {
        if (id == nodeId) return this
        return children.firstNotNullOfOrNull { it.find(nodeId) }
    }
}

/** Small sample document used until the XML PSI/AST adapter is connected. */
fun demoLayoutDocument(): LayoutDocument {
    val title = LayoutNode(
        id = "title",
        type = "TextView",
        attributes = mapOf(
            "android:id" to "@+id/title",
            "android:text" to "Welcome",
            "android:textSize" to "20sp",
            "android:textColor" to "#6750A4"
        )
    )
    val image = LayoutNode(
        id = "hero_image",
        type = "ImageView",
        attributes = mapOf("android:id" to "@+id/hero_image", "android:contentDescription" to "Sample image")
    )
    val button = LayoutNode(
        id = "continue",
        type = "Button",
        attributes = mapOf("android:id" to "@+id/continue", "android:text" to "Continue")
    )
    val root = LayoutNode(
        id = "root",
        type = "ConstraintLayout",
        attributes = mapOf(
            "android:layout_width" to "match_parent",
            "android:layout_height" to "match_parent"
        ),
        children = listOf(title, image, button)
    )
    return LayoutDocument(
        fileName = "activity_main.xml",
        root = root,
        sourceText = """<?xml version="1.0" encoding="utf-8"?>
<androidx.constraintlayout.widget.ConstraintLayout
    xmlns:android="http://schemas.android.com/apk/res/android"
    android:layout_width="match_parent"
    android:layout_height="match_parent">
    <TextView
        android:id="@+id/title"
        android:text="Welcome"
        android:textSize="20sp" />
    <ImageView android:id="@+id/hero_image" />
    <Button android:id="@+id/continue" android:text="Continue" />
</androidx.constraintlayout.widget.ConstraintLayout>"""
    )
}


/** Demo serializer used by Code/Split until the Android XML AST adapter is connected. */
fun LayoutDocument.toDemoXml(): String = buildString {
    appendLine("<?xml version=\"1.0\" encoding=\"utf-8\"?>")
    appendLine("<${root.xmlTagName()}")
    appendLine("    xmlns:android=\"http://schemas.android.com/apk/res/android\"")
    appendLine("    xmlns:app=\"http://schemas.android.com/apk/res-auto\"")
    root.attributes.toSortedMap().forEach { (name, value) ->
        appendLine("    $name=\"${value.xmlEscape()}\"")
    }
    if (root.children.isEmpty()) appendLine("/>") else {
        appendLine(">")
        root.children.forEach { child -> appendNode(child, 1) }
        appendLine("</${root.xmlTagName()}>")
    }
}

private fun StringBuilder.appendNode(node: LayoutNode, depth: Int) {
    val indent = "    ".repeat(depth)
    append(indent).append("<").append(node.xmlTagName())
    node.attributes.toSortedMap().forEach { (name, value) ->
        appendLine()
        append(indent).append("    ").append(name).append("=\"").append(value.xmlEscape()).append("\"")
    }
    if (node.children.isEmpty()) appendLine(" />") else {
        appendLine(">")
        node.children.forEach { appendNode(it, depth + 1) }
        append(indent).append("</").append(node.xmlTagName()).appendLine(">")
    }
}

private fun LayoutNode.xmlTagName(): String = when (type) {
    "ConstraintLayout" -> "androidx.constraintlayout.widget.ConstraintLayout"
    else -> type
}

private fun String.xmlEscape(): String = replace("&", "&amp;")
    .replace("\"", "&quot;")
    .replace("<", "&lt;")
    .replace(">", "&gt;")


/** Returns the first unused stable node identifier in the document tree. */
fun nextNodeId(root: LayoutNode): String {
    val used = mutableSetOf<String>()
    fun collect(node: LayoutNode) {
        used += node.id
        node.children.forEach(::collect)
    }
    collect(root)
    var suffix = 1
    while ("node_$suffix" in used) suffix++
    return "node_$suffix"
}

/** Finds a node by id, including the root node. */
fun LayoutNode.findById(nodeId: String): LayoutNode? {
    if (id == nodeId) return this
    return children.firstNotNullOfOrNull { it.findById(nodeId) }
}

/**
 * Returns the direct parent id and child index for [nodeId].
 * The root has no parent and therefore returns null.
 */
fun LayoutNode.findNodeLocation(nodeId: String): Pair<String, Int>? {
    children.forEachIndexed { index, child ->
        if (child.id == nodeId) return id to index
        child.findNodeLocation(nodeId)?.let { return it }
    }
    return null
}

/**
 * Copies a subtree while assigning fresh ids to every node.
 * [usedIds] is updated as ids are allocated, so repeated calls can share it.
 */
fun LayoutNode.copyWithFreshIds(usedIds: MutableSet<String>): LayoutNode {
    fun allocateId(): String {
        var suffix = 1
        while ("node_copy_$suffix" in usedIds) suffix++
        return "node_copy_$suffix".also { usedIds.add(it) }
    }
    return copy(
        id = allocateId(),
        children = children.map { it.copyWithFreshIds(usedIds) }
    )
}
