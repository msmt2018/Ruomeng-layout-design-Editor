package com.zerostudio.designer.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.zerostudio.designer.ui.preview.LayoutlibPreviewScreen

/** Minimal canvas-only Layoutlib runtime test entry point. */
@Composable
fun LayoutEditor(modifier: Modifier = Modifier) {
    LayoutlibPreviewScreen(modifier)
}
