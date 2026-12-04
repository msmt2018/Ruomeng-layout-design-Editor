package com.zerostudio.designer.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.zerostudio.designer.ui.editor.DesignerEditorScreen

/**
 * Public Compose entry point for the layout editor.
 *
 * The Android application host only owns Activity and process lifecycle;
 * the editor workspace is implemented by [DesignerEditorScreen].
 */
@Composable
fun LayoutEditor(modifier: Modifier = Modifier) {
    DesignerEditorScreen(modifier)
}
