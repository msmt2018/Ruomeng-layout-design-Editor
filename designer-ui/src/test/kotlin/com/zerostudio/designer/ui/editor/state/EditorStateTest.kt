package com.zerostudio.designer.ui.editor.state

import com.zerostudio.designer.ui.editor.model.LayoutNode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EditorStateTest {
    @Test
    fun attributeChangesAreUndoableAndRedoable() {
        val holder = EditorStateHolder()
        holder.dispatch(EditorCommand.SetAttribute("title", "android:text", "Updated"))

        assertEquals("Updated", holder.state.document.findNode("title")?.attributes?.get("android:text"))
        assertTrue(holder.canUndo)

        holder.undo()
        assertEquals("Welcome", holder.state.document.findNode("title")?.attributes?.get("android:text"))

        holder.redo()
        assertEquals("Updated", holder.state.document.findNode("title")?.attributes?.get("android:text"))
    }

    @Test
    fun addingAndRemovingNodesUpdatesTheDocumentTree() {
        val holder = EditorStateHolder()
        val node = LayoutNode(id = "subtitle", type = "TextView")
        holder.dispatch(EditorCommand.AddNode("root", node))

        assertEquals("subtitle", holder.state.selectedNodeId)
        assertEquals(node, holder.state.document.findNode("subtitle"))

        holder.dispatch(EditorCommand.RemoveNode("subtitle"))
        assertEquals(null, holder.state.document.findNode("subtitle"))
    }

    @Test
    fun movingNodeCannotCreateParentCycle() {
        val holder = EditorStateHolder()
        holder.dispatch(EditorCommand.AddNode("title", LayoutNode(id = "nested", type = "TextView")))

        holder.dispatch(EditorCommand.MoveNode("title", "nested", 0))

        assertEquals("title", holder.state.document.root.children.first().id)
        assertEquals("nested", holder.state.document.findNode("nested")?.id)
    }


    @Test
    fun movingToMissingParentDoesNotDeleteNode() {
        val holder = EditorStateHolder()
        val before = holder.state.document.findNode("title")
        holder.dispatch(EditorCommand.MoveNode("title", "missing-parent", 0))

        assertEquals(before, holder.state.document.findNode("title"))
        assertFalse(holder.canUndo)
    }

    @Test
    fun siblingMoveIsUndoableAndRedoable() {
        val holder = EditorStateHolder()
        val root = holder.state.document.root
        val first = root.children[0]
        val second = root.children[1]

        holder.dispatch(EditorCommand.MoveNode(second.id, root.id, 0))
        assertEquals(second.id, holder.state.document.root.children[0].id)

        holder.undo()
        assertEquals(first.id, holder.state.document.root.children[0].id)

        holder.redo()
        assertEquals(second.id, holder.state.document.root.children[0].id)
    }

    @Test
    fun noOpCommandDoesNotCreateUndoEntry() {
        val holder = EditorStateHolder()
        holder.dispatch(EditorCommand.SelectNode("missing-node"))

        assertFalse(holder.canUndo)
        assertEquals("title", holder.state.selectedNodeId)
    }
}
