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
        holder.dispatch(EditorCommand.MoveNode("root", "title", 0))
        holder.dispatch(EditorCommand.MoveNode("title", "root", 0))

        assertEquals("root", holder.state.document.root.id)
        assertEquals("title", holder.state.document.root.children.first().id)
    }

    @Test
    fun noOpCommandDoesNotCreateUndoEntry() {
        val holder = EditorStateHolder()
        holder.dispatch(EditorCommand.SelectNode("missing-node"))

        assertFalse(holder.canUndo)
        assertEquals("title", holder.state.selectedNodeId)
    }
}
