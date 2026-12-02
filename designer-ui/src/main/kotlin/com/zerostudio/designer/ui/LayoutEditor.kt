package com.zerostudio.designer.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.zerostudio.designer.ui.editor.DesignerEditorScreen

/**
 * Public Layout Editor entry point.
 *
 * The app module should only host this composable from its Activity. Rendering,
 * editor state, responsive workbench and panels belong to this library.
 */
@Composable
fun LayoutEditor(modifier: Modifier = Modifier) {
    DesignerEditorScreen(modifier)
}
