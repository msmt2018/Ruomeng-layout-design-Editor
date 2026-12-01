package com.zerostudio.idea.designer.designer.scene

import com.zerostudio.idea.designer.core.xml.model.XmlModelNode
import com.zerostudio.idea.designer.core.xml.model.XmlModelTree
import com.zerostudio.idea.designer.layoutlib.api.RenderFrame
import com.zerostudio.idea.designer.layoutlib.api.RenderedBounds
import com.zerostudio.idea.designer.layoutlib.api.RenderedViewInfo

/**
 * Projects Layoutlib's rendered ViewInfo hierarchy into the geometric Scene layer.
 *
 * The XML model remains the identity source. ViewInfo IDs are used when they resolve to model
 * nodes; otherwise nodes are matched by qualified/simple class name and sibling order. Unmatched
 * runtime-only nodes receive deterministic frame-local IDs.
 */
class LayoutlibSceneManager {
    fun synchronize(
        model: XmlModelTree,
        frame: RenderFrame,
        previous: DesignerScene? = null
    ): DesignerScene {
        require(frame.documentRevision.value == model.revision) {
            "Cannot synchronize render revision ${frame.documentRevision.value} " +
                "with model revision ${model.revision}."
        }

        val usedIds = mutableSetOf<String>()
        val components = frame.viewInfo.mapIndexedNotNull { index, view ->
            buildComponent(
                view = view,
                modelCandidates = model.roots,
                path = "root[$index]",
                usedIds = usedIds
            )
        }
        val componentIds = buildSet {
            fun collect(nodes: List<SceneComponent>) {
                nodes.forEach { node ->
                    add(node.stableId)
                    collect(node.children)
                }
            }
            collect(components)
        }

        return DesignerScene(
            documentRevision = model.revision,
            components = components,
            selection = previous?.selection?.intersect(componentIds).orEmpty(),
            hover = previous?.hover?.takeIf { it in componentIds }
        )
    }

    private fun buildComponent(
        view: RenderedViewInfo,
        modelCandidates: List<XmlModelNode>,
        path: String,
        usedIds: MutableSet<String>
    ): SceneComponent? {
        if (!view.bounds.isValid()) {
            throw IllegalArgumentException(
                "Layoutlib returned invalid bounds for ${view.qualifiedClassName} at $path: ${view.bounds}."
            )
        }

        val modelNode = findModelNode(view, modelCandidates, usedIds)
        val preferredId = modelNode?.stableId ?: view.stableId ?: "render:$path"
        val stableId = if (usedIds.add(preferredId)) {
            preferredId
        } else {
            val disambiguated = "$preferredId@$path"
            require(usedIds.add(disambiguated)) {
                "Duplicate Scene identity '$disambiguated' returned by Layoutlib."
            }
            disambiguated
        }

        val childCandidates = modelNode?.elementChildren.orEmpty()
        val children = view.children.mapIndexedNotNull { index, child ->
            buildComponent(
                view = child,
                modelCandidates = childCandidates,
                path = "$path/child[$index]",
                usedIds = usedIds
            )
        }

        return SceneComponent(
            stableId = stableId,
            qualifiedClassName = view.qualifiedClassName,
            bounds = view.bounds,
            children = children
        )
    }

    private fun findModelNode(
        view: RenderedViewInfo,
        candidates: List<XmlModelNode>,
        usedIds: Set<String>
    ): XmlModelNode? {
        view.stableId?.let { id ->
            candidates.firstOrNull { it.stableId == id && it.stableId !in usedIds }?.let { return it }
        }

        return candidates.firstOrNull {
            it.stableId !in usedIds && matchesElementName(it, view.qualifiedClassName)
        }
    }

    private fun matchesElementName(node: XmlModelNode, qualifiedClassName: String): Boolean {
        val elementName = if (node.elementName == "view") {
            node.attributes.firstOrNull { it.qualifiedName == "class" }?.value ?: node.elementName
        } else {
            node.elementName
        }
        val simpleClassName = qualifiedClassName.substringAfterLast('.')
        return elementName == qualifiedClassName ||
            elementName == simpleClassName ||
            qualifiedClassName.endsWith(".$elementName")
    }

    private fun RenderedBounds.isValid(): Boolean =
        left.isFinite() && top.isFinite() && right.isFinite() && bottom.isFinite() &&
            right >= left && bottom >= top
}
