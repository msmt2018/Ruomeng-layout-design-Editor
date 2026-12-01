package com.zerostudio.idea.designer.core.xml.model

/**
 * Reconciles a newly parsed model with the previous model, retaining IDs for matched nodes.
 *
 * Explicit XML id attributes are the strongest element identity. Without an explicit id, matching
 * falls back to element name and sibling order; identical unkeyed siblings are inherently ambiguous.
 */
object XmlModelReconciler {
    private const val MAX_LCS_CELLS = 250_000L

    fun reconcile(previous: XmlModelTree, next: XmlModelTree): XmlModelTree {
        require(next.revision >= previous.revision) {
            "Cannot reconcile revision ${next.revision} over newer revision ${previous.revision}."
        }
        return next.copy(content = reconcileSiblings(previous.content, next.content))
    }

    private fun reconcileSiblings(
        previous: List<XmlModelContent>,
        next: List<XmlModelContent>
    ): List<XmlModelContent> {
        if (previous.isEmpty() || next.isEmpty()) return next
        val matches = if (previous.size.toLong() * next.size <= MAX_LCS_CELLS) {
            longestCommonSubsequenceMatches(previous, next)
        } else {
            greedyMatches(previous, next)
        }

        return next.mapIndexed { newIndex, newNode ->
            val oldIndex = matches[newIndex] ?: return@mapIndexed newNode
            reconcileNode(previous[oldIndex], newNode)
        }
    }

    private fun reconcileNode(
        previous: XmlModelContent,
        next: XmlModelContent
    ): XmlModelContent {
        if (previous is XmlModelNode && next is XmlModelNode) {
            return next.copy(
                stableId = previous.stableId,
                children = reconcileSiblings(previous.children, next.children)
            )
        }
        if (previous is XmlModelLeaf && next is XmlModelLeaf) {
            return next.copy(stableId = previous.stableId)
        }
        return next
    }

    private fun longestCommonSubsequenceMatches(
        previous: List<XmlModelContent>,
        next: List<XmlModelContent>
    ): Map<Int, Int> {
        val rows = previous.size + 1
        val columns = next.size + 1
        val lengths = Array(rows) { IntArray(columns) }

        for (oldIndex in previous.lastIndex downTo 0) {
            for (newIndex in next.lastIndex downTo 0) {
                lengths[oldIndex][newIndex] = if (matchKey(previous[oldIndex]) == matchKey(next[newIndex])) {
                    lengths[oldIndex + 1][newIndex + 1] + 1
                } else {
                    maxOf(lengths[oldIndex + 1][newIndex], lengths[oldIndex][newIndex + 1])
                }
            }
        }

        val matches = mutableMapOf<Int, Int>()
        var oldIndex = 0
        var newIndex = 0
        while (oldIndex < previous.size && newIndex < next.size) {
            if (matchKey(previous[oldIndex]) == matchKey(next[newIndex])) {
                matches[newIndex] = oldIndex
                oldIndex++
                newIndex++
            } else if (lengths[oldIndex + 1][newIndex] >= lengths[oldIndex][newIndex + 1]) {
                oldIndex++
            } else {
                newIndex++
            }
        }
        return matches
    }

    private fun greedyMatches(
        previous: List<XmlModelContent>,
        next: List<XmlModelContent>
    ): Map<Int, Int> {
        val oldIndexes = mutableMapOf<String, ArrayDeque<Int>>()
        previous.forEachIndexed { index, node ->
            oldIndexes.getOrPut(matchKey(node)) { ArrayDeque() }.addLast(index)
        }
        val matches = mutableMapOf<Int, Int>()
        next.forEachIndexed { index, node ->
            oldIndexes[matchKey(node)]?.removeFirstOrNull()?.let { matches[index] = it }
        }
        return matches
    }

    private fun matchKey(node: XmlModelContent): String = when (node) {
        is XmlModelNode -> {
            val explicitId = node.attributes.firstOrNull {
                it.qualifiedName == "android:id" || it.qualifiedName == "id"
            }?.value
            if (explicitId.isNullOrBlank()) {
                "element:${node.elementName}"
            } else {
                "element:${node.elementName}#${explicitId.trim()}"
            }
        }
        is XmlModelLeaf -> "leaf:${node.kind}"
    }
}
