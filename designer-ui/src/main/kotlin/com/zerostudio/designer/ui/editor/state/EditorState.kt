package com.zerostudio.designer.ui.editor.state

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.zerostudio.designer.ui.editor.model.LayoutDocument
import com.zerostudio.designer.ui.editor.model.LayoutNode
import com.zerostudio.designer.ui.editor.model.demoLayoutDocument

/**
 * Immutable UI state shared by the editor workbench.
 *
 * Every document mutation is represented by an EditorCommand so XML/PSI and
 * Layoutlib adapters can later participate in the same undoable command flow.
 */
data class EditorUiState(
    val document: LayoutDocument = demoLayoutDocument(),
    val selectedNodeId: String = "title",
    val zoom: Float = .72f,
    val deviceId: String = "pixel_8_pro",
    val isLandscape: Boolean = false,
    val isNightMode: Boolean = true,
    val isBusy: Boolean = false
) {
    val selectedNode: LayoutNode?
        get() = document.findNode(selectedNodeId)
}

sealed interface EditorCommand {
    data class SelectNode(val nodeId: String) : EditorCommand
    data class SetAttribute(val nodeId: String, val name: String, val value: String?) : EditorCommand
    data class AddNode(val parentId: String, val node: LayoutNode) : EditorCommand
    data class RemoveNode(val nodeId: String) : EditorCommand
    data class MoveNode(val nodeId: String, val newParentId: String, val index: Int) : EditorCommand
    data class SetZoom(val value: Float) : EditorCommand
    data class SetDevice(val deviceId: String) : EditorCommand
    data class SetOrientation(val landscape: Boolean) : EditorCommand
    data class SetNightMode(val enabled: Boolean) : EditorCommand
}

class EditorStateHolder(initialState: EditorUiState = EditorUiState()) {
    var state by mutableStateOf(initialState)
        private set

    private val undoHistory = mutableListOf<EditorUiState>()
    private val redoHistory = mutableListOf<EditorUiState>()

    val canUndo: Boolean get() = undoHistory.isNotEmpty()
    val canRedo: Boolean get() = redoHistory.isNotEmpty()

    fun dispatch(command: EditorCommand) {
        val next = reduce(state, command)
        if (next == state) return
        undoHistory += state
        if (undoHistory.size > HISTORY_LIMIT) undoHistory.removeAt(0)
        redoHistory.clear()
        state = next
    }

    fun undo() {
        val previous = undoHistory.removeLastOrNull() ?: return
        redoHistory += state
        state = previous
    }

    fun redo() {
        val next = redoHistory.removeLastOrNull() ?: return
        undoHistory += state
        state = next
    }

    private fun reduce(current: EditorUiState, command: EditorCommand): EditorUiState =
        when (command) {
            is EditorCommand.SelectNode -> {
                if (current.document.findNode(command.nodeId) == null) current
                else current.copy(selectedNodeId = command.nodeId)
            }
            is EditorCommand.SetAttribute -> {
                val root = current.document.root.update(command.nodeId) { node ->
                    val attributes = node.attributes.toMutableMap()
                    if (command.value == null) attributes.remove(command.name)
                    else attributes[command.name] = command.value
                    node.copy(attributes = attributes)
                }
                if (root == current.document.root) current
                else current.copy(document = current.document.copy(root = root))
            }
            is EditorCommand.AddNode -> {
                if (current.document.findNode(command.node.id) != null) current
                else {
                    val root = current.document.root.update(command.parentId) { parent ->
                        parent.copy(children = parent.children + command.node)
                    }
                    if (root == current.document.root) current
                    else current.copy(document = current.document.copy(root = root), selectedNodeId = command.node.id)
                }
            }
            is EditorCommand.RemoveNode -> {
                if (command.nodeId == current.document.root.id) current
                else {
                    val root = current.document.root.remove(command.nodeId)
                    if (root == current.document.root) current
                    else current.copy(
                        document = current.document.copy(root = root),
                        selectedNodeId = root.id
                    )
                }
            }
            is EditorCommand.MoveNode -> {
                if (command.nodeId == current.document.root.id ||
                    command.nodeId == command.newParentId ||
                    current.document.findNode(command.nodeId)?.contains(command.newParentId) == true
                ) current
                else {
                    val moving = current.document.findNode(command.nodeId) ?: return current
                    val without = current.document.root.remove(command.nodeId)
                    val moved = without.insert(command.newParentId, moving, command.index)
                    if (moved == without) current
                    else current.copy(document = current.document.copy(root = moved))
                }
            }
            is EditorCommand.SetZoom -> current.copy(zoom = command.value.coerceIn(.25f, 4f))
            is EditorCommand.SetDevice -> current.copy(deviceId = command.deviceId)
            is EditorCommand.SetOrientation -> current.copy(isLandscape = command.landscape)
            is EditorCommand.SetNightMode -> current.copy(isNightMode = command.enabled)
        }

    private fun LayoutNode.update(targetId: String, transform: (LayoutNode) -> LayoutNode): LayoutNode {
        if (id == targetId) return transform(this)
        val updatedChildren = children.map { it.update(targetId, transform) }
        return if (updatedChildren == children) this else copy(children = updatedChildren)
    }

    private fun LayoutNode.remove(targetId: String): LayoutNode {
        val retained = children.filterNot { it.id == targetId }.map { it.remove(targetId) }
        return if (retained == children) this else copy(children = retained)
    }

    private fun LayoutNode.insert(parentId: String, node: LayoutNode, index: Int): LayoutNode {
        if (id == parentId) {
            val updated = children.toMutableList()
            updated.add(index.coerceIn(0, updated.size), node)
            return copy(children = updated)
        }
        val updatedChildren = children.map { it.insert(parentId, node, index) }
        return if (updatedChildren == children) this else copy(children = updatedChildren)
    }

    private fun LayoutNode.contains(nodeId: String): Boolean =
        id == nodeId || children.any { it.contains(nodeId) }

    private fun LayoutDocument.findNode(nodeId: String): LayoutNode? {
        fun find(node: LayoutNode): LayoutNode? =
            if (node.id == nodeId) node else node.children.firstNotNullOfOrNull(::find)
        return find(root)
    }

    private fun LayoutNode.update(targetId: String, transform: (LayoutNode) -> LayoutNode): LayoutNode {
        if (id == targetId) return transform(this)
        val updatedChildren = children.map { it.update(targetId, transform) }
        return if (updatedChildren == children) this else copy(children = updatedChildren)
    }

    private fun LayoutNode.remove(targetId: String): LayoutNode {
        val retained = children.filterNot { it.id == targetId }.map { it.remove(targetId) }
        return if (retained == children) this else copy(children = retained)
    }

    private fun LayoutNode.insert(parentId: String, node: LayoutNode, index: Int): LayoutNode {
        if (id == parentId) {
            val updated = children.toMutableList()
            updated.add(index.coerceIn(0, updated.size), node)
            return copy(children = updated)
        }
        val updatedChildren = children.map { it.insert(parentId, node, index) }
        return if (updatedChildren == children) this else copy(children = updatedChildren)
    }

    private fun LayoutNode.contains(nodeId: String): Boolean =
        id == nodeId || children.any { it.contains(nodeId) }

    private companion object { const val HISTORY_LIMIT = 200 }
}
