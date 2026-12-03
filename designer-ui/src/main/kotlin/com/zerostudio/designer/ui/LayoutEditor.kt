package com.zerostudio.designer.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * Test-branch entry point for the isolated Layoutlib Design Surface experiment.
 *
 * The screen reports XML parsing separately from Layoutlib runtime availability;
 * its fallback preview must not be mistaken for a successful Layoutlib render.
 */
@Composable
fun LayoutEditor(modifier: Modifier = Modifier) {
    LayoutlibDesignSurfaceDemo(modifier)
}
